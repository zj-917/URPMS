package com.urpms.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.urpms.common.Result;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysUser;
import com.urpms.mapper.SysDeptMapper;
import com.urpms.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

/**
 * 登录拦截器。
 * 每次请求都按 session 中的用户 id 回查数据库，确保停用账号、角色调整立即生效，
 * 避免“旧会话仍保留管理员权限”的问题。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;

    public AuthInterceptor(SysUserMapper userMapper, SysDeptMapper deptMapper) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
    }

    @Override
/** 请求进入前：取会话用户 → 回查数据库 → 已停用则注销 → 刷新角色并写入上下文。 */
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        HttpSession session = request.getSession(false);
        SessionUser sessionUser = session == null ? null : (SessionUser) session.getAttribute("user");
        if (sessionUser == null) {
            writeUnauthorized(response);
            return false;
        }

        SysUser db = userMapper.selectById(sessionUser.getId());
        if (db == null || db.getStatus() == null || db.getStatus() == 0) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // session 已失效，无需处理
            }
            writeUnauthorized(response);
            return false;
        }

        SessionUser fresh = new SessionUser();
        fresh.setId(db.getId());
        fresh.setUsername(db.getUsername());
        fresh.setRealName(db.getRealName());
        fresh.setRole(db.getRole());
        fresh.setDeptId(db.getDeptId());
        if (db.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(db.getDeptId());
            fresh.setDeptName(dept == null ? "" : dept.getName());
        }
        // 用最新用户信息覆盖会话快照，保证 /api/auth/me 与后续鉴权使用最新角色
        session.setAttribute("user", fresh);
        UserContext.set(fresh);
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(200);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(MAPPER.writeValueAsString(Result.fail(401, "未登录或登录已过期")));
    }

    @Override
/** 请求结束后清理上下文，避免线程复用把上一个请求的用户带给下一个。 */
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
                                Exception ex) {
        UserContext.clear();
    }
}
