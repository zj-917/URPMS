/* 应用入口：路由、布局、登录态守卫 */
(function () {
  const { createApp, ref, computed, onMounted, onBeforeUnmount, watch } = Vue;
  const { createRouter, createWebHashHistory } = VueRouter;

  const routes = [
    { path: '/login', component: Views.Login, meta: { public: true } },
    { path: '/', component: Views.Dashboard },
    { path: '/projects', component: Views.ProjectList },
    { path: '/projects/new', component: Views.ProjectForm },
    { path: '/projects/:id', component: Views.ProjectDetail },
    { path: '/projects/:id/edit', component: Views.ProjectForm },
    { path: '/approvals', component: Views.Approvals, meta: { roles: ['TEACHER', 'ADMIN'] } },
    { path: '/achievements', component: Views.Achievements },
    { path: '/reports', component: Views.Reports },
    { path: '/notices', component: Views.Notices },
    { path: '/admin', component: Views.Users, meta: { roles: ['ADMIN'] } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ];

  const router = createRouter({ history: createWebHashHistory(), routes });

  router.beforeEach((to, from, next) => {
    const user = api.getUser();
    if (!to.meta.public && !user) {
      next('/login');
      return;
    }
    if (to.path === '/login' && user) {
      next('/');
      return;
    }
    if (to.meta && to.meta.roles && user && !to.meta.roles.includes(user.role)) {
      next('/');
      return;
    }
    next();
  });

  const Shell = {
    template: `
    <router-view v-if="isPlain" />
    <el-container v-else style="height:100vh">
      <el-aside width="216px" style="background:#fff;box-shadow:1px 0 4px rgba(20,40,80,.06)">
        <div class="side-brand">科研项目管理平台</div>
        <el-menu :default-active="active" router style="padding-top:8px">
          <el-menu-item index="/">工作台</el-menu-item>
          <el-menu-item index="/projects">项目管理</el-menu-item>
          <el-menu-item v-if="isTeacherOrAdmin" index="/approvals">
            <span>待办审批</span>
            <el-tag v-if="todoCount > 0" type="danger" size="small" style="margin-left:8px">{{ todoCount }}</el-tag>
          </el-menu-item>
          <el-menu-item index="/achievements">成果归档</el-menu-item>
          <el-menu-item index="/reports">统计报表</el-menu-item>
          <el-menu-item index="/notices">通知公告</el-menu-item>
          <el-menu-item v-if="isAdmin" index="/admin">系统管理</el-menu-item>
        </el-menu>
      </el-aside>

      <el-container>
        <el-header height="58px" style="background:#fff;border-bottom:1px solid #e8edf5;display:flex;align-items:center;padding:0 22px">
          <span style="font-size:15px;font-weight:600;color:#1f2f4a">{{ title }}</span>
          <div style="flex:1"></div>
          <el-dropdown @command="onCommand">
            <span style="cursor:pointer;color:#33445e;font-size:14px">
              {{ user.realName }}（{{ roleText }}）
              <span style="color:#9aa5b5">▾</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile" disabled>{{ user.username }} · {{ user.deptName || '科研处' }}</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </el-header>

        <el-main style="padding:18px 22px">
          <router-view v-slot="{ Component }">
            <component :is="Component" :key="$route.fullPath" />
          </router-view>
        </el-main>
      </el-container>
    </el-container>`,
    setup() {
      const route = VueRouter.useRoute();
      const router = VueRouter.useRouter();
      const user = ref(api.getUser() || {});
      const todoCount = ref(0);
      const isAdmin = computed(() => user.value.role === 'ADMIN');
      const isTeacherOrAdmin = computed(() => user.value.role === 'TEACHER' || user.value.role === 'ADMIN');
      const isPlain = computed(() => route.path === '/login');
      const roleText = computed(() => fmt.roleText(user.value.role));
      const active = computed(() => {
        const p = route.path;
        if (p.startsWith('/projects')) return '/projects';
        return p;
      });
      const titleMap = {
        '/': '工作台', '/projects': '项目管理', '/approvals': '待办审批',
        '/achievements': '成果归档', '/reports': '统计报表', '/notices': '通知公告', '/admin': '系统管理'
      };
      const title = computed(() => {
        if (route.path.startsWith('/projects')) {
          if (route.path.endsWith('/new')) return '项目申报';
          if (route.path.endsWith('/edit')) return '编辑申报材料';
          if (route.path === '/projects') return '项目管理';
          return '项目详情';
        }
        return titleMap[route.path] || '高校科研项目管理信息系统';
      });

      async function refreshTodo() {
        try {
          const o = await api.get('/api/reports/overview');
          // 待办角标 = 待处理项目 + 待审批支出（教师/管理员），学生无后者
          todoCount.value = (o.todoCount || 0) + (o.pendingExpenseCount || 0);
        } catch (e) { /* ignore */ }
      }
      async function onCommand(cmd) {
        if (cmd === 'logout') {
          try { await api.post('/api/auth/logout'); } catch (e) { /* ignore */ }
          api.clearUser();
          ElementPlus.ElMessage.success('已退出登录');
          router.replace('/login');
        }
      }

      onMounted(async () => {
        window.addEventListener('urpms:refresh-todo', refreshTodo);
        if (isPlain.value) {
          return;
        }
        await syncUser();
      });

      onBeforeUnmount(() => {
        window.removeEventListener('urpms:refresh-todo', refreshTodo);
      });

      // 登录成功后布局组件已存在，需监听路由变化重新同步登录用户
      watch(isPlain, async (plain) => {
        if (!plain) {
          await syncUser();
        }
      });

      async function syncUser() {
        user.value = api.getUser() || {};
        try {
          const me = await api.get('/api/auth/me');
          user.value = me;
          api.setUser(me);
        } catch (e) { /* 未登录由守卫处理 */ }
        refreshTodo();
      }

      return { user, isAdmin, isTeacherOrAdmin, isPlain, roleText, active, title, todoCount, onCommand };
    }
  };

  const app = createApp(Shell);
  app.use(router);
  app.use(ElementPlus, { locale: window.ElementPlusLocaleZhCn || undefined });
  app.config.globalProperties.fmt = window.fmt;
  app.mount('#app');
})();
