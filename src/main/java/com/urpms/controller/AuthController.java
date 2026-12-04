package com.urpms.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.urpms.auth.SessionUser;
import com.urpms.auth.UserContext;
import com.urpms.common.BizException;
import com.urpms.common.PasswordUtil;
import com.urpms.common.Result;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysUser;
import com.urpms.mapper.SysDeptMapper;
import com.urpms.mapper.SysUserMapper;
import com.urpms.service.SystemService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录会话入口：登录、登出、当前用户、演示账号。
 *
 * 登录成功后把会话用户写入 session；后续请求由 AuthInterceptor 每请求回查数据库刷新角色。
 * 本类的登录与登出是全项目仅有的两个不走拦截器的接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SystemService systemService;

    public AuthController(SysUserMapper userMapper, SysDeptMapper deptMapper, SystemService systemService) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.systemService = systemService;
    }

    @PostMapping("/login")
/** 登录：校验账号状态与口令，成功后写入 session，返回会话用户。 */
    public Result<SessionUser> login(@RequestBody Map<String, String> body, HttpSession session,
                                     HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BizException("请输入账号与密码");
        }
        SysUser u = userMapper.selectOne(new QueryWrapper<SysUser>().eq("username", username.trim()));
        if (u == null || !PasswordUtil.matches(password, u.getUsername(), u.getPassword())) {
            throw new BizException("账号或密码错误");
        }
        if (u.getStatus() != null && u.getStatus() == 0) {
            throw new BizException("账号已停用，请联系管理员");
        }
        SessionUser su = new SessionUser();
        su.setId(u.getId());
        su.setUsername(u.getUsername());
        su.setRealName(u.getRealName());
        su.setRole(u.getRole());
        su.setDeptId(u.getDeptId());
        if (u.getDeptId() != null) {
            SysDept d = deptMapper.selectById(u.getDeptId());
            su.setDeptName(d == null ? "" : d.getName());
        }
        // 防会话固定：登录成功后废弃旧会话，换一个新的 session id
        try {
            session.invalidate();
        } catch (IllegalStateException ignored) {
            // 旧会话已失效，忽略
        }
        HttpSession newSession = request.getSession(true);
        newSession.setAttribute("user", su);
        systemService.log(su, "登录系统", "账号 " + u.getUsername(), request.getRemoteAddr());
        return Result.ok(su);
    }

    @PostMapping("/logout")
/** 登出：销毁 session；前端同时清除本地用户缓存。 */
    public Result<Void> logout(HttpSession session) {
        session.invalidate();
        return Result.ok();
    }

    @GetMapping("/me")
/** 当前登录用户。拦截器已按数据库刷新过上下文，这里直接返回。 */
    public Result<SessionUser> me() {
        return Result.ok(UserContext.get());
    }

    @GetMapping("/demo-accounts")
/** 演示账号列表，供登录页展示，不含任何口令信息。 */
    public Result<Object> demoAccounts() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("admin", "admin / 123456");
        m.put("teacher", "t001 / 123456");
        m.put("teacher2", "t002 / 123456");
        m.put("student", "s001 / 123456");
        m.put("student2", "s002 / 123456");
        return Result.ok(m);
    }
}
