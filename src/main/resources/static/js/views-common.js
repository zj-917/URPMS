/*
 * 通用视图：登录、工作台、个人中心、通知公告。
 *
 * 每个 Views.X 是一个页面级组件（template 字符串 + setup 返回的响应式状态），
 * 由 app.js 的路由挂载。本文件不承载业务规则，只负责取数与渲染；
 * 按钮显隐按角色判断，真正的权限校验在后端。
 */
(function (global) {
  const Views = global.Views = global.Views || {};
  const { ref, reactive, onMounted, computed } = Vue;

/* 登录页：左侧品牌说明、右侧表单。演示账号直接展示，方便验收时切换角色。 */
  Views.Login = {
    template: `
    <div class="login-wrap">
      <section class="login-brand">
        <div class="mark">U</div>
        <h1>把科研项目的每一步，<br>落在同一处。</h1>
        <p>从申报、两级审批到进度跟踪、经费执行与成果归档，所有环节共用一套数据与权限，不再靠表格和邮件来回核对。</p>
        <div class="facts">
          <div><b>全流程</b><small>申报到结题</small></div>
          <div><b>三角色</b><small>学生 / 教师 / 科研处</small></div>
          <div><b>可追溯</b><small>审批与额度留痕</small></div>
        </div>
      </section>

      <section class="login-panel">
        <div class="login-card">
          <div class="eyebrow">URPMS · 科研项目管理</div>
          <div class="login-title">登录</div>
          <div class="login-sub">使用校内账号进入系统</div>
          <el-form :model="form" @keyup.enter="submit" label-position="top">
            <el-form-item label="账号">
              <el-input v-model="form.username" placeholder="学号或工号" size="large" clearable />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="form.password" type="password" placeholder="登录密码" size="large" show-password />
            </el-form-item>
            <el-button type="primary" size="large" style="width:100%;margin-top:4px"
              :loading="loading" @click="submit">登 录</el-button>
          </el-form>
          <div class="demo-tip">
            演示账号（密码均为 <b>123456</b>）<br>
            管理员 <b>admin</b>　教师 <b>t001</b> / <b>t002</b><br>
            学生 <b>s001</b> / <b>s002</b> / <b>s003</b>
          </div>
        </div>
      </section>
    </div>`,
    setup() {
      const form = reactive({ username: 'admin', password: '123456' });
      const loading = ref(false);
      const router = VueRouter.useRouter();
      // 登录：成功后缓存用户并跳转首页；失败提示由 api.js 统一处理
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

/* 工作台：指标卡、经费执行进度、状态分布、待办与通知双栏。数据来自 /reports/overview。 */
  Views.Dashboard = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">工作台</h2>
          <p class="page-sub">{{ today }} · {{ roleText }} · {{ user.deptName || '科研处' }}</p>
        </div>
        <div class="page-actions">
          <el-button v-if="isStudent" type="primary" @click="$router.push('/projects/new')">申报新项目</el-button>
          <el-button @click="$router.push(todoLink)">处理待办</el-button>
        </div>
      </div>

      <div class="stat-grid">
        <div class="stat-card" v-for="c in primaryCards" :key="c.label">
          <div class="label">{{ c.label }}</div>
          <div class="value">{{ c.value }}</div>
          <div class="sub">{{ c.sub }}</div>
        </div>
      </div>

      <div class="split">
        <div class="stack">
          <div class="panel">
            <div class="panel-head">
              <strong>经费执行</strong>
              <span class="muted">批复预算 ¥{{ fmt.money(overview.budgetTotal || 0) }} · 已支出 ¥{{ fmt.money(overview.usedTotal || 0) }}</span>
              <div class="grow"></div>
              <b class="rate">{{ overview.budgetRate || 0 }}%</b>
            </div>
            <el-progress :percentage="Math.min(overview.budgetRate || 0, 100)" :show-text="false"
              :stroke-width="8" color="#1F5C4D" />
            <div class="exec-foot">
              <span>待审批支出 {{ overview.pendingExpenseCount || 0 }} 笔</span>
              <span>成果 {{ overview.achievementCount || 0 }} 项</span>
            </div>
          </div>

          <div class="panel">
            <div class="panel-head">
              <strong>待办事项</strong>
              <div class="grow"></div>
              <el-button link type="primary" @click="$router.push(todoLink)">查看全部</el-button>
            </div>
            <el-table :data="todos" size="small" empty-text="暂无待办">
              <el-table-column prop="name" label="项目" min-width="220" show-overflow-tooltip />
              <el-table-column prop="leaderName" label="负责人" width="86" />
              <el-table-column label="状态" width="120">
                <template #default="{ row }">
                  <el-tag :type="fmt.statusType(row.status)" size="small">{{ row.statusText }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="" width="70" align="right">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="$router.push('/projects/' + row.id)">处理</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>

        <div class="stack">
          <div class="panel">
            <div class="panel-head">
              <strong>项目状态分布</strong>
            </div>
            <div class="mini-stats">
              <div v-for="s in statusMini" :key="s.label" class="mini-stat">
                <span class="dot" :style="{ background: s.color }"></span>
                <span class="name">{{ s.label }}</span>
                <b>{{ s.value }}</b>
              </div>
            </div>
          </div>

          <div class="panel">
            <div class="panel-head">
              <strong>通知公告</strong>
              <div class="grow"></div>
              <el-button link type="primary" @click="$router.push('/notices')">更多</el-button>
            </div>
            <div v-for="n in notices" :key="n.id" class="notice-row">
              <div class="t">{{ n.title }}</div>
              <div class="m">{{ fmt.date(n.createTime) }} · {{ n.publisher }}</div>
            </div>
            <el-empty v-if="!notices.length" description="暂无通知" :image-size="54" />
          </div>
        </div>
      </div>
    </div>`,
    setup() {
      const user = ref(api.getUser());
      const overview = ref({});
      const todos = ref([]);
      const notices = ref([]);
      const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: 'long', day: 'numeric', weekday: 'long' });
      const roleText = computed(() => fmt.roleText(user.value && user.value.role));
      const isStudent = computed(() => user.value && user.value.role === 'STUDENT');
      const todoLink = computed(() => (isStudent.value ? '/projects' : '/approvals'));

      const primaryCards = computed(() => {
        const o = overview.value || {};
        const list = [
          { label: '项目总数', value: o.projectTotal || 0, sub: '当前可见范围' },
          { label: '在研项目', value: o.runningCount || 0, sub: '执行中' },
          { label: '待处理', value: o.todoCount || 0, sub: '需要我处理' },
          { label: '已结题', value: o.finishedCount || 0, sub: '完成归档' }
        ];
        if (!isStudent.value) {
          list.push({ label: '待审支出', value: o.pendingExpenseCount || 0, sub: '需我审批' });
        }
        return list;
      });

      const statusMini = computed(() => {
        const o = overview.value || {};
        return [
          { label: '执行中', value: o.runningCount || 0, color: '#2E6B45' },
          { label: '待处理', value: o.todoCount || 0, color: '#8A5B12' },
          { label: '已结题', value: o.finishedCount || 0, color: '#1F6C9F' },
          { label: '草稿/驳回', value: o.draftCount || 0, color: '#8A8D8A' }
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

      return { user, overview, todos, notices, today, primaryCards, statusMini, roleText, isStudent, todoLink };
    }
  };

/* 通知公告：所有人可读；管理员可发布、修改、删除。 */
  Views.Notices = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">通知公告</h2>
          <p class="page-sub">科研处发布的流程通知与政策说明</p>
        </div>
        <div class="page-actions">
          <el-button v-if="isAdmin" type="primary" @click="openEdit()">发布通知</el-button>
        </div>
      </div>
      <div class="panel">
        <div v-for="n in list" :key="n.id" class="notice-item">
          <div class="notice-head">
            <strong>{{ n.title }}</strong>
            <span class="muted">{{ fmt.dateTime(n.createTime) }} · {{ n.publisher }}</span>
            <div class="grow"></div>
            <el-button v-if="isAdmin" link type="primary" size="small" @click="openEdit(n)">编辑</el-button>
            <el-button v-if="isAdmin" link type="danger" size="small" @click="remove(n)">删除</el-button>
          </div>
          <div class="notice-body">{{ n.content }}</div>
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

  /* ---------------- 个人中心 ---------------- */
/* 个人中心：左侧身份卡与项目/成果统计，右侧联系方式与改密表单。 */
  Views.Profile = {
    template: `
    <div>
      <div class="page-head">
        <div>
          <h2 class="page-title">个人中心</h2>
          <p class="page-sub">维护联系方式与登录口令。姓名、角色和所属学院由科研处统一维护。</p>
        </div>
      </div>

      <div class="profile-grid">
        <div class="stack">
          <div class="panel identity">
            <span class="avatar xl">{{ initial }}</span>
            <h3>{{ info.realName || '-' }}</h3>
            <div class="identity-role">
              <el-tag size="small" :type="info.role === 'ADMIN' ? 'danger' : (info.role === 'TEACHER' ? 'warning' : 'primary')">
                {{ fmt.roleText(info.role) }}
              </el-tag>
              <span class="muted">{{ info.deptName || '科研处' }}</span>
            </div>
            <div class="identity-rows">
              <div><span>账号</span><b>{{ info.username || '-' }}</b></div>
              <div><span>职称/身份</span><b>{{ info.title || '未填写' }}</b></div>
              <div><span>加入时间</span><b>{{ fmt.date(info.createTime) }}</b></div>
            </div>
          </div>

          <div class="stat-grid three">
            <div class="stat-card"><div class="label">主持项目</div><div class="value">{{ stats.ledCount || 0 }}</div></div>
            <div class="stat-card"><div class="label">参与项目</div><div class="value">{{ stats.joinedCount || 0 }}</div></div>
            <div class="stat-card"><div class="label">登记成果</div><div class="value">{{ stats.achievementCount || 0 }}</div></div>
          </div>
        </div>

        <div class="stack">
          <div class="panel">
            <div class="panel-head"><strong>联系方式</strong><span class="muted">用于流程通知与成果归档联系</span></div>
            <el-form :model="form" label-width="88px">
              <el-form-item label="职称/身份">
                <el-input v-model="form.title" maxlength="50" show-word-limit placeholder="如：硕士研究生" />
              </el-form-item>
              <el-form-item label="邮箱">
                <el-input v-model="form.email" maxlength="100" placeholder="name@example.com" />
              </el-form-item>
              <el-form-item label="联系电话">
                <el-input v-model="form.phone" maxlength="30" placeholder="手机或办公电话" />
              </el-form-item>
              <div class="form-actions">
                <el-button type="primary" :loading="saving" @click="save">保存修改</el-button>
                <el-button @click="load">重置</el-button>
              </div>
            </el-form>
          </div>

          <div class="panel">
            <div class="panel-head"><strong>修改密码</strong><span class="muted">修改后当前会话仍然有效</span></div>
            <el-form :model="pwd" label-width="88px">
              <el-form-item label="原密码">
                <el-input v-model="pwd.oldPassword" type="password" show-password placeholder="当前登录密码" />
              </el-form-item>
              <el-form-item label="新密码">
                <el-input v-model="pwd.newPassword" type="password" show-password placeholder="6 到 32 个字符" />
              </el-form-item>
              <el-form-item label="确认新密码">
                <el-input v-model="pwd.confirm" type="password" show-password placeholder="再次输入新密码" />
              </el-form-item>
              <div class="form-actions">
                <el-button :loading="changing" @click="changePassword">确认修改</el-button>
              </div>
            </el-form>
          </div>
        </div>
      </div>
    </div>`,
    setup() {
      const info = ref({});
      const stats = ref({});
      const form = reactive({ title: '', email: '', phone: '' });
      const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' });
      const saving = ref(false);
      const changing = ref(false);
      const initial = computed(() => (info.value.realName || info.value.username || '?').slice(0, 1));

      async function load() {
        const data = await api.get('/api/profile');
        info.value = data.user || {};
        stats.value = data;
        form.title = info.value.title || '';
        form.email = info.value.email || '';
        form.phone = info.value.phone || '';
      }

      // 保存资料：只提交职称、邮箱、电话，姓名与角色由管理员维护
      async function save() {
        saving.value = true;
        try {
          await api.put('/api/profile', { ...form });
          ElementPlus.ElMessage.success('已保存');
          await load();
          const me = await api.get('/api/auth/me');
          api.setUser(me);
        } finally {
          saving.value = false;
        }
      }

      // 改密：确认两次输入一致后提交；成功后当前会话不失效
      async function changePassword() {
        if (!pwd.oldPassword || !pwd.newPassword) {
          ElementPlus.ElMessage.warning('请填写原密码与新密码');
          return;
        }
        if (pwd.newPassword.length < 6 || pwd.newPassword.length > 32) {
          ElementPlus.ElMessage.warning('新密码长度需在 6 到 32 个字符之间');
          return;
        }
        if (pwd.newPassword !== pwd.confirm) {
          ElementPlus.ElMessage.warning('两次输入的新密码不一致');
          return;
        }
        changing.value = true;
        try {
          await api.post('/api/profile/password',
            { oldPassword: pwd.oldPassword, newPassword: pwd.newPassword });
          ElementPlus.ElMessage.success('密码已修改');
          pwd.oldPassword = '';
          pwd.newPassword = '';
          pwd.confirm = '';
        } finally {
          changing.value = false;
        }
      }

      onMounted(load);
      return { info, stats, form, pwd, saving, changing, initial, load, save, changePassword };
    }
  };
})(window);
