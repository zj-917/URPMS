/*
 * 项目相关视图：列表、申报表单、项目详情。
 *
 * ProjectDetail 是前端最复杂的页面，含概览 / 里程碑 / 经费 / 审批 / 成果五个页签，
 * 进入时并发拉取项目、节点、审批、支出与经费汇总五份数据。
 * 可操作按钮由「角色 + 项目状态 + 是否负责人」共同决定，判断口径与后端保持一致。
 */
(function (global) {
  const Views = global.Views = global.Views || {};
  const { ref, reactive, onMounted, computed, watch } = Vue;

  const SUBJECTS = ['设备费', '材料费', '差旅费', '会议费', '劳务费', '出版费', '其他'];

/* 项目列表：筛选条件 + 表格。scope 切换「我主持 / 我参与 / 我指导 / 待我处理」。 */
  Views.ProjectList = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">项目管理</h2>
          <p class="page-sub">按状态、类型和我的角色筛选；点击项目名称查看详情与参与成员</p>
        </div>
        <div class="page-actions">
          <el-button v-if="isStudent" type="primary" @click="$router.push('/projects/new')">申报项目</el-button>
        </div>
      </div>

      <div class="panel">
        <div class="toolbar">
          <el-input v-model="q.keyword" placeholder="项目名称 / 编号" style="width:220px" clearable @keyup.enter="onFilterChange" />
          <el-select v-model="q.status" placeholder="全部状态" style="width:150px" clearable @change="onFilterChange">
            <el-option v-for="s in meta.statuses" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
          <el-select v-model="q.type" placeholder="全部类型" style="width:150px" clearable @change="onFilterChange">
            <el-option v-for="t in meta.types" :key="t" :label="t" :value="t" />
          </el-select>
          <el-radio-group v-model="q.scope" @change="onFilterChange">
            <el-radio-button label="">全部</el-radio-button>
            <el-radio-button label="mine">我主持的</el-radio-button>
            <el-radio-button label="joined">我参与的</el-radio-button>
            <el-radio-button v-if="isTeacher" label="guided">我指导的</el-radio-button>
            <el-radio-button v-if="isAdmin" label="todo">待我审批</el-radio-button>
          </el-radio-group>
          <el-button type="primary" @click="load">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>

        <el-table :data="rows" v-loading="loading" size="default" empty-text="暂无项目">
          <el-table-column prop="code" label="项目编号" width="132">
            <template #default="{ row }">
              <span style="font-family:Consolas,monospace;font-size:12px;color:#5b6b85;white-space:nowrap">{{ row.code || '未生成' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="项目名称" min-width="190">
            <template #default="{ row }">
              <el-link type="primary" :underline="false" @click="$router.push('/projects/' + row.id)">{{ row.name }}</el-link>
              <div class="muted" style="margin-top:2px">{{ row.type }}<span v-if="row.level"> · {{ row.level }}</span> · {{ row.leaderName }}</div>
            </template>
          </el-table-column>
          <el-table-column label="预算(元)" width="100" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.budgetTotal) }}</span></template>
          </el-table-column>
          <el-table-column label="已支出(元)" width="100" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.usedAmount) }}</span></template>
          </el-table-column>
          <el-table-column label="整体进度" width="110">
            <template #default="{ row }">
              <el-progress :percentage="row.progress || 0" :stroke-width="8" />
            </template>
          </el-table-column>
          <el-table-column label="状态" width="136">
            <template #default="{ row }">
              <el-tag :type="fmt.statusType(row.status)" size="small">{{ row.statusText }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="158">
            <template #default="{ row }">
              <el-button v-if="canEdit(row)" link type="primary" size="small" @click="$router.push('/projects/' + row.id + '/edit')">编辑</el-button>
              <el-button v-if="canEdit(row)" link type="success" size="small" style="margin-left:10px" @click="submit(row)">提交</el-button>
              <el-button v-if="canEdit(row)" link type="danger" size="small" style="margin-left:10px" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div style="display:flex;justify-content:flex-end;margin-top:14px">
          <el-pagination v-model:current-page="q.pageNum" v-model:page-size="q.pageSize"
            :total="total" :page-sizes="[10,20,50]" layout="total, sizes, prev, pager, next"
            @current-change="load" @size-change="load" />
        </div>
      </div>
    </div>`,
    setup() {
      const user = api.getUser() || {};
      const isStudent = user.role === 'STUDENT';
      const isTeacher = user.role === 'TEACHER';
      const isAdmin = user.role === 'ADMIN';
      const q = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '', type: '', scope: '' });
      const meta = reactive({ types: [], levels: [], statuses: [] });
      const rows = ref([]);
      const total = ref(0);
      const loading = ref(false);

      function canEdit(row) {
        return (row.status === 'DRAFT' || row.status === 'REJECTED')
          && row.leaderId === user.id;
      }

      // 列表：筛选条件与分页一起提交，响应的 total 交给分页器
      async function load() {
        loading.value = true;
        try {
          const params = new URLSearchParams();
          Object.keys(q).forEach(k => {
            if (q[k] !== '' && q[k] !== null && q[k] !== undefined) params.append(k, q[k]);
          });
          const page = await api.get('/api/projects?' + params.toString());
          rows.value = page.records || [];
          total.value = page.total || 0;
        } finally {
          loading.value = false;
        }
      }
      function reset() {
        q.keyword = ''; q.status = ''; q.type = ''; q.scope = ''; q.pageNum = 1;
        load();
      }
      function onFilterChange() {
        q.pageNum = 1;
        load();
      }
      // 提交申报：先二次确认，成功后刷新列表并触发待办角标更新
      async function submit(row) {
        if (!(await api.confirm('提交后将进入指导教师审核环节，提交期间不可修改，确认提交？', '提交申报'))) {
          return;
        }
        await api.post('/api/projects/' + row.id + '/submit');
        ElementPlus.ElMessage.success('已提交，等待指导教师审核');
        load();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      async function remove(row) {
        if (!(await api.confirm('确认删除项目「' + row.name + '」？', '删除确认'))) {
          return;
        }
        await api.del('/api/projects/' + row.id);
        ElementPlus.ElMessage.success('已删除');
        load();
      }

      onMounted(async () => {
        const m = await api.get('/api/projects/meta');
        meta.types = m.types || [];
        meta.levels = m.levels || [];
        meta.statuses = m.statuses || [];
        load();
      });

      return { q, meta, rows, total, loading, isStudent, isTeacher, isAdmin, canEdit,
        load, reset, onFilterChange, submit, remove };
    }
  };

/* 申报与编辑表单：基本信息、参与成员、预算子表；保存草稿后跳转详情。 */
  Views.ProjectForm = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">{{ isEdit ? '编辑申报材料' : '项目申报' }}</h2>
          <p class="page-sub">先保存草稿再提交；提交后进入指导教师审核，材料不可直接修改</p>
        </div>
        <div class="page-actions">
          <el-button @click="$router.back()">返回</el-button>
          <el-button type="primary" :loading="saving" @click="save">保存草稿</el-button>
        </div>
      </div>

      <div class="panel" v-loading="loading">
        <el-form :model="form" label-width="100px" label-position="right">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="项目名称" required>
                <el-input v-model="form.name" placeholder="请输入项目名称" maxlength="120" show-word-limit />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="项目类型" required>
                <el-select v-model="form.type" style="width:100%">
                  <el-option v-for="t in meta.types" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="项目级别">
                <el-select v-model="form.level" style="width:100%" clearable>
                  <el-option v-for="t in meta.levels" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="16">
            <el-col :span="6">
              <el-form-item label="指导教师" required>
                <el-select v-model="form.teacherId" style="width:100%" filterable>
                  <el-option v-for="t in teachers" :key="t.id" :label="t.realName + '（' + (t.title||'教师') + '）'" :value="t.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="所属学院">
                <!-- 学院由学籍信息决定，后端强制取申报人所属学院，前端仅展示 -->
                <el-select v-model="form.deptId" style="width:100%" disabled title="学院由学籍信息确定">
                  <el-option v-for="d in depts" :key="d.id" :label="d.name" :value="d.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="开始日期" required>
                <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
              </el-form-item>
            </el-col>
            <el-col :span="6">
              <el-form-item label="结束日期" required>
                <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="参与成员">
            <el-select v-model="form.memberIds" multiple filterable style="width:100%" placeholder="可多选">
              <el-option v-for="s in students" :key="s.id" :label="s.realName + '（' + (s.deptName||'') + '）'" :value="s.id" />
            </el-select>
          </el-form-item>

          <el-form-item label="研究内容">
            <el-input v-model="form.summary" type="textarea" :rows="4" maxlength="2000" show-word-limit
              placeholder="简要说明研究背景、目标与主要内容" />
          </el-form-item>
          <el-form-item label="预期成果">
            <el-input v-model="form.expected" type="textarea" :rows="3" maxlength="1000" show-word-limit
              placeholder="如：发表论文 1 篇、申请专利 1 项" />
          </el-form-item>

          <el-divider content-position="left">经费预算</el-divider>
          <el-table :data="form.budgets" size="small" style="max-width:760px">
            <el-table-column label="预算科目" width="200">
              <template #default="{ row, $index }">
                <el-select v-model="row.subject" style="width:100%">
                  <el-option v-for="s in subjects" :key="s" :label="s" :value="s"
                    :disabled="subjectUsed(s, $index)" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="金额（元）">
              <template #default="{ row }">
                <el-input-number v-model="row.amount" :min="0" :step="1000" :precision="2" controls-position="right" style="width:100%" />
              </template>
            </el-table-column>
            <el-table-column width="80" align="center">
              <template #default="{ $index }">
                <el-button link type="danger" @click="form.budgets.splice($index,1)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div style="margin-top:10px">
            <el-button size="small" @click="addBudget">+ 添加科目</el-button>
            <span style="margin-left:16px;color:#4a5a72">预算合计：<b style="color:#1f3c68">¥{{ fmt.money(budgetTotal) }}</b></span>
          </div>
        </el-form>
      </div>
    </div>`,
    setup() {
      const route = VueRouter.useRoute();
      const router = VueRouter.useRouter();
      const isEdit = computed(() => !!route.params.id);
      const loading = ref(false);
      const saving = ref(false);
      const meta = reactive({ types: [], levels: [] });
      const teachers = ref([]);
      const students = ref([]);
      const depts = ref([]);
      const subjects = SUBJECTS;
      const form = reactive({
        name: '', type: '', level: '校级', teacherId: null, deptId: null,
        startDate: '', endDate: '', summary: '', expected: '',
        memberIds: [], budgets: [{ subject: '设备费', amount: 0 }, { subject: '材料费', amount: 0 },
          { subject: '差旅费', amount: 0 }, { subject: '劳务费', amount: 0 }]
      });
      const budgetTotal = computed(() => (form.budgets || []).reduce((s, b) => s + (Number(b.amount) || 0), 0));

      function subjectUsed(subject, index) {
        return form.budgets.some((b, i) => i !== index && b.subject === subject);
      }
      function addBudget() {
        const used = new Set(form.budgets.map(b => b.subject));
        const next = subjects.find(s => !used.has(s));
        if (!next) {
          ElementPlus.ElMessage.warning('所有预算科目均已添加');
          return;
        }
        form.budgets.push({ subject: next, amount: 0 });
      }

      // 保存草稿：本地先校验必填项，成功后跳转详情页
      async function save() {
        if (!form.name) { ElementPlus.ElMessage.warning('请填写项目名称'); return; }
        if (!form.type) { ElementPlus.ElMessage.warning('请选择项目类型'); return; }
        if (form.startDate && form.endDate && form.endDate < form.startDate) {
          ElementPlus.ElMessage.warning('结束日期不能早于开始日期');
          return;
        }
        const budgets = form.budgets.filter(b => Number(b.amount) > 0);
        const subjectSet = new Set(budgets.map(b => b.subject));
        if (subjectSet.size !== budgets.length) {
          ElementPlus.ElMessage.warning('同一预算科目只能填写一次，请合并金额');
          return;
        }
        saving.value = true;
        try {
          const payload = { ...form, startDate: form.startDate || null, endDate: form.endDate || null,
            teacherId: form.teacherId || null, budgets };
          if (isEdit.value) {
            await api.put('/api/projects/' + route.params.id, payload);
            ElementPlus.ElMessage.success('已保存');
            router.push('/projects/' + route.params.id);
          } else {
            const id = await api.post('/api/projects', payload);
            ElementPlus.ElMessage.success('草稿已保存，可在列表中继续完善并提交');
            router.push('/projects/' + id);
          }
        } finally {
          saving.value = false;
        }
      }

      onMounted(async () => {
        const m = await api.get('/api/projects/meta');
        meta.types = m.types || [];
        meta.levels = m.levels || [];
        const opt = await api.get('/api/system/options');
        teachers.value = opt.teachers || [];
        students.value = (opt.students || []).filter(s => s.id !== (api.getUser() || {}).id);
        depts.value = opt.depts || [];
        const me = api.getUser() || {};
        if (!isEdit.value) {
          form.deptId = me.deptId || (depts.value[0] && depts.value[0].id);
        } else {
          loading.value = true;
          try {
            const p = await api.get('/api/projects/' + route.params.id);
            Object.assign(form, {
              name: p.name, type: p.type, level: p.level, teacherId: p.teacherId, deptId: p.deptId,
              startDate: p.startDate, endDate: p.endDate, summary: p.summary, expected: p.expected
            });
            const members = await api.get('/api/projects/' + route.params.id + '/members');
            form.memberIds = (members || []).map(m => m.userId);
            const budgets = await api.get('/api/projects/' + route.params.id + '/budgets');
            if (budgets && budgets.length) {
              form.budgets = budgets.map(b => ({ subject: b.subject, amount: Number(b.amount) }));
            }
          } finally {
            loading.value = false;
          }
        }
      });

      return { form, meta, isEdit, loading, saving, teachers, students, depts, subjects, budgetTotal,
        subjectUsed, addBudget, save };
    }
  };

/* 项目详情：概览、里程碑、经费、审批、成果五个页签，按状态与角色显示可执行操作。 */
  Views.ProjectDetail = {
    template: `
    <div v-loading="loading">
      <div class="detail-head">
        <div style="flex:1;min-width:0">
          <div class="row" style="gap:10px;margin-bottom:8px">
            <el-button link size="small" @click="$router.push('/projects')">← 项目管理</el-button>
            <el-tag :type="fmt.statusType(p.status)" size="small">{{ p.statusText }}</el-tag>
          </div>
          <h2>{{ p.name }}</h2>
          <div class="meta">
            <span>编号 <b>{{ p.code || '待立项生成' }}</b></span>
            <span>{{ p.type }}</span>
            <span v-if="p.level">{{ p.level }}</span>
            <span>{{ p.deptName || '-' }}</span>
            <span>起止 {{ fmt.date(p.startDate) }} — {{ fmt.date(p.endDate) }}</span>
          </div>
          <div class="member-line">
            <span class="muted">负责人</span>
            <span class="chip lead"><span class="dot">{{ initialOf(p.leaderName) }}</span>{{ p.leaderName }}</span>
            <template v-if="p.teacherName">
              <span class="muted">指导教师</span>
              <span class="chip teacher"><span class="dot">{{ initialOf(p.teacherName) }}</span>{{ p.teacherName }}</span>
            </template>
            <template v-if="members.length">
              <span class="muted">参与成员</span>
              <span class="chip" v-for="m in members" :key="m.id">
                <span class="dot">{{ initialOf(m.userName) }}</span>{{ m.userName }}
              </span>
            </template>
            <span class="muted" v-else>暂无参与成员</span>
          </div>
        </div>
        <div class="detail-actions">
          <el-button v-if="canSubmit" type="primary" @click="submit">提交申报</el-button>
          <el-button v-if="canEdit" @click="$router.push('/projects/' + p.id + '/edit')">编辑材料</el-button>
          <el-button v-if="canApprove" type="primary" @click="openApprove('PASS')">审核通过</el-button>
          <el-button v-if="canApprove" type="danger" plain @click="openApprove('REJECT')">驳回</el-button>
          <el-button v-if="canFinishApply" type="warning" plain @click="finishApply">申请结题</el-button>
          <el-button v-if="canCancelFinish" type="warning" plain @click="cancelFinish">撤销结题申请</el-button>
          <el-button v-if="canTerminate" type="danger" plain @click="terminate">终止项目</el-button>
        </div>
      </div>

      <div class="panel">
        <el-descriptions :column="3" size="default">
          <el-descriptions-item label="预算总额">¥{{ fmt.money(p.budgetTotal) }}</el-descriptions-item>
          <el-descriptions-item label="已支出">¥{{ fmt.money(p.usedAmount) }}</el-descriptions-item>
          <el-descriptions-item label="整体进度">{{ p.progress || 0 }}%</el-descriptions-item>
          <el-descriptions-item label="研究内容" :span="3">{{ p.summary || '-' }}</el-descriptions-item>
          <el-descriptions-item label="预期成果" :span="3">{{ p.expected || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="panel section-gap">
        <el-tabs v-model="tab">
          <el-tab-pane label="进度跟踪" name="node">
            <div class="toolbar">
              <span class="muted">里程碑节点用于记录阶段进展，全部完成后才可申请结题</span>
              <span style="margin-left:18px;color:#1F5C4D">整体进度 <b>{{ p.progress || 0 }}%</b>（节点平均值）</span>
              <div class="grow"></div>
              <el-button v-if="canManageNode" size="small" type="primary" @click="openNode()">新增节点</el-button>
            </div>
            <el-table :data="nodes" size="small" empty-text="暂无进度节点">
              <el-table-column prop="name" label="节点名称" min-width="200" />
              <el-table-column label="计划完成" width="120">
                <template #default="{ row }">{{ fmt.date(row.planDate) }}</template>
              </el-table-column>
              <el-table-column label="实际完成" width="120">
                <template #default="{ row }">{{ fmt.date(row.actualDate) }}</template>
              </el-table-column>
              <el-table-column label="进度" width="180">
                <template #default="{ row }">
                  <el-progress :percentage="row.progress || 0" :stroke-width="10" />
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.done === 1 ? 'success' : 'info'" size="small">{{ row.done === 1 ? '已完成' : '进行中' }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
              <el-table-column v-if="canManageNode" label="操作" width="130">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="openNode(row)">编辑</el-button>
                  <el-button link type="danger" size="small" @click="removeNode(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="经费管理" name="fund">
            <el-row :gutter="16">
              <el-col :span="24">
                <div class="panel-head"><strong>预算执行情况</strong>
                  <div class="grow"></div>
                  <span class="muted">执行率 {{ summary.rate || 0 }}%</span>
                </div>
                <el-table :data="summary.subjects || []" size="small">
                  <el-table-column prop="subject" label="科目" width="100" />
                  <el-table-column label="预算" align="right">
                    <template #default="{ row }"><span class="money">{{ fmt.money(row.amount) }}</span></template>
                  </el-table-column>
                  <el-table-column label="已支出" align="right">
                    <template #default="{ row }"><span class="money">{{ fmt.money(row.used) }}</span></template>
                  </el-table-column>
                  <el-table-column label="待审批" align="right" width="110">
                    <template #default="{ row }">
                      <span :style="{ color: row.pending > 0 ? '#b8860b' : 'inherit' }">{{ fmt.money(row.pending) }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="执行率" width="120">
                    <template #default="{ row }">
                      <el-progress :percentage="row.rate || 0" :stroke-width="8"
                        :color="row.rate >= 90 ? '#c0392b' : '#2b5a9b'" />
                    </template>
                  </el-table-column>
                </el-table>
                <div style="margin-top:10px;color:#4a5a72">
                  预算合计 ¥{{ fmt.money(summary.budgetTotal) }}　已支出 ¥{{ fmt.money(summary.usedTotal) }}
                  　待审批 ¥{{ fmt.money(summary.pendingTotal) }}　可用余额 ¥{{ fmt.money(summary.remainTotal) }}
                </div>
              </el-col>
            </el-row>
            <el-row :gutter="16" style="margin-top:8px">
              <el-col :span="24">
                <div class="panel-head"><strong>支出明细</strong>
                  <div class="grow"></div>
                  <el-button v-if="canOperateFund" size="small" type="primary" @click="openExpense">登记支出</el-button>
                </div>
                <el-table :data="expenses" size="small" empty-text="暂无支出记录" max-height="360">
                  <el-table-column label="日期" width="105">
                    <template #default="{ row }">{{ fmt.date(row.expenseDate) }}</template>
                  </el-table-column>
                  <el-table-column prop="subject" label="科目" width="90" />
                  <el-table-column label="金额" width="110" align="right">
                    <template #default="{ row }"><span class="money">{{ fmt.money(row.amount) }}</span></template>
                  </el-table-column>
                  <el-table-column prop="reason" label="事由" min-width="140" show-overflow-tooltip />
                  <el-table-column label="状态" width="92">
                    <template #default="{ row }">
                      <el-tag size="small" :type="expenseTagType(row.status)">{{ expenseStatusText(row.status) }}</el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="审批意见" width="150" show-overflow-tooltip>
                    <template #default="{ row }">{{ row.auditOpinion || '' }}</template>
                  </el-table-column>
                  <el-table-column v-if="canOperateFund || canAuditExpense" label="操作" width="130">
                    <template #default="{ row }">
                      <template v-if="canAuditExpense && row.status === 'PENDING'">
                        <el-button link type="primary" size="small" @click="openAudit(row, 'PASS')">通过</el-button>
                        <el-button link type="danger" size="small" @click="openAudit(row, 'REJECT')">驳回</el-button>
                      </template>
                      <el-button v-else-if="canOperateFund && row.status !== 'APPROVED'"
                        link type="danger" size="small" @click="removeExpense(row)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </el-col>
            </el-row>
          </el-tab-pane>

          <el-tab-pane label="科研成果" name="ach">
            <el-table :data="achievements" size="small" empty-text="暂无成果登记">
              <el-table-column prop="name" label="成果名称" min-width="220" show-overflow-tooltip />
              <el-table-column prop="type" label="类型" width="110" />
              <el-table-column prop="level" label="级别" width="110" />
              <el-table-column prop="author" label="作者" width="150" />
              <el-table-column label="时间" width="110">
                <template #default="{ row }">{{ fmt.date(row.publishDate) }}</template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
            </el-table>
            <div class="muted" style="margin-top:10px">成果在「成果归档」页统一登记，此处展示与本项目关联的成果。</div>
          </el-tab-pane>

          <el-tab-pane label="审批记录" name="log">
            <el-timeline v-if="approvals.length" style="padding-left:6px">
              <el-timeline-item v-for="a in approvals" :key="a.id"
                :timestamp="fmt.dateTime(a.createTime)"
                :type="a.result === 'REJECT' ? 'danger' : (a.result === 'PASS' ? 'success' : 'primary')">
                <div><b>{{ a.node }}</b>　{{ a.approverName }}
                  <el-tag size="small" style="margin-left:8px"
                    :type="a.result === 'REJECT' ? 'danger' : (a.result === 'PASS' ? 'success' : 'info')">
                    {{ resultText(a.result) }}
                  </el-tag>
                </div>
                <div class="muted" style="margin-top:4px">{{ a.opinion || '（未填写意见）' }}</div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无审批记录" />
          </el-tab-pane>
        </el-tabs>
      </div>

      <el-dialog v-model="approveDialog" :title="approveResult === 'PASS' ? '审核通过' : '驳回项目'" width="480px">
        <el-form label-width="80px">
          <el-form-item label="审批意见" :required="approveResult === 'REJECT'">
            <el-input v-model="approveOpinion" type="textarea" :rows="4" maxlength="500" show-word-limit
              :placeholder="approveResult === 'PASS' ? '可填写通过意见' : '驳回必须填写理由'" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="approveDialog=false">取消</el-button>
          <el-button :type="approveResult === 'PASS' ? 'primary' : 'danger'" @click="doApprove">确认</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="nodeDialog" title="里程碑节点" width="520px">
        <el-form :model="nodeForm" label-width="90px">
          <el-form-item label="节点名称"><el-input v-model="nodeForm.name" maxlength="80" show-word-limit /></el-form-item>
          <el-form-item label="计划完成">
            <el-date-picker v-model="nodeForm.planDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="实际完成">
            <el-date-picker v-model="nodeForm.actualDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="进度">
            <el-slider v-model="nodeForm.progress" :step="5" show-input />
          </el-form-item>
          <el-form-item label="是否完成">
            <el-switch v-model="nodeForm.done" :active-value="1" :inactive-value="0" @change="onDoneChange" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="nodeForm.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="nodeDialog=false">取消</el-button>
          <el-button type="primary" @click="saveNode">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="expenseDialog" title="登记支出" width="520px">
        <el-form :model="expenseForm" label-width="90px">
          <el-form-item label="预算科目">
            <el-select v-model="expenseForm.subject" style="width:100%">
              <el-option v-for="s in (summary.subjects||[])" :key="s.subject"
                :label="s.subject + '（剩余 ' + fmt.money(s.remain) + ' 元）'" :value="s.subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="支出金额">
            <el-input-number v-model="expenseForm.amount" :min="0" :precision="2" :step="100" style="width:100%" />
          </el-form-item>
          <el-form-item label="发生日期">
            <el-date-picker v-model="expenseForm.expenseDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="事由">
            <el-input v-model="expenseForm.reason" type="textarea" :rows="3" maxlength="255" show-word-limit />
          </el-form-item>
          <div class="muted" style="margin-left:80px;font-size:12px">
            提交后进入待审批状态，由指导教师或科研处审批通过后才计入「已支出」。
          </div>
        </el-form>
        <template #footer>
          <el-button @click="expenseDialog=false">取消</el-button>
          <el-button type="primary" @click="saveExpense">提交审批</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="auditDialog" :title="auditResult === 'PASS' ? '支出审批通过' : '驳回支出'" width="480px">
        <el-form label-width="80px">
          <el-form-item label="支出">
            <span>{{ auditRow.subject }}　<span class="money">¥{{ fmt.money(auditRow.amount) }}</span>　{{ auditRow.reason || '' }}</span>
          </el-form-item>
          <el-form-item label="意见" :required="auditResult === 'REJECT'">
            <el-input v-model="auditOpinion" type="textarea" :rows="3" maxlength="500" show-word-limit
              :placeholder="auditResult === 'PASS' ? '可填写通过意见' : '驳回必须填写理由'" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="auditDialog=false">取消</el-button>
          <el-button :type="auditResult === 'PASS' ? 'primary' : 'danger'" @click="doAudit">确认</el-button>
        </template>
      </el-dialog>
    </div>`,
    setup() {
      const route = VueRouter.useRoute();
      const router = VueRouter.useRouter();
      const user = api.getUser() || {};
      const id = route.params.id;
      const p = ref({});
      const nodes = ref([]);
      const approvals = ref([]);
      const expenses = ref([]);
      const achievements = ref([]);
      const members = ref([]);
      const summary = ref({});
      const loading = ref(false);
      const tab = ref('node');

      const approveDialog = ref(false);
      const approveResult = ref('PASS');
      const approveOpinion = ref('');
      const nodeDialog = ref(false);
      const nodeForm = reactive({ id: null, name: '', planDate: '', actualDate: '', progress: 0, done: 0, remark: '' });
      const expenseDialog = ref(false);
      const expenseForm = reactive({ subject: '', amount: 0, expenseDate: '', reason: '' });
      const auditDialog = ref(false);
      const auditResult = ref('PASS');
      const auditOpinion = ref('');
      const auditRow = ref({});

      const isLeader = computed(() => p.value.leaderId === user.id);
      const canEdit = computed(() => isLeader.value && (p.value.status === 'DRAFT' || p.value.status === 'REJECTED'));
      const canSubmit = computed(() => isLeader.value && (p.value.status === 'DRAFT' || p.value.status === 'REJECTED'));
      const canManageNode = computed(() => isLeader.value
        && (p.value.status === 'DRAFT' || p.value.status === 'RUNNING'));
      const canApprove = computed(() => {
        if (p.value.status === 'PENDING_TEACHER') return user.role === 'TEACHER' && p.value.teacherId === user.id;
        if (p.value.status === 'PENDING_ADMIN') return user.role === 'ADMIN';
        if (p.value.status === 'PENDING_FINISH') return user.role === 'ADMIN';
        return false;
      });
      const canFinishApply = computed(() => isLeader.value && p.value.status === 'RUNNING');
      const canTerminate = computed(() => user.role === 'ADMIN' && p.value.status === 'RUNNING');
      const canOperateFund = computed(() => (isLeader.value || user.role === 'ADMIN') && p.value.status === 'RUNNING');
      const canCancelFinish = computed(() => isLeader.value && p.value.status === 'PENDING_FINISH');
      const canAuditExpense = computed(() => p.value.status === 'RUNNING'
        && (user.role === 'ADMIN' || (user.role === 'TEACHER' && p.value.teacherId === user.id)));

      function resultText(r) {
        return { PASS: '通过', REJECT: '驳回', SUBMIT: '提交', TERMINATE: '终止', CANCEL: '撤销' }[r] || r;
      }
      function expenseStatusText(s) {
        return { PENDING: '待审批', APPROVED: '已通过', REJECTED: '已驳回' }[s] || s || '';
      }
      function expenseTagType(s) {
        return s === 'APPROVED' ? 'success' : (s === 'REJECTED' ? 'danger' : 'warning');
      }
      function initialOf(name) {
        return (name || '?').slice(0, 1);
      }

      // 详情首屏：串行拉取七份数据（项目、节点、审批、支出、成员、经费汇总、成果）
      async function loadAll() {
        loading.value = true;
        try {
          p.value = await api.get('/api/projects/' + id);
          nodes.value = await api.get('/api/projects/' + id + '/nodes');
          approvals.value = await api.get('/api/projects/' + id + '/approvals');
          expenses.value = await api.get('/api/projects/' + id + '/expenses');
          members.value = await api.get('/api/projects/' + id + '/members');
          summary.value = await api.get('/api/projects/' + id + '/fund-summary');
          const ach = await api.get('/api/achievements?projectId=' + id + '&pageNum=1&pageSize=100');
          achievements.value = ach.records || [];
        } finally {
          loading.value = false;
        }
      }

      async function submit() {
        if (!(await api.confirm('提交后进入指导教师审核，期间不可修改，确认提交？', '提交申报'))) {
          return;
        }
        await api.post('/api/projects/' + id + '/submit');
        ElementPlus.ElMessage.success('已提交');
        loadAll();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      function openApprove(result) {
        approveResult.value = result;
        approveOpinion.value = '';
        approveDialog.value = true;
      }
      // 执行审批：提交弹窗中选择的结果与意见，成功后重新拉取详情
      async function doApprove() {
        if (approveResult.value === 'REJECT' && !approveOpinion.value.trim()) {
          ElementPlus.ElMessage.warning('驳回必须填写理由');
          return;
        }
        await api.post('/api/projects/' + id + '/approve', { result: approveResult.value, opinion: approveOpinion.value });
        ElementPlus.ElMessage.success('操作成功');
        approveDialog.value = false;
        loadAll();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      async function finishApply() {
        if (!(await api.confirm('确认提交结题申请？提交后由科研处终审。', '申请结题'))) {
          return;
        }
        await api.post('/api/projects/' + id + '/finish-apply');
        ElementPlus.ElMessage.success('已提交结题申请');
        loadAll();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      // 终止项目：必须填原因，确认后不可撤销，同时会驳回待审支出
      async function terminate() {
        let value;
        try {
          ({ value } = await ElementPlus.ElMessageBox.prompt('请填写终止原因', '终止项目', { inputType: 'textarea' }));
        } catch (e) {
          return;
        }
        await api.post('/api/projects/' + id + '/terminate', { opinion: value });
        ElementPlus.ElMessage.success('项目已终止');
        loadAll();
      }
      function openNode(row) {
        nodeForm.id = row ? row.id : null;
        nodeForm.name = row ? row.name : '';
        nodeForm.planDate = row ? row.planDate : '';
        nodeForm.actualDate = row ? row.actualDate : '';
        nodeForm.progress = row ? (row.progress || 0) : 0;
        nodeForm.done = row ? (row.done || 0) : 0;
        nodeForm.remark = row ? row.remark : '';
        nodeDialog.value = true;
      }
      // 保存里程碑：完成与进度联动，置为完成时后端会补实际日期
      async function saveNode() {
        if (!nodeForm.name) { ElementPlus.ElMessage.warning('请填写节点名称'); return; }
        const payload = { ...nodeForm, planDate: nodeForm.planDate || null, actualDate: nodeForm.actualDate || null };
        await api.post('/api/projects/' + id + '/nodes', payload);
        ElementPlus.ElMessage.success('已保存');
        nodeDialog.value = false;
        loadAll();
      }
      function onDoneChange(v) {
        if (v === 1) {
          nodeForm.progress = 100;
          if (!nodeForm.actualDate) {
            nodeForm.actualDate = fmt.today();
          }
        }
      }
      async function removeNode(row) {
        if (!(await api.confirm('确认删除节点「' + row.name + '」？', '删除节点'))) {
          return;
        }
        await api.del('/api/projects/' + id + '/nodes/' + row.id);
        ElementPlus.ElMessage.success('已删除');
        loadAll();
      }
      function openExpense() {
        expenseForm.subject = (summary.value.subjects && summary.value.subjects[0]) ? summary.value.subjects[0].subject : '';
        expenseForm.amount = 0;
        expenseForm.expenseDate = fmt.today();
        expenseForm.reason = '';
        expenseDialog.value = true;
      }
      async function saveExpense() {
        if (!expenseForm.subject) { ElementPlus.ElMessage.warning('请选择预算科目'); return; }
        if (!expenseForm.amount || expenseForm.amount <= 0) { ElementPlus.ElMessage.warning('请填写支出金额'); return; }
        await api.post('/api/projects/' + id + '/expenses',
          { ...expenseForm, expenseDate: expenseForm.expenseDate || null });
        ElementPlus.ElMessage.success('支出已提交，待指导教师审批');
        expenseDialog.value = false;
        loadAll();
      }
      function openAudit(row, result) {
        auditRow.value = row;
        auditResult.value = result;
        auditOpinion.value = '';
        auditDialog.value = true;
      }
      async function doAudit() {
        if (auditResult.value === 'REJECT' && !auditOpinion.value.trim()) {
          ElementPlus.ElMessage.warning('驳回必须填写理由');
          return;
        }
        await api.post('/api/projects/' + id + '/expenses/' + auditRow.value.id + '/audit',
          { result: auditResult.value, opinion: auditOpinion.value });
        ElementPlus.ElMessage.success('已处理');
        auditDialog.value = false;
        loadAll();
      }
      async function cancelFinish() {
        if (!(await api.confirm('撤销后项目回到执行中，可继续调整节点与支出，确认撤销？', '撤销结题申请'))) {
          return;
        }
        await api.post('/api/projects/' + id + '/finish-cancel');
        ElementPlus.ElMessage.success('已撤销结题申请');
        loadAll();
      }
      async function removeExpense(row) {
        if (!(await api.confirm('确认删除该笔支出？', '删除支出'))) {
          return;
        }
        await api.del('/api/projects/' + id + '/expenses/' + row.id);
        ElementPlus.ElMessage.success('已删除');
        loadAll();
      }

      onMounted(loadAll);
      return {
        p, nodes, approvals, expenses, achievements, members, summary, loading, tab,
        approveDialog, approveResult, approveOpinion, nodeDialog, nodeForm, expenseDialog, expenseForm,
        auditDialog, auditResult, auditOpinion, auditRow,
        canEdit, canSubmit, canApprove, canFinishApply, canTerminate, canOperateFund, canManageNode,
        canCancelFinish, canAuditExpense,
        resultText, expenseStatusText, expenseTagType, initialOf,
        submit, openApprove, doApprove, finishApply, terminate, cancelFinish,
        openNode, saveNode, onDoneChange, removeNode, openExpense, saveExpense, removeExpense,
        openAudit, doAudit
      };
    }
  };
})(window);
