/*
 * 其他视图：待办审批、成果归档、统计报表、系统管理。
 *
 * 报表页用 ECharts 渲染四张图，数据一次取回；窗口尺寸变化时统一 resize，
 * 离开页面销毁实例，避免重复初始化。
 */
(function (global) {
  const Views = global.Views = global.Views || {};
  const { ref, reactive, onMounted, onBeforeUnmount, nextTick, computed } = Vue;

/* 待办审批：待处理项目列表 + 待审支出面板，两类操作共用审批弹窗。 */
  Views.Approvals = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">待办审批</h2>
          <p class="page-sub">{{ user.role === 'ADMIN' ? '科研处终审、结题确认与支出审批' : '需要我审核的项目申报与支出' }}</p>
        </div>
        <div class="page-actions">
          <el-button @click="load">刷新</el-button>
        </div>
      </div>
      <div class="panel">
        <div class="panel-head">
          <strong>待处理项目</strong>
          <div class="grow"></div>
          <span class="muted">{{ rows.length }} 项</span>
        </div>
        <el-table :data="rows" v-loading="loading" size="default" empty-text="暂无待办">
          <el-table-column prop="name" label="项目名称" min-width="240" show-overflow-tooltip />
          <el-table-column prop="leaderName" label="负责人" width="90" />
          <el-table-column prop="deptName" label="学院" width="150" />
          <el-table-column label="预算(元)" width="120" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.budgetTotal) }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="140">
            <template #default="{ row }">
              <el-tag :type="fmt.statusType(row.status)" size="small">{{ row.statusText }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="提交时间" width="150">
            <template #default="{ row }">{{ fmt.dateTime(row.applyTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="$router.push('/projects/' + row.id)">查看</el-button>
              <el-button link type="success" size="small" @click="open(row,'PASS')">通过</el-button>
              <el-button link type="danger" size="small" @click="open(row,'REJECT')">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="panel" style="margin-top:16px">
        <div class="panel-head">
          <strong>待审支出</strong>
          <span class="muted">负责人登记后需由指导教师或科研处审批</span>
          <div class="grow"></div>
          <el-tag v-if="pendingExpenses.length" type="warning" size="small">{{ pendingExpenses.length }} 笔待处理</el-tag>
        </div>
        <el-table :data="pendingExpenses" size="default" empty-text="暂无待审支出">
          <el-table-column prop="projectName" label="项目" min-width="200" show-overflow-tooltip />
          <el-table-column prop="subject" label="科目" width="100" />
          <el-table-column label="金额(元)" width="120" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.amount) }}</span></template>
          </el-table-column>
          <el-table-column label="日期" width="110">
            <template #default="{ row }">{{ fmt.date(row.expenseDate) }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="事由" min-width="180" show-overflow-tooltip />
          <el-table-column prop="operatorName" label="登记人" width="90" />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button link type="success" size="small" @click="openExpense(row,'PASS')">通过</el-button>
              <el-button link type="danger" size="small" @click="openExpense(row,'REJECT')">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-dialog v-model="eDialog" :title="eResult === 'PASS' ? '支出审批通过' : '驳回支出'" width="480px">
        <p style="margin:0 0 12px;color:#4a5a72">
          {{ eCurrent.projectName }}　{{ eCurrent.subject }}　¥{{ fmt.money(eCurrent.amount) }}　{{ eCurrent.operatorName || '' }}
        </p>
        <el-input v-model="eOpinion" type="textarea" :rows="3" maxlength="500" show-word-limit
          :placeholder="eResult === 'PASS' ? '可填写通过意见' : '驳回必须填写理由'" />
        <template #footer>
          <el-button @click="eDialog=false">取消</el-button>
          <el-button :type="eResult === 'PASS' ? 'primary' : 'danger'" @click="confirmExpense">确认</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="dialog" :title="result === 'PASS' ? '审核通过' : '驳回'" width="480px">
        <p style="margin:0 0 12px;color:#4a5a72">项目：{{ current.name }}</p>
        <el-input v-model="opinion" type="textarea" :rows="4" maxlength="500" show-word-limit
          :placeholder="result === 'PASS' ? '可填写通过意见' : '驳回必须填写理由'" />
        <template #footer>
          <el-button @click="dialog=false">取消</el-button>
          <el-button :type="result === 'PASS' ? 'primary' : 'danger'" @click="confirm">确认</el-button>
        </template>
      </el-dialog>
    </div>`,
    setup() {
      const user = api.getUser() || {};
      const rows = ref([]);
      const loading = ref(false);
      const dialog = ref(false);
      const result = ref('PASS');
      const opinion = ref('');
      const current = ref({});
      const pendingExpenses = ref([]);
      const eDialog = ref(false);
      const eResult = ref('PASS');
      const eOpinion = ref('');
      const eCurrent = ref({});

      // 待办：先取待处理项目，再按角色补取待审支出；后一步失败不影响已渲染的列表
      async function load() {
        loading.value = true;
        try {
          const page = await api.get('/api/projects?scope=todo&pageNum=1&pageSize=50');
          rows.value = page.records || [];
          if (user.role === 'ADMIN' || user.role === 'TEACHER') {
            pendingExpenses.value = await api.get('/api/expenses/pending');
          }
        } finally {
          loading.value = false;
        }
      }
      function openExpense(row, r) {
        eCurrent.value = row;
        eResult.value = r;
        eOpinion.value = '';
        eDialog.value = true;
      }
      // 审批支出：通过或驳回，驳回必须填意见
      async function confirmExpense() {
        if (eResult.value === 'REJECT' && !eOpinion.value.trim()) {
          ElementPlus.ElMessage.warning('驳回必须填写理由');
          return;
        }
        await api.post('/api/projects/' + eCurrent.value.projectId + '/expenses/' + eCurrent.value.id + '/audit',
          { result: eResult.value, opinion: eOpinion.value });
        ElementPlus.ElMessage.success('操作成功');
        eDialog.value = false;
        load();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      function open(row, r) {
        current.value = row;
        result.value = r;
        opinion.value = '';
        dialog.value = true;
      }
      async function confirm() {
        if (result.value === 'REJECT' && !opinion.value) {
          ElementPlus.ElMessage.warning('驳回必须填写理由');
          return;
        }
        await api.post('/api/projects/' + current.value.id + '/approve', { result: result.value, opinion: opinion.value });
        ElementPlus.ElMessage.success('操作成功');
        dialog.value = false;
        load();
        window.dispatchEvent(new Event('urpms:refresh-todo'));
      }
      onMounted(load);
      return { user, rows, loading, dialog, result, opinion, current, load, open, confirm,
        pendingExpenses, eDialog, eResult, eOpinion, eCurrent, openExpense, confirmExpense };
    }
  };

/* 成果归档：列表与登记/编辑弹窗，按后端返回的可见范围渲染。 */
  Views.Achievements = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">成果归档</h2>
          <p class="page-sub">论文、专利、软著与获奖登记；同名同类型成果在项目内自动查重</p>
        </div>
        <div class="page-actions">
          <el-button type="primary" @click="open()">登记成果</el-button>
        </div>
      </div>
      <div class="panel">
        <div class="toolbar">
          <el-input v-model="keyword" placeholder="成果名称" style="width:220px" clearable @keyup.enter="load" />
          <el-select v-model="type" placeholder="全部类型" style="width:150px" clearable @change="load">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
          <el-button type="primary" @click="load">查询</el-button>
        </div>
        <el-table :data="rows" v-loading="loading" size="default" empty-text="暂无成果">
          <el-table-column prop="name" label="成果名称" min-width="240" show-overflow-tooltip />
          <el-table-column prop="type" label="类型" width="110" />
          <el-table-column prop="level" label="级别" width="110" />
          <el-table-column prop="projectName" label="关联项目" min-width="200" show-overflow-tooltip />
          <el-table-column prop="author" label="作者" width="150" />
          <el-table-column label="时间" width="110">
            <template #default="{ row }">{{ fmt.date(row.publishDate) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="130">
            <template #default="{ row }">
              <template v-if="canEdit(row)">
                <el-button link type="primary" size="small" @click="open(row)">编辑</el-button>
                <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <div style="display:flex;justify-content:flex-end;margin-top:14px">
          <el-pagination v-model:current-page="pageNum" :page-size="10" :total="total"
            layout="total, prev, pager, next" @current-change="load" />
        </div>
      </div>

      <el-dialog v-model="dialog" :title="form.id ? '编辑成果' : '登记成果'" width="580px">
        <el-form :model="form" label-width="90px">
          <el-form-item label="成果名称" required>
            <el-input v-model="form.name" maxlength="200" show-word-limit />
          </el-form-item>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item label="类型" required>
                <el-select v-model="form.type" style="width:100%">
                  <el-option v-for="t in types" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="级别">
                <el-select v-model="form.level" style="width:100%" clearable>
                  <el-option v-for="t in levels" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="关联项目">
            <el-select v-model="form.projectId" style="width:100%" clearable filterable placeholder="可选择关联项目">
              <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="作者">
            <el-input v-model="form.author" placeholder="多人用顿号分隔" maxlength="200" show-word-limit />
          </el-form-item>
          <el-form-item label="发表时间">
            <el-date-picker v-model="form.publishDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
          </el-form-item>
          <el-form-item label="备注">
            <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialog=false">取消</el-button>
          <el-button type="primary" @click="save">保存</el-button>
        </template>
      </el-dialog>
    </div>`,
    setup() {
      const types = ['期刊论文', '会议论文', '发明专利', '软件著作权', '专著', '获奖'];
      const levels = ['国家级', '省级', '校级', '核心期刊', 'SCI', 'EI'];
      const user = api.getUser() || {};
      const isAdmin = user.role === 'ADMIN';
      const rows = ref([]);
      const projects = ref([]);
      const loading = ref(false);
      const dialog = ref(false);
      const keyword = ref('');
      const type = ref('');
      const pageNum = ref(1);
      const total = ref(0);
      const form = reactive({ id: null, name: '', type: '', level: '', projectId: null, author: '', publishDate: '', remark: '' });

      async function load() {
        loading.value = true;
        try {
          const params = new URLSearchParams({ pageNum: pageNum.value, pageSize: 10 });
          if (keyword.value) params.append('keyword', keyword.value);
          if (type.value) params.append('type', type.value);
          const page = await api.get('/api/achievements?' + params.toString());
          rows.value = page.records || [];
          total.value = page.total || 0;
        } finally {
          loading.value = false;
        }
      }
      function open(row) {
        form.id = row ? row.id : null;
        form.name = row ? row.name : '';
        form.type = row ? row.type : '期刊论文';
        form.level = row ? row.level : '';
        form.projectId = row ? row.projectId : null;
        form.author = row ? row.author : '';
        form.publishDate = row ? row.publishDate : '';
        form.remark = row ? row.remark : '';
        dialog.value = true;
      }
      // 登记或修改成果：挂项目时校验归属，独立成果可留空
      async function save() {
        if (!form.name) { ElementPlus.ElMessage.warning('请填写成果名称'); return; }
        const payload = { ...form, publishDate: form.publishDate || null };
        if (form.id) {
          await api.put('/api/achievements/' + form.id, payload);
        } else {
          await api.post('/api/achievements', payload);
        }
        ElementPlus.ElMessage.success('已保存');
        dialog.value = false;
        load();
      }
      async function remove(row) {
        if (!(await api.confirm('确认删除成果「' + row.name + '」？', '删除成果'))) {
          return;
        }
        await api.del('/api/achievements/' + row.id);
        ElementPlus.ElMessage.success('已删除');
        load();
      }
      function canEdit(row) {
        return isAdmin || row.ownerId === user.id;
      }
      onMounted(async () => {
        const url = isAdmin
          ? '/api/projects?pageNum=1&pageSize=100'
          : '/api/projects?scope=mine&pageNum=1&pageSize=100';
        const page = await api.get(url);
        projects.value = page.records || [];
        load();
      });
      return { types, levels, rows, projects, loading, dialog, keyword, type, pageNum, total,
        form, load, open, save, remove, canEdit };
    }
  };

/* 统计报表：四张 ECharts 图 + 经费执行明细表，数据一次请求取回。 */
  Views.Reports = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">统计报表</h2>
          <p class="page-sub">统计范围与当前账号的数据权限一致；金额均为已通过审批的支出</p>
        </div>
      </div>

      <div class="stat-grid">
        <div class="stat-card"><div class="label">项目总数</div><div class="value">{{ o.projectTotal || 0 }}</div></div>
        <div class="stat-card"><div class="label">在执行</div><div class="value">{{ o.runningCount || 0 }}</div></div>
        <div class="stat-card"><div class="label">预算总额（元）</div><div class="value" style="font-size:20px">¥{{ fmt.money(o.budgetTotal) }}</div></div>
        <div class="stat-card"><div class="label">已支出（元）</div><div class="value" style="font-size:20px">¥{{ fmt.money(o.usedTotal) }}</div>
          <div class="sub">执行率 {{ o.budgetRate || 0 }}%</div></div>
      </div>

      <el-row :gutter="16">
        <el-col :span="12"><div class="panel"><div class="panel-head"><strong>项目类型分布</strong></div><div id="c1" class="chart-box"></div></div></el-col>
        <el-col :span="12"><div class="panel"><div class="panel-head"><strong>项目状态分布</strong></div><div id="c2" class="chart-box"></div></div></el-col>
      </el-row>

      <el-row :gutter="16" style="margin-top:16px">
        <el-col :span="12"><div class="panel"><div class="panel-head"><strong>经费科目结构</strong></div><div id="c3" class="chart-box"></div></div></el-col>
        <el-col :span="12"><div class="panel"><div class="panel-head"><strong>各学院项目数</strong></div><div id="c4" class="chart-box"></div></div></el-col>
      </el-row>

      <div class="panel" style="margin-top:16px">
        <div class="panel-head"><strong>近 12 个月经费支出趋势（元）</strong></div>
        <div id="c5" style="height:280px;width:100%"></div>
      </div>

      <div class="panel section-gap">
        <div class="panel-head"><strong>经费使用情况明细</strong></div>
        <el-table :data="charts.fundRows || []" size="small" max-height="420">
          <el-table-column prop="name" label="项目名称" min-width="250" show-overflow-tooltip />
          <el-table-column prop="dept" label="学院" width="150" />
          <el-table-column prop="statusText" label="状态" width="110" />
          <el-table-column label="预算(元)" width="130" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.budget) }}</span></template>
          </el-table-column>
          <el-table-column label="已支出(元)" width="130" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.used) }}</span></template>
          </el-table-column>
          <el-table-column label="剩余(元)" width="130" align="right">
            <template #default="{ row }"><span class="money">{{ fmt.money(row.remain) }}</span></template>
          </el-table-column>
          <el-table-column label="执行率" width="160">
            <template #default="{ row }">
              <el-progress :percentage="row.rate || 0" :stroke-width="10"
                :color="row.rate >= 90 ? '#9F2F2D' : '#1F5C4D'" />
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>`,
    setup() {
      const o = ref({});
      const charts = ref({});
      const instances = [];
      const PALETTE = ['#2F6B5F', '#C08A2E', '#3A6EA5', '#A4503F', '#6B5B95', '#7A8B5A', '#4F7A8A'];

      // 环形图：统一图例、标签与配色，避免四张图风格漂移
      function pie(id, data, name) {
        const el = document.getElementById(id);
        if (!el) return;
        const chart = echarts.init(el);
        const list = (data && data.length) ? data : [{ name: '暂无数据', value: 1 }];
        chart.setOption({
          color: PALETTE,
          tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
          legend: {
            orient: 'vertical', right: 8, top: 'middle', itemWidth: 9, itemHeight: 9,
            itemGap: 9, textStyle: { fontSize: 11, color: '#6F7270' }
          },
          series: [{
            name, type: 'pie', radius: ['34%', '58%'], center: ['30%', '50%'],
            avoidLabelOverlap: true,
            label: { show: false },
            labelLine: { show: false },
            emphasis: { label: { show: true, fontSize: 12, formatter: '{d}%' } },
            data: list
          }]
        });
        instances.push(chart);
      }
      // 横向柱状图：学院名较长，左侧预留固定宽度
      function bar(id, data) {
        const el = document.getElementById(id);
        if (!el) return;
        const chart = echarts.init(el);
        chart.setOption({
          color: ['#2F6B5F'],
          grid: { left: 118, right: 46, top: 16, bottom: 24 },
          tooltip: { trigger: 'axis' },
          xAxis: { type: 'value', splitLine: { lineStyle: { color: '#EFEDE8' } }, minInterval: 1 },
          yAxis: {
            type: 'category', data: (data || []).map(d => d.name),
            axisLine: { show: false }, axisTick: { show: false },
            axisLabel: {
              fontSize: 11, color: '#6F7270',
              formatter: (v) => (v && v.length > 8) ? v.slice(0, 8) + '…' : v
            }
          },
          series: [{ type: 'bar', barWidth: 16, itemStyle: { borderRadius: [0, 4, 4, 0] },
            label: { show: true, position: 'right', fontSize: 11, color: '#6F7270' },
            data: (data || []).map(d => d.value) }]
        });
        instances.push(chart);
      }
      // 折线图：近 12 个月支出趋势，用淡面积做弱强调
      function line(id, labels, values) {
        const el = document.getElementById(id);
        if (!el) return;
        const chart = echarts.init(el);
        chart.setOption({
          color: ['#3A6EA5'],
          grid: { left: 60, right: 24, top: 20, bottom: 40 },
          tooltip: { trigger: 'axis' },
          xAxis: { type: 'category', data: labels || [], axisLabel: { fontSize: 11, rotate: 30 } },
          yAxis: { type: 'value', splitLine: { lineStyle: { color: '#EFEDE8' } } },
          series: [{ type: 'line', smooth: true, symbolSize: 6, lineStyle: { width: 2 },
            areaStyle: { opacity: .08 },
            data: (values || []).map(v => Number(v)) }]
        });
        instances.push(chart);
      }

      function onResize() { instances.forEach(c => c.resize()); }

      onMounted(async () => {
        o.value = await api.get('/api/reports/overview');
        charts.value = await api.get('/api/reports/charts');
        await nextTick();
        pie('c1', charts.value.typeDist, '项目类型');
        const STATUS_COLOR = {
          '草稿': '#B9B5AC', '待指导教师审核': '#C08A2E', '待科研处审批': '#A9741F',
          '执行中': '#2F6B5F', '待结题': '#3A6EA5', '已结题': '#6B5B95',
          '已驳回': '#A4503F', '已终止': '#8A8D8A'
        };
        const statusData = (charts.value.statusDist || []).map(d => ({
          ...d, itemStyle: { color: STATUS_COLOR[d.name] || '#8A8D8A' }
        }));
        pie('c2', statusData, '项目状态');
        pie('c3', (charts.value.subjectDist || []).map(d => ({ name: d.name, value: Number(d.value) })), '经费科目');
        bar('c4', charts.value.deptDist);
        line('c5', charts.value.monthLabels, charts.value.monthValues);
        window.addEventListener('resize', onResize);
      });
      onBeforeUnmount(() => {
        window.removeEventListener('resize', onResize);
        instances.forEach(c => c.dispose());
      });
      return { o, charts };
    }
  };

/* 系统管理：用户、学院、操作日志三个页签，仅管理员可进入（路由 meta.roles 已限制）。 */
  Views.Users = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">系统管理</h2>
          <p class="page-sub">用户、学院、通知与操作日志；学院代码用于生成项目编号</p>
        </div>
        <div class="page-actions">
          <el-button type="primary" @click="open()">新增用户</el-button>
        </div>
      </div>

      <div class="panel">
        <el-tabs v-model="tab">
          <el-tab-pane label="用户账号" name="user">
            <el-table :data="users" v-loading="loading" size="small">
              <el-table-column prop="username" label="账号" width="110" />
              <el-table-column prop="realName" label="姓名" width="110" />
              <el-table-column label="角色" width="140">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.role === 'ADMIN' ? 'danger' : (row.role === 'TEACHER' ? 'warning' : 'primary')">
                    {{ fmt.roleText(row.role) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="deptName" label="所属学院" width="180" />
              <el-table-column prop="title" label="职称/身份" width="140" />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-switch :model-value="row.status === 1" :disabled="row.id === currentUser.id"
                    @change="v => toggleStatus(row, v)" />
                </template>
              </el-table-column>
              <el-table-column label="操作" width="180">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="open(row)">编辑</el-button>
                  <el-button link type="warning" size="small" @click="reset(row)">重置密码</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="学院维护" name="dept">
            <div class="toolbar">
              <span class="muted">学院代码用于生成项目编号，删除前需先清空该学院下的用户与项目</span>
              <div class="grow"></div>
              <el-button type="primary" size="small" @click="openDept()">新增学院</el-button>
            </div>
            <el-table :data="depts" size="small" empty-text="暂无学院">
              <el-table-column prop="name" label="学院名称" min-width="240" />
              <el-table-column prop="code" label="学院代码" width="160" />
              <el-table-column label="操作" width="150">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="openDept(row)">编辑</el-button>
                  <el-button link type="danger" size="small" @click="removeDept(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-tab-pane>

          <el-tab-pane label="操作日志" name="log">
            <el-table :data="logs" size="small" max-height="460">
              <el-table-column prop="createTime" label="时间" width="160">
                <template #default="{ row }">{{ fmt.dateTime(row.createTime) }}</template>
              </el-table-column>
              <el-table-column prop="username" label="操作人" width="110" />
              <el-table-column prop="action" label="动作" width="140" />
              <el-table-column prop="target" label="对象" min-width="220" show-overflow-tooltip />
              <el-table-column prop="ip" label="IP" width="140" />
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </div>

      <el-dialog v-model="dialog" :title="form.id ? '编辑用户' : '新增用户'" width="520px">
        <el-form :model="form" label-width="90px">
          <el-form-item label="账号" required>
            <el-input v-model="form.username" :disabled="!!form.id" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="姓名" required>
            <el-input v-model="form.realName" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="角色">
            <el-select v-model="form.role" style="width:100%">
              <el-option label="学生" value="STUDENT" />
              <el-option label="教师" value="TEACHER" />
              <el-option label="科研处管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item label="所属学院">
            <el-select v-model="form.deptId" style="width:100%" clearable>
              <el-option v-for="d in depts" :key="d.id" :label="d.name" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="职称/身份">
            <el-input v-model="form.title" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="form.email" maxlength="100" placeholder="name@example.com" />
          </el-form-item>
          <el-form-item label="联系电话">
            <el-input v-model="form.phone" maxlength="30" placeholder="手机或办公电话" />
          </el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="form.status" :active-value="1" :inactive-value="0"
              active-text="正常" inactive-text="停用" />
          </el-form-item>
          <el-form-item label="初始密码">
            <el-input v-model="form.password" type="password" show-password maxlength="32"
              :placeholder="form.id ? '留空表示不修改' : '默认 123456'" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialog=false">取消</el-button>
          <el-button type="primary" @click="save">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="deptDialog" :title="deptForm.id ? '编辑学院' : '新增学院'" width="460px">
        <el-form :model="deptForm" label-width="90px">
          <el-form-item label="学院名称" required>
            <el-input v-model="deptForm.name" maxlength="64" show-word-limit />
          </el-form-item>
          <el-form-item label="学院代码" required>
            <el-input v-model="deptForm.code" maxlength="16" show-word-limit placeholder="如 CS" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="deptDialog=false">取消</el-button>
          <el-button type="primary" @click="saveDept">保存</el-button>
        </template>
      </el-dialog>
    </div>`,
    setup() {
      const tab = ref('user');
      const currentUser = api.getUser() || {};
      const users = ref([]);
      const logs = ref([]);
      const depts = ref([]);
      const loading = ref(false);
      const dialog = ref(false);
      const deptDialog = ref(false);
      const deptForm = reactive({ id: null, name: '', code: '' });
      const form = reactive({ id: null, username: '', realName: '', role: 'STUDENT',
        deptId: null, title: '', email: '', phone: '', password: '', status: 1 });

      async function load() {
        loading.value = true;
        try {
          users.value = await api.get('/api/system/users');
          logs.value = await api.get('/api/system/logs?limit=80');
          depts.value = (await api.get('/api/system/options')).depts || [];
        } finally {
          loading.value = false;
        }
      }
      function open(row) {
        form.id = row ? row.id : null;
        form.username = row ? row.username : '';
        form.realName = row ? row.realName : '';
        form.role = row ? row.role : 'STUDENT';
        form.deptId = row ? row.deptId : null;
        form.title = row ? row.title : '';
        form.email = row ? row.email : '';
        form.phone = row ? row.phone : '';
        form.password = '';
        form.status = row ? row.status : 1;
        dialog.value = true;
      }
      // 保存用户：新增未填口令默认 123456，编辑时留空表示不修改
      async function save() {
        if (!form.username || !form.realName) { ElementPlus.ElMessage.warning('请填写账号与姓名'); return; }
        await api.post('/api/system/users', { ...form });
        ElementPlus.ElMessage.success('已保存');
        dialog.value = false;
        load();
      }
      async function reset(row) {
        if (!(await api.confirm('将「' + row.realName + '」的密码重置为 123456？', '重置密码'))) {
          return;
        }
        await api.post('/api/system/users/' + row.id + '/reset-password', {});
        ElementPlus.ElMessage.success('密码已重置为 123456');
      }
      // 启用/停用：停用后该用户的下一次请求会被拦截器注销会话
      async function toggleStatus(row, enabled) {
        const status = enabled ? 1 : 0;
        if (status === 0 && !(await api.confirm('停用后「' + row.realName + '」将无法登录，确认停用？', '停用账号'))) {
          load();
          return;
        }
        await api.post('/api/system/users', { ...row, status });
        ElementPlus.ElMessage.success(status === 1 ? '已启用' : '已停用');
        load();
      }
      function openDept(row) {
        deptForm.id = row ? row.id : null;
        deptForm.name = row ? row.name : '';
        deptForm.code = row ? row.code : '';
        deptDialog.value = true;
      }
      async function saveDept() {
        if (!deptForm.name || !deptForm.code) {
          ElementPlus.ElMessage.warning('请填写学院名称与学院代码');
          return;
        }
        await api.post('/api/system/depts', { ...deptForm });
        ElementPlus.ElMessage.success('已保存');
        deptDialog.value = false;
        load();
      }
      async function removeDept(row) {
        if (!(await api.confirm('确认删除学院「' + row.name + '」？', '删除学院'))) {
          return;
        }
        await api.del('/api/system/depts/' + row.id);
        ElementPlus.ElMessage.success('已删除');
        load();
      }
      onMounted(load);
      return { tab, currentUser, users, logs, depts, loading, dialog, deptDialog, deptForm,
        form, load, open, save, reset, toggleStatus, openDept, saveDept, removeDept };
    }
  };
})(window);
