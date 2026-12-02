/* 通用视图：登录、首页、通知公告 */
(function (global) {
  const Views = global.Views = global.Views || {};
  const { ref, reactive, onMounted, computed, inject } = Vue;

  Views.Login = {
    template: `
    <div class="login-wrap">
      <div class="login-card">
        <div class="login-title">高校科研项目管理信息系统</div>
        <div class="login-sub">University Research Project Management System</div>
        <el-form :model="form" @keyup.enter="submit" label-position="top">
          <el-form-item label="账号">
            <el-input v-model="form.username" placeholder="请输入账号" size="large" clearable />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" size="large" show-password />
          </el-form-item>
          <el-button type="primary" size="large" style="width:100%;margin-top:6px" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form>
        <div class="demo-tip">
          演示账号（密码均为 <b>123456</b>）<br>
          管理员 <b>admin</b>　教师 <b>t001</b> / <b>t002</b>　学生 <b>s001</b> / <b>s002</b> / <b>s003</b>
        </div>
      </div>
    </div>`,
    setup() {
      const form = reactive({ username: 'admin', password: '123456' });
      const loading = ref(false);
      const router = VueRouter.useRouter();
      async function submit() {
        if (!form.username || !form.password) {
          ElementPlus.ElMessage.warning('请输入账号与密码');
          return;
        }
        loading.value = true;
        try {
          const user = await api.post('/api/auth/login', { username: form.username, password: form.password });
          api.setUser(user);
          ElementPlus.ElMessage.success('欢迎回来，' + user.realName);
          router.replace('/');
        } catch (e) {
          /* 已提示 */
        } finally {
          loading.value = false;
        }
      }
      return { form, loading, submit };
    }
  };

  Views.Dashboard = {
    template: `
    <div>
      <div class="toolbar">
        <h2 class="page-title" style="margin:0">工作台</h2>
        <span class="muted">{{ today }}</span>
        <div class="grow"></div>
        <el-tag v-if="user" type="info" effect="plain">{{ roleText }} · {{ user.deptName || '科研处' }}</el-tag>
      </div>

      <div class="stat-grid">
        <div class="stat-card" v-for="c in cards" :key="c.label">
          <div class="label">{{ c.label }}</div>
          <div class="value" :style="{ color: c.color || '#1f3c68' }">{{ c.value }}</div>
          <div class="sub">{{ c.sub }}</div>
        </div>
      </div>

      <el-row :gutter="16">
        <el-col :span="14">
          <div class="panel">
            <div class="toolbar">
              <strong>待办事项</strong>
              <div class="grow"></div>
              <el-button link type="primary" @click="$router.push(todoLink)">查看全部</el-button>
            </div>
            <el-table :data="todos" size="small" empty-text="暂无待办">
              <el-table-column prop="name" label="项目名称" min-width="200" show-overflow-tooltip />
              <el-table-column prop="leaderName" label="负责人" width="90" />
              <el-table-column label="状态" width="130">
                <template #default="{ row }">
                  <el-tag :type="fmt.statusType(row.status)" size="small">{{ row.statusText }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="$router.push('/projects/' + row.id)">处理</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-col>
        <el-col :span="10">
          <div class="panel">
            <div class="toolbar">
              <strong>通知公告</strong>
              <div class="grow"></div>
              <el-button link type="primary" @click="$router.push('/notices')">更多</el-button>
            </div>
            <div v-for="n in notices" :key="n.id" style="padding:10px 0;border-bottom:1px dashed #e8edf5">
              <div style="font-size:14px;color:#1f2f4a">{{ n.title }}</div>
              <div class="muted" style="margin-top:4px">{{ fmt.date(n.createTime) }} · {{ n.publisher }}</div>
            </div>
            <el-empty v-if="!notices.length" description="暂无通知" :image-size="60" />
          </div>
        </el-col>
      </el-row>
    </div>`,
    setup() {
      const user = ref(api.getUser());
      const overview = ref({});
      const todos = ref([]);
      const notices = ref([]);
      const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' });
      const roleText = computed(() => fmt.roleText(user.value && user.value.role));
      const todoLink = computed(() => (user.value && user.value.role === 'STUDENT') ? '/projects' : '/approvals');

      const cards = computed(() => {
        const o = overview.value || {};
        return [
          { label: '项目总数', value: o.projectTotal || 0, sub: '当前可见范围' },
          { label: '在研项目', value: o.runningCount || 0, sub: '执行中', color: '#1d6f42' },
          { label: '待处理', value: o.todoCount || 0, sub: '需要我处理', color: '#b26a00' },
          { label: '已结题', value: o.finishedCount || 0, sub: '完成归档' },
          { label: '批复预算', value: '¥' + fmt.money(o.budgetTotal || 0), sub: '已立项项目合计' },
          { label: '已支出', value: '¥' + fmt.money(o.usedTotal || 0), sub: '执行率 ' + (o.budgetRate || 0) + '%', color: '#2b5a9b' },
          { label: '科研成果', value: o.achievementCount || 0, sub: '论文/专利/软著等' },
          ...((user.value && user.value.role !== 'STUDENT')
            ? [{ label: '待审支出', value: o.pendingExpenseCount || 0, sub: '需我审批', color: '#b26a00' }]
            : [])
        ];
      });

      onMounted(async () => {
        try {
          const me = await api.get('/api/auth/me');
          user.value = me;
          api.setUser(me);
        } catch (e) { /* ignore */ }
        overview.value = await api.get('/api/reports/overview');
        const page = await api.get('/api/projects?scope=todo&pageNum=1&pageSize=6');
        todos.value = page.records || [];
        notices.value = (await api.get('/api/system/notices')).slice(0, 4);
      });

      return { user, overview, todos, notices, today, cards, roleText, todoLink };
    }
  };

  Views.Notices = {
    template: `
    <div>
      <div class="toolbar">
        <h2 class="page-title" style="margin:0">通知公告</h2>
        <div class="grow"></div>
        <el-button v-if="isAdmin" type="primary" @click="openEdit()">发布通知</el-button>
      </div>
      <div class="panel">
        <div v-for="n in list" :key="n.id" style="padding:14px 0;border-bottom:1px solid #eef2f8">
          <div style="display:flex;align-items:center">
            <strong style="font-size:15px;color:#1f2f4a">{{ n.title }}</strong>
            <span class="muted" style="margin-left:12px">{{ fmt.dateTime(n.createTime) }} · {{ n.publisher }}</span>
            <div style="flex:1"></div>
            <el-button v-if="isAdmin" link type="primary" size="small" @click="openEdit(n)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" size="small" @click="remove(n)">删除</el-button>
          </div>
          <div style="margin-top:8px;color:#4a5a72;line-height:1.8;font-size:14px">{{ n.content }}</div>
        </div>
        <el-empty v-if="!list.length" description="暂无通知" />
      </div>

      <el-dialog v-model="dialog" :title="form.id ? '编辑通知' : '发布通知'" width="560px">
        <el-form :model="form" label-width="70px">
          <el-form-item label="标题">
            <el-input v-model="form.title" maxlength="200" show-word-limit />
          </el-form-item>
          <el-form-item label="内容">
            <el-input v-model="form.content" type="textarea" :rows="5" maxlength="2000" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="dialog=false">取消</el-button>
          <el-button type="primary" @click="save">{{ form.id ? '保存' : '发布' }}</el-button>
        </template>
      </el-dialog>
    </div>`,
    setup() {
      const list = ref([]);
      const dialog = ref(false);
      const form = reactive({ id: null, title: '', content: '' });
      const user = api.getUser() || {};
      const isAdmin = user.role === 'ADMIN';

      async function load() {
        list.value = await api.get('/api/system/notices');
      }
      function openEdit(n) {
        form.id = n ? n.id : null;
        form.title = n ? n.title : '';
        form.content = n ? n.content : '';
        dialog.value = true;
      }
      async function save() {
        if (!form.title) {
          ElementPlus.ElMessage.warning('请填写标题');
          return;
        }
        await api.post('/api/system/notices', { ...form });
        ElementPlus.ElMessage.success('已发布');
        dialog.value = false;
        load();
      }
      async function remove(n) {
        if (!(await api.confirm('确认删除该通知？', '删除通知'))) {
          return;
        }
        await api.del('/api/system/notices/' + n.id);
        ElementPlus.ElMessage.success('已删除');
        load();
      }
      onMounted(load);
      return { list, dialog, form, isAdmin, openEdit, save, remove };
    }
  };
})(window);
