package com.urpms.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.urpms.auth.SessionUser;
import com.urpms.common.BizException;
import com.urpms.common.Validate;
import com.urpms.entity.Achievement;
import com.urpms.entity.Project;
import com.urpms.entity.SysUser;
import com.urpms.mapper.AchievementMapper;
import com.urpms.mapper.ProjectMapper;
import com.urpms.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 成果业务：登记、检索、与项目关联。 */
@Service
public class AchievementService {

    private final AchievementMapper achievementMapper;
    private final ProjectMapper projectMapper;
    private final SysUserMapper userMapper;
    private final ProjectService projectService;
    private final SystemService systemService;

    public AchievementService(AchievementMapper achievementMapper, ProjectMapper projectMapper,
                              SysUserMapper userMapper, ProjectService projectService,
                              SystemService systemService) {
        this.achievementMapper = achievementMapper;
        this.projectMapper = projectMapper;
        this.userMapper = userMapper;
        this.projectService = projectService;
        this.systemService = systemService;
    }

    /**
     * 成果分页：管理员看全部；其他人看「自己可见项目下的成果」并上本人登记的独立成果，
     * 再叠加名称关键字、类型与项目过滤，按发表日期倒序。
     */
    public Page<Achievement> page(Integer pageNum, Integer pageSize, String keyword, String type,
                                  Integer projectId, SessionUser user) {
        int num = pageNum == null ? 1 : Math.max(1, pageNum);
        int size = pageSize == null ? 10 : Math.min(100, Math.max(1, pageSize));

        QueryWrapper<Achievement> w = new QueryWrapper<>();
        if (!user.isAdmin()) {
            List<Integer> visible = projectService.visibleProjectIds(user);
            if (visible.isEmpty()) {
                // 没有可见项目时，至少能看到本人登记的独立成果
                w.eq("owner_id", user.getId());
            } else {
                w.and(x -> x.in("project_id", visible).or().eq("owner_id", user.getId()));
            }
        }
        if (StringUtils.hasText(keyword)) {
            w.like("name", keyword.trim());
        }
        if (StringUtils.hasText(type)) {
            w.eq("type", type);
        }
        if (projectId != null) {
            w.eq("project_id", projectId);
        }
        w.orderByDesc("publish_date").orderByDesc("id");
        Page<Achievement> page = achievementMapper.selectPage(new Page<>(num, size), w);
        enrich(page.getRecords());
        return page;
    }

    /**
     * 登记或修改成果。
     *
     * 关联项目时校验对该项目有访问权；写入前查重——挂项目的按「同项目 + 同名 + 同类型」，
     * 独立成果按登记人判重，避免不同项目的同名论文互相误拦。
     */
    public void save(Achievement a, SessionUser user) {
        String name = Validate.trimToNull(a.getName());
        String type = Validate.trimToNull(a.getType());
        if (name == null) {
            throw new BizException("成果名称不能为空");
        }
        if (type == null) {
            throw new BizException("请选择成果类型");
        }
        Validate.maxLen(name, 200, "成果名称");
        Validate.maxLen(type, 30, "成果类型");
        Validate.maxLen(a.getLevel(), 30, "成果级别");
        Validate.maxLen(a.getAuthor(), 200, "作者");
        Validate.maxLen(a.getRemark(), 500, "备注");

        if (a.getProjectId() != null) {
            Project p = projectMapper.selectById(a.getProjectId());
            if (p == null) {
                throw new BizException("关联的项目不存在");
            }
            if (!user.isAdmin() && !user.getId().equals(p.getLeaderId())) {
                throw new BizException(403, "只能为自己主持的项目登记成果");
            }
        }

        if (a.getId() == null) {
            long dup = duplicateOf(name, type, a.getProjectId(), user.getId(), null);
            if (dup > 0) {
                throw new BizException("该项目下已有同名同类型的成果，请勿重复提交");
            }
            a.setName(name);
            a.setType(type);
            a.setLevel(Validate.trimToNull(a.getLevel()));
            a.setAuthor(Validate.trimToNull(a.getAuthor()));
            a.setRemark(Validate.trimToNull(a.getRemark()));
            a.setOwnerId(user.getId());
            a.setCreateTime(LocalDateTime.now());
            achievementMapper.insert(a);
            systemService.log(user, "登记成果", "成果 #" + a.getId() + " " + name);
            return;
        }

        Achievement db = achievementMapper.selectById(a.getId());
        if (db == null) {
            throw new BizException("成果不存在");
        }
        if (!user.isAdmin() && !user.getId().equals(db.getOwnerId())) {
            throw new BizException(403, "只能修改本人登记的成果");
        }
        long dup = duplicateOf(name, type, a.getProjectId(), db.getOwnerId(), a.getId());
        if (dup > 0) {
            throw new BizException("该项目下已有同名同类型的成果，请勿重复提交");
        }
        // 只更新白名单字段，ownerId/createTime 不接受客户端值
        db.setName(name);
        db.setType(type);
        db.setLevel(Validate.trimToNull(a.getLevel()));
        db.setProjectId(a.getProjectId());
        db.setAuthor(Validate.trimToNull(a.getAuthor()));
        db.setPublishDate(a.getPublishDate());
        db.setRemark(Validate.trimToNull(a.getRemark()));
        achievementMapper.updateById(db);
        systemService.log(user, "修改成果", "成果 #" + db.getId() + " " + name);
    }

    /** 删除成果：登记人本人或管理员可操作。 */
    public void remove(Integer id, SessionUser user) {
        Achievement db = achievementMapper.selectById(id);
        if (db == null) {
            throw new BizException("成果不存在");
        }
        if (!user.isAdmin() && !user.getId().equals(db.getOwnerId())) {
            throw new BizException(403, "只能删除本人登记的成果");
        }
        achievementMapper.deleteById(id);
        systemService.log(user, "删除成果", "成果 #" + id + " " + db.getName());
    }

    /**
     * 查重范围：关联项目的成果按「项目 + 名称 + 类型」判重，不同项目各自产出同名成果属正常；
     * 未关联项目的独立成果按「登记人 + 名称 + 类型」判重。
     */
    private long duplicateOf(String name, String type, Integer projectId, Integer ownerId, Integer excludeId) {
        QueryWrapper<Achievement> w = new QueryWrapper<Achievement>()
                .eq("name", name).eq("type", type);
        if (projectId != null) {
            w.eq("project_id", projectId);
        } else {
            w.isNull("project_id").eq("owner_id", ownerId);
        }
        if (excludeId != null) {
            w.ne("id", excludeId);
        }
        return achievementMapper.selectCount(w);
    }

    private void enrich(List<Achievement> list) {
        if (list.isEmpty()) {
            return;
        }
        Set<Integer> pids = new LinkedHashSet<>();
        Set<Integer> uids = new LinkedHashSet<>();
        for (Achievement a : list) {
            if (a.getProjectId() != null) {
                pids.add(a.getProjectId());
            }
            if (a.getOwnerId() != null) {
                uids.add(a.getOwnerId());
            }
        }
        Map<Integer, String> pn = new HashMap<>();
        if (!pids.isEmpty()) {
            for (Project p : projectMapper.selectBatchIds(pids)) {
                pn.put(p.getId(), p.getName());
            }
        }
        Map<Integer, String> un = new HashMap<>();
        if (!uids.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(uids)) {
                un.put(u.getId(), u.getRealName());
            }
        }
        for (Achievement a : list) {
            a.setProjectName(a.getProjectId() == null ? "" : pn.getOrDefault(a.getProjectId(), ""));
            a.setOwnerName(a.getOwnerId() == null ? "" : un.getOrDefault(a.getOwnerId(), ""));
        }
    }
}
