package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.urpms.auth.SessionUser;
import com.urpms.common.BizException;
import com.urpms.common.PasswordUtil;
import com.urpms.common.Validate;
import com.urpms.dto.ProfileForm;
import com.urpms.entity.Project;
import com.urpms.entity.ProjectMember;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysUser;
import com.urpms.mapper.AchievementMapper;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.ProjectMemberMapper;
import com.urpms.mapper.SysDeptMapper;
import com.urpms.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 个人中心。
 * 权限边界：姓名、角色、所属学院由管理员维护（会影响审批归属与统计口径），
 * 本人只能改职称、邮箱、电话和口令。
 */
@Service
public class ProfileService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+\\-\\s]{6,30}$");

    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper memberMapper;
    private final AchievementMapper achievementMapper;
    private final SystemService systemService;

    public ProfileService(SysUserMapper userMapper, SysDeptMapper deptMapper,
                          ProjectMapper projectMapper, ProjectMemberMapper memberMapper,
                          AchievementMapper achievementMapper, SystemService systemService) {
        this.userMapper = userMapper;
        this.deptMapper = deptMapper;
        this.projectMapper = projectMapper;
        this.memberMapper = memberMapper;
        this.achievementMapper = achievementMapper;
        this.systemService = systemService;
    }

    /** 本人资料与三项统计（主持项目数、参与项目数、登记成果数），供个人中心首屏。 */
    public Map<String, Object> profile(SessionUser user) {
        SysUser db = require(user);
        db.setPassword(null);
        if (db.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(db.getDeptId());
            db.setDeptName(dept == null ? "" : dept.getName());
        }
        long led = projectMapper.selectCount(new QueryWrapper<Project>().eq("leader_id", user.getId()));
        long joined = joinedCount(user.getId());
        long achievements = achievementMapper.selectCount(
                new QueryWrapper<com.urpms.entity.Achievement>().eq("owner_id", user.getId()));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("user", db);
        m.put("ledCount", led);
        m.put("joinedCount", joined);
        m.put("achievementCount", achievements);
        return m;
    }

    /** 参与（不含本人主持）的项目数，已逻辑删除的项目不计。 */
    private long joinedCount(Integer userId) {
        List<Integer> ids = memberMapper.selectList(new QueryWrapper<ProjectMember>()
                        .eq("user_id", userId))
                .stream().map(ProjectMember::getProjectId).toList();
        if (ids.isEmpty()) {
            return 0;
        }
        return projectMapper.selectCount(new QueryWrapper<Project>()
                .in("id", ids).ne("leader_id", userId));
    }

    /** 更新本人可编辑字段（职称、邮箱、电话），校验邮箱与手机号格式；姓名、角色、学院不由本人修改。 */
    public void update(ProfileForm f, SessionUser user) {
        SysUser db = require(user);
        String title = Validate.trimToNull(f.getTitle());
        String email = Validate.trimToNull(f.getEmail());
        String phone = Validate.trimToNull(f.getPhone());
        Validate.maxLen(title, 50, "职称/身份");
        Validate.maxLen(email, 100, "邮箱");
        Validate.maxLen(phone, 30, "联系电话");
        if (email != null && !EMAIL.matcher(email).matches()) {
            throw new BizException("邮箱格式不正确");
        }
        if (phone != null && !PHONE.matcher(phone).matches()) {
            throw new BizException("联系电话只能包含数字、空格、+ 和 -，长度 6 到 30 位");
        }
        db.setTitle(title);
        db.setEmail(email);
        db.setPhone(phone);
        userMapper.updateById(db);
        systemService.log(user, "修改个人信息", "账号 " + db.getUsername());
    }

    /** 自助改密：先校验原密码，新口令限定 6..32 位，重新加盐摘要后落库。 */
    public void changePassword(String oldPassword, String newPassword, SessionUser user) {
        if (!StringUtils.hasText(oldPassword) || !StringUtils.hasText(newPassword)) {
            throw new BizException("请填写原密码与新密码");
        }
        SysUser db = require(user);
        if (!PasswordUtil.matches(oldPassword, db.getUsername(), db.getPassword())) {
            throw new BizException("原密码不正确");
        }
        if (newPassword.length() < 6 || newPassword.length() > 32) {
            throw new BizException("新密码长度需在 6 到 32 个字符之间");
        }
        if (newPassword.equals(oldPassword)) {
            throw new BizException("新密码不能与原密码相同");
        }
        db.setPassword(PasswordUtil.encode(newPassword, db.getUsername()));
        userMapper.updateById(db);
        systemService.log(user, "修改密码", "账号 " + db.getUsername());
    }

    private SysUser require(SessionUser user) {
        SysUser db = userMapper.selectById(user.getId());
        if (db == null) {
            throw new BizException("用户不存在");
        }
        return db;
    }
}
