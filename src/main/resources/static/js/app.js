/*
 * 应用入口：路由表、登录守卫、壳层布局与全局状态。
 *
 * 路由 meta.roles 控制页面级准入，beforeEach 在进入前拦截未登录与越权访问；
 * 壳层负责侧栏导航、面包屑、待办角标与折叠状态（折叠记忆存在 localStorage）。
 * 待办角标由各页面派发 urpms:refresh-todo 事件主动刷新，不做轮询。
 */
(function () {
  const { createApp, ref, computed, onMounted, onBeforeUnmount, watch } = Vue;
  const { createRouter, createWebHashHistory } = VueRouter;

  /* 路由表：meta.public 免登录，meta.roles 限定角色；未命中路由一律回首页。 */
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
    { path: '/profile', component: Views.Profile },
    { path: '/admin', component: Views.Users, meta: { roles: ['ADMIN'] } },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ];

  const router = createRouter({ history: createWebHashHistory(), routes });

  /* 前置守卫：先判登录态再判角色；已登录访问登录页时直接送回首页。 */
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

  const ICONS = {
    dashboard: 'M4 4h6.5v6.5H4zM13.5 4H20v6.5h-6.5zM4 13.5h6.5V20H4zM13.5 13.5H20V20h-6.5z',
    project: 'M3 7.5A1.5 1.5 0 0 1 4.5 6H9l2 2h8.5A1.5 1.5 0 0 1 21 9.5v8A1.5 1.5 0 0 1 19.5 19h-15A1.5 1.5 0 0 1 3 17.5z',
    approval: 'M4 5.5h16v13H4zM8.5 12l2.2 2.2L15.5 9.5',
    award: 'M12 3.5l2.5 5.1 5.6.8-4.1 4 1 5.6L12 16.4 7 19l1-5.6-4.1-4 5.6-.8z',
    chart: 'M4 20V10M10 20V4M16 20v-6.5M21 20H3',
    notice: 'M18 10a6 6 0 1 0-12 0c0 4.8-2 6-2 6h16s-2-1.2-2-6M10.4 20a1.8 1.8 0 0 0 3.2 0',
    admin: 'M4 7h9M17 7h3M4 17h3M11 17h9M15.5 4.8v4.4M8.5 14.8v4.4',
    user: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zM4.5 20.5a7.5 7.5 0 0 1 15 0'
  };

  /* 壳层组件：登录页只渲染 router-view，其余页面套上侧栏与顶栏。 */
  const Shell = {
    template: `
    <router-view v-if="isPlain" />
    <div v-else class="app-shell" :class="{ collapsed }">
      <aside class="side">
        <div class="brand">
          <span class="brand-mark">U</span>
          <span class="brand-text"><b>科研项目管理</b><small>URPMS</small></span>
        </div>

        <nav class="nav">
          <div class="nav-group">工作区</div>
          <a v-for="m in mainNav" :key="m.path" class="nav-item"
             :class="{ active: active === m.path }" :title="collapsed ? m.label : null" @click="go(m.path)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="m.icon" /></svg>
            <span>{{ m.label }}</span>
            <em v-if="m.path === '/approvals' && todoCount > 0" class="nav-badge">{{ todoCount }}</em>
          </a>

          <template v-if="isAdmin">
            <div class="nav-group">系统</div>
            <a class="nav-item" :class="{ active: active === '/admin' }"
               :title="collapsed ? '系统管理' : null" @click="go('/admin')">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="icons.admin" /></svg>
              <span>系统管理</span>
            </a>
          </template>
        </nav>

        <div class="side-foot">
          <div class="side-user" @click="go('/profile')">
            <span class="avatar">{{ initial }}</span>
            <span class="who"><b>{{ user.realName }}</b><small>{{ roleText }}</small></span>
          </div>
        </div>
      </aside>

      <div class="main">
        <header class="topbar">
          <button class="collapse-btn" @click="toggleCollapse"
                  :title="collapsed ? '展开菜单' : '收起菜单'"
                  :aria-label="collapsed ? '展开菜单' : '收起菜单'">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M4 5v14" />
              <path :d="collapsed ? 'M12 8l4 4-4 4' : 'M16 8l-4 4 4 4'" />
            </svg>
          </button>
          <div class="crumb"><span>URPMS</span><i>/</i><b>{{ title }}</b></div>
          <div class="top-actions">
            <span v-if="todoCount > 0" class="todo-pill" @click="go(todoLink)">{{ todoCount }} 项待办</span>
            <el-dropdown @command="onCommand" trigger="click">
              <span class="user-chip">
                <span class="avatar">{{ initial }}</span>
                <span class="meta"><b>{{ user.realName }}</b><small>{{ roleText }}</small></span>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </header>

        <main class="content">
          <router-view v-slot="{ Component }">
            <component :is="Component" :key="$route.fullPath" />
          </router-view>
        </main>
      </div>
    </div>`,
    setup() {
      const route = VueRouter.useRoute();
      const router = VueRouter.useRouter();
      const user = ref(api.getUser() || {});
      const todoCount = ref(0);
      // 侧栏折叠状态：本地记忆，刷新与重新登录后保持
      const collapsed = ref(localStorage.getItem('urpms:side-collapsed') === '1');
      function toggleCollapse() {
        collapsed.value = !collapsed.value;
        localStorage.setItem('urpms:side-collapsed', collapsed.value ? '1' : '0');
        // 内容区宽度变化后让图表重算画布
        setTimeout(() => window.dispatchEvent(new Event('resize')), 200);
      }
      const isAdmin = computed(() => user.value.role === 'ADMIN');
      const isTeacherOrAdmin = computed(() => user.value.role === 'TEACHER' || user.value.role === 'ADMIN');
      const isPlain = computed(() => route.path === '/login');
      const roleText = computed(() => fmt.roleText(user.value.role));
      const initial = computed(() => (user.value.realName || user.value.username || '?').slice(0, 1));
      const todoLink = computed(() => (user.value.role === 'STUDENT' ? '/projects' : '/approvals'));

      const mainNav = computed(() => {
        const items = [
          { path: '/', label: '工作台', icon: ICONS.dashboard },
          { path: '/projects', label: '项目管理', icon: ICONS.project }
        ];
        if (isTeacherOrAdmin.value) {
          items.push({ path: '/approvals', label: '待办审批', icon: ICONS.approval });
        }
        items.push(
          { path: '/achievements', label: '成果归档', icon: ICONS.award },
          { path: '/reports', label: '统计报表', icon: ICONS.chart },
          { path: '/notices', label: '通知公告', icon: ICONS.notice }
        );
        return items;
      });

      const active = computed(() => {
        const p = route.path;
        if (p === '/profile') return '/profile';
        if (p.startsWith('/projects')) return '/projects';
        return p;
      });

      const titleMap = {
        '/': '工作台', '/projects': '项目管理', '/approvals': '待办审批',
        '/achievements': '成果归档', '/reports': '统计报表', '/notices': '通知公告',
        '/profile': '个人中心', '/admin': '系统管理'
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

      function go(path) {
        if (route.path !== path) router.push(path);
      }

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
        if (cmd === 'profile') {
          router.push('/profile');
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

      /* 同步用户：先用本地缓存保证首屏不闪，再用 /auth/me 覆盖成数据库最新状态。 */
      async function syncUser() {
        user.value = api.getUser() || {};
        try {
          const me = await api.get('/api/auth/me');
          user.value = me;
          api.setUser(me);
        } catch (e) { /* 未登录由守卫处理 */ }
        refreshTodo();
      }

      return {
        user, isAdmin, isTeacherOrAdmin, isPlain, roleText, initial,
        active, title, todoCount, todoLink, mainNav, icons: ICONS, go, onCommand,
        collapsed, toggleCollapse
      };
    }
  };

  const app = createApp(Shell);
  app.use(router);
  app.use(ElementPlus, { locale: window.ElementPlusLocaleZhCn || undefined });
  app.config.globalProperties.fmt = window.fmt;
  app.mount('#app');
})();
