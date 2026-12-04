/*
 * 统一请求封装：同源 Cookie 会话 + 统一错误提示 + 常用格式化。
 *
 * 所有请求最终走 request()：自动序列化 JSON、GET 加时间戳绕过缓存、
 * 401 清除登录态并跳登录页、非 0 业务码弹出 msg。
 * 调用方拿到的是 data 本身，不需要再判断 code。
 */
(function (global) {
  const TOKEN_KEY = 'urpms_user';

  async function request(url, options) {
    const opts = Object.assign({ method: 'GET', headers: {} }, options || {});
    if (opts.body && typeof opts.body !== 'string') {
      opts.headers['Content-Type'] = 'application/json';
      opts.body = JSON.stringify(opts.body);
    }
    if (!opts.method || opts.method === 'GET') {
      const sep = url.indexOf('?') >= 0 ? '&' : '?';
      url = url + sep + '_t=' + Date.now();
    }
    let resp;
    try {
      resp = await fetch(url, Object.assign({ credentials: 'same-origin' }, opts));
    } catch (e) {
      ElementPlus.ElMessage.error('网络请求失败，请确认服务已启动');
      throw e;
    }
    let json;
    try {
      json = await resp.json();
    } catch (e) {
      ElementPlus.ElMessage.error('响应解析失败');
      throw e;
    }
    if (json.code === 401) {
      localStorage.removeItem(TOKEN_KEY);
      if (location.hash.indexOf('/login') < 0) {
        location.hash = '#/login';
      }
      throw new Error('未登录');
    }
    if (json.code !== 0) {
      ElementPlus.ElMessage.warning(json.msg || '操作失败');
      const err = new Error(json.msg || '操作失败');
      err.biz = true;
      throw err;
    }
    return json.data;
  }

  const api = {
    get: (u) => request(u),
    post: (u, b) => request(u, { method: 'POST', body: b }),
    put: (u, b) => request(u, { method: 'PUT', body: b }),
    del: (u) => request(u, { method: 'DELETE' }),
    confirm: async (message, title, options) => {
      try {
        await ElementPlus.ElMessageBox.confirm(message, title || '提示',
          Object.assign({ type: 'warning' }, options || {}));
        return true;
      } catch (e) {
        return false;
      }
    },
    setUser: (u) => localStorage.setItem(TOKEN_KEY, JSON.stringify(u)),
    getUser: () => {
      try {
        return JSON.parse(localStorage.getItem(TOKEN_KEY) || 'null');
      } catch (e) {
        return null;
      }
    },
    clearUser: () => localStorage.removeItem(TOKEN_KEY)
  };

  /* 通用格式化 */
  const fmt = {
    money(v) {
      if (v === null || v === undefined || v === '') return '-';
      const n = Number(v);
      if (isNaN(n)) return v;
      return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    },
    date(v) {
      if (!v) return '-';
      return String(v).substring(0, 10);
    },
    dateTime(v) {
      if (!v) return '-';
      return String(v).replace('T', ' ').substring(0, 16);
    },
    today() {
      const d = new Date();
      const p = (n) => String(n).padStart(2, '0');
      return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate());
    },
    statusType(status) {
      const map = {
        DRAFT: 'info', PENDING_TEACHER: 'warning', PENDING_ADMIN: 'warning',
        RUNNING: 'primary', PENDING_FINISH: 'warning', FINISHED: 'success',
        REJECTED: 'danger', TERMINATED: 'info'
      };
      return map[status] || 'info';
    },
    roleText(role) {
      return { ADMIN: '科研处管理员', TEACHER: '教师', STUDENT: '学生' }[role] || role;
    }
  };

  global.api = api;
  global.fmt = fmt;
})(window);
