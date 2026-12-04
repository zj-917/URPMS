package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.urpms.auth.SessionUser;
import com.urpms.common.BizException;
import com.urpms.common.PasswordUtil;
import com.urpms.common.Validate;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysLog;
import com.urpms.entity.SysNotice;
import com.urpms.entity.SysUser;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.SysDeptMapper;
import com.urpms.mapper.SysLogMapper;
import com.urpms.mapper.SysNoticeMapper;
import com.urpms.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 系统管理：用户、学院、通知、操作日志。 */
@Service
public class SystemService {

    private static final Set<String> ROLES = Set.of("STUDENT", "TEACHER", "ADMIN");

    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysNoticeMapper noticeMapper;
    private final SysLogMapper logMapper;
    private final ProjectMapper projectMapper;

    public SystemService(SysUserMapper userMapper, SysDeptMapper deptMapper,
                         SysNoticeMapper noticeMapper, SysLogMapper logMapper,
                         ProjectMapper projectMapper) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.noticeMapper = noticeMapper;
        this.logMapper = logMapper;
        this.projectMapper = projectMapper;
    }

    /** 全部学院，按主键升序。下拉选项与学院维护列表都用它。 */
    public List<SysDept> depts() {
        return deptMapper.selectList(new QueryWrapper<SysDept>().orderByAsc("id"));
    }

    /** 学院 ID（字符串）到名称的映射，供列表批量拼展示字段，避免逐行查库。 */
    public Map<String, String> deptMap() {
        Map<String, String> m = new HashMap<>();
        for (SysDept d : depts()) {
            m.put(String.valueOf(d.getId()), d.getName());
        }
        return m;
    }

    /** 管理员用户列表：含停用账号。 */
    public List<SysUser> users(String role, SessionUser operator) {
        requireAdmin(operator);
        return queryUsers(role, false);
    }

    /** 下拉候选：只返回正常状态用户。 */
    private List<SysUser> activeUsers(String role) {
        return queryUsers(role, true);
    }

    private List<SysUser> queryUsers(String role, boolean activeOnly) {
        QueryWrapper<SysUser> w = new QueryWrapper<>();
        if (StringUtils.hasText(role)) {
            w.eq("role", role);
        }
        if (activeOnly) {
            w.eq("status", 1);
        }
        w.orderByAsc("role").orderByAsc("id");
        List<SysUser> list = userMapper.selectList(w);
        Map<Integer, String> depts = new HashMap<>();
        for (SysDept d : depts()) {
            depts.put(d.getId(), d.getName());
        }
        for (SysUser u : list) {
            u.setPassword(null);
            u.setDeptName(u.getDeptId() == null ? "" : depts.getOrDefault(u.getDeptId(), ""));
        }
        return list;
    }

    /**
     * 新增或修改用户，仅管理员可调用。
     *
     * 新增：账号唯一，未填口令时默认 123456，状态直接置为正常。
     * 修改：不能停用当前登录账号、不能改自己的角色；status 未传则保持原值，
     * 避免"编辑资料"把停用账号意外恢复；口令留空则不改动原摘要。
     * 口令长度统一限定 6..32 位。
     */
    public void saveUser(SysUser u, SessionUser operator) {
        requireAdmin(operator);
        String username = Validate.trimToNull(u.getUsername());
        String realName = Validate.trimToNull(u.getRealName());
        if (username == null || realName == null) {
            throw new BizException("账号与姓名不能为空");
        }
        Validate.maxLen(username, 50, "账号");
        Validate.maxLen(realName, 50, "姓名");
        Validate.maxLen(u.getTitle(), 50, "职称/身份");
        Validate.maxLen(u.getEmail(), 100, "邮箱");
        Validate.maxLen(u.getPhone(), 30, "联系电话");
        String role = Validate.trimToNull(u.getRole());
        if (role == null || !ROLES.contains(role)) {
            throw new BizException("角色不合法");
        }
        if (u.getStatus() != null && u.getStatus() != 0 && u.getStatus() != 1) {
            throw new BizException("用户状态不合法");
        }
        if (u.getDeptId() != null && deptMapper.selectById(u.getDeptId()) == null) {
            throw new BizException("所属学院不存在");
        }

        if (u.getId() == null) {
            long exists = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", username));
            if (exists > 0) {
                throw new BizException("账号已存在");
            }
            String raw = StringUtils.hasText(u.getPassword()) ? u.getPassword() : "123456";
            checkPassword(raw);
            u.setUsername(username);
            u.setRealName(realName);
            u.setRole(role);
            u.setTitle(Validate.trimToNull(u.getTitle()));
            u.setEmail(Validate.trimToNull(u.getEmail()));
            u.setPhone(Validate.trimToNull(u.getPhone()));
            u.setPassword(PasswordUtil.encode(raw, username));
            u.setStatus(1);
            u.setCreateTime(LocalDateTime.now());
            userMapper.insert(u);
            log(operator, "新增用户", "账号 " + username, null);
            return;
        }

        SysUser db = userMapper.selectById(u.getId());
        if (db == null) {
            throw new BizException("用户不存在");
        }
        boolean self = db.getId().equals(operator.getId());
        if (self && u.getStatus() != null && u.getStatus() == 0) {
            throw new BizException("不能停用当前登录账号");
        }
        if (self && !db.getRole().equals(role)) {
            throw new BizException("不能修改当前登录账号的角色");
        }
        db.setRealName(realName);
        db.setRole(role);
        db.setDeptId(u.getDeptId());
        db.setTitle(Validate.trimToNull(u.getTitle()));
        db.setEmail(Validate.trimToNull(u.getEmail()));
        db.setPhone(Validate.trimToNull(u.getPhone()));
        // 前端未传 status 时保持原值，避免“编辑资料把停用账号自动恢复”
        if (u.getStatus() != null) {
            db.setStatus(u.getStatus());
        }
        if (StringUtils.hasText(u.getPassword())) {
            checkPassword(u.getPassword());
            db.setPassword(PasswordUtil.encode(u.getPassword(), db.getUsername()));
        }
        userMapper.updateById(db);
        log(operator, "修改用户", "账号 " + db.getUsername(), null);
    }

    private void checkPassword(String raw) {
        if (raw == null || raw.length() < 6 || raw.length() > 32) {
            throw new BizException("口令长度需在 6 到 32 个字符之间");
        }
    }

    /** 管理员重置口令：未指定新口令时回到默认值 123456，并写一条审计日志。 */
    public void resetPassword(Integer id, String rawPassword, SessionUser operator) {
        requireAdmin(operator);
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException("用户不存在");
        }
        String raw = StringUtils.hasText(rawPassword) ? rawPassword : "123456";
        checkPassword(raw);
        u.setPassword(PasswordUtil.encode(raw, u.getUsername()));
        userMapper.updateById(u);
        log(operator, "重置口令", "账号 " + u.getUsername(), null);
    }

    /** 通知公告，按发布时间倒序。数量少，未做分页。 */
    public List<SysNotice> notices() {
        return noticeMapper.selectList(new QueryWrapper<SysNotice>().orderByDesc("create_time"));
    }

    /** 发布或修改通知，仅管理员；标题与内容非空，内容有长度上限。 */
    public void saveNotice(SysNotice n, SessionUser user) {
        requireAdmin(user);
        String title = Validate.trimToNull(n.getTitle());
        if (title == null) {
            throw new BizException("通知标题不能为空");
        }
        Validate.maxLen(title, 200, "通知标题");
        Validate.maxLen(n.getContent(), 2000, "通知内容");
        if (n.getId() == null) {
            n.setTitle(title);
            n.setContent(Validate.trimToNull(n.getContent()));
            n.setPublisher(user.getRealName());
            n.setCreateTime(LocalDateTime.now());
            noticeMapper.insert(n);
            log(user, "发布通知", n.getTitle(), null);
        } else {
            SysNotice db = noticeMapper.selectById(n.getId());
            if (db == null) {
                throw new BizException("通知不存在");
            }
            db.setTitle(title);
            db.setContent(Validate.trimToNull(n.getContent()));
            noticeMapper.updateById(db);
            log(user, "修改通知", title, null);
        }
    }

    /** 删除通知，仅管理员。 */
    public void removeNotice(Integer id, SessionUser user) {
        requireAdmin(user);
        SysNotice db = noticeMapper.selectById(id);
        if (db == null) {
            throw new BizException("通知不存在");
        }
        noticeMapper.deleteById(id);
        log(user, "删除通知", db.getTitle(), null);
    }

    /** 最近操作日志，按主键倒序；limit 默认 50，上限 500。 */
    public List<SysLog> logs(Integer limit, SessionUser user) {
        requireAdmin(user);
        int size = limit == null ? 50 : Math.min(500, Math.max(1, limit));
        return logMapper.selectList(new QueryWrapper<SysLog>()
                .orderByDesc("id").last("limit " + size));
    }

    /** 学院维护：新增/修改。 */
    public void saveDept(SysDept d, SessionUser operator) {
        requireAdmin(operator);
        String name = Validate.trimToNull(d.getName());
        String code = Validate.trimToNull(d.getCode());
        if (name == null || code == null) {
            throw new BizException("学院名称与学院代码不能为空");
        }
        Validate.maxLen(name, 64, "学院名称");
        Validate.maxLen(code, 16, "学院代码");
        QueryWrapper<SysDept> dupName = new QueryWrapper<SysDept>().eq("name", name);
        QueryWrapper<SysDept> dupCode = new QueryWrapper<SysDept>().eq("code", code);
        if (d.getId() != null) {
            dupName.ne("id", d.getId());
            dupCode.ne("id", d.getId());
        }
        if (deptMapper.selectCount(dupName) > 0) {
            throw new BizException("学院名称已存在");
        }
        if (deptMapper.selectCount(dupCode) > 0) {
            throw new BizException("学院代码已存在");
        }
        if (d.getId() == null) {
            d.setName(name);
            d.setCode(code);
            deptMapper.insert(d);
            log(operator, "新增学院", name + "（" + code + "）", null);
        } else {
            SysDept db = deptMapper.selectById(d.getId());
            if (db == null) {
                throw new BizException("学院不存在");
            }
            db.setName(name);
            db.setCode(code);
            deptMapper.updateById(db);
            log(operator, "修改学院", name + "（" + code + "）", null);
        }
    }

    /** 删除学院：仍被用户或项目引用时拒绝，避免留下悬空引用。 */
    public void removeDept(Integer id, SessionUser operator) {
        requireAdmin(operator);
        SysDept db = deptMapper.selectById(id);
        if (db == null) {
            throw new BizException("学院不存在");
        }
        if (userMapper.selectCount(new QueryWrapper<SysUser>().eq("dept_id", id)) > 0) {
            throw new BizException("该学院下仍有用户，不能删除");
        }
        if (projectMapper.selectCount(new QueryWrapper<com.urpms.entity.Project>().eq("dept_id", id)) > 0) {
            throw new BizException("该学院下仍有项目，不能删除");
        }
        deptMapper.deleteById(id);
        log(operator, "删除学院", db.getName(), null);
    }

    /** 写操作日志：动作与对象截断到 100 字符，ip 为空时取当前请求来源。 */
    public void log(SessionUser user, String action, String target, String ip) {
        SysLog l = new SysLog();
        l.setUserId(user == null ? null : user.getId());
        l.setUsername(user == null ? "-" : user.getRealName());
        l.setAction(truncate(action, 100));
        l.setTarget(truncate(target, 100));
        l.setIp(StringUtils.hasText(ip) ? ip : currentIp());
        l.setCreateTime(LocalDateTime.now());
        logMapper.insert(l);
    }

    /** 日志重载：不显式传 ip，内部自动取当前请求来源。 */
    public void log(SessionUser user, String action, String target) {
        log(user, action, target, null);
    }

    private String currentIp() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes) {
            HttpServletRequest request = ((ServletRequestAttributes) attrs).getRequest();
            return request.getRemoteAddr();
        }
        return null;
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    /** 供前端下拉：指导教师、学生候选、学院。 */
    public Map<String, Object> options() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("depts", depts());
        m.put("teachers", activeUsers("TEACHER"));
        m.put("students", activeUsers("STUDENT"));
        return m;
    }

    private void requireAdmin(SessionUser operator) {
        if (operator == null || !operator.isAdmin()) {
            throw new BizException(403, "只有管理员可以执行该操作");
        }
    }
}
