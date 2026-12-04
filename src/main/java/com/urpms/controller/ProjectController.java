package com.urpms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.urpms.auth.SessionUser;
import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.dto.ApprovalForm;
import com.urpms.dto.ProjectForm;
import com.urpms.dto.ProjectQuery;
import com.urpms.entity.ApprovalRecord;
import com.urpms.entity.Project;
import com.urpms.entity.ProjectMember;
import com.urpms.entity.ProjectNode;
import com.urpms.enums.ProjectStatus;
import com.urpms.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目域的 HTTP 入口：查询、申报、审批、结题、终止、删除，以及里程碑与成员读取。
 *
 * 只做参数接收与用户上下文提取，规则全部在 ProjectService；权限判断也在 Service 内完成，
 * 控制器不重复校验，避免两处判断不一致。
 */
@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
/** 分页查询。scope 决定「我主持 / 我参与 / 我指导 / 待我处理」，行级权限在 Service 内生效。 */
    public Result<Page<Project>> page(@Valid ProjectQuery query) {
        return Result.ok(projectService.page(query, UserContext.get()));
    }

    @GetMapping("/meta")
/** 申报表单所需的项目类型、级别、教师与学生候选列表。 */
    public Result<Map<String, Object>> meta() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("types", projectService.projectTypes());
        m.put("levels", projectService.projectLevels());
        List<Map<String, String>> statuses = new ArrayList<>();
        for (ProjectStatus s : ProjectStatus.values()) {
            Map<String, String> one = new LinkedHashMap<>();
            one.put("value", s.name());
            one.put("label", s.getText());
            statuses.add(one);
        }
        m.put("statuses", statuses);
        return Result.ok(m);
    }

    @GetMapping("/{id}")
/** 项目详情，不可见时返回 403 而不是空对象。 */
    public Result<Project> detail(@PathVariable Integer id) {
        return Result.ok(projectService.detail(id, UserContext.get()));
    }

    @PostMapping
/** 新建申报：负责人与学院由后端按会话补齐，返回新项目主键。 */
    public Result<Integer> create(@Valid @RequestBody ProjectForm form) {
        form.setId(null);
        return Result.ok(projectService.save(form, UserContext.get()));
    }

    @PutMapping("/{id}")
/** 修改申报材料，仅草稿与已驳回可改，且必须是负责人本人。 */
    public Result<Integer> update(@PathVariable Integer id, @Valid @RequestBody ProjectForm form) {
        form.setId(id);
        return Result.ok(projectService.save(form, UserContext.get()));
    }

    @PostMapping("/{id}/submit")
/** 提交申报：草稿或已驳回 → 待指导教师审核，过期项目会被拒绝。 */
    public Result<Void> submit(@PathVariable Integer id) {
        projectService.submit(id, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/approve")
/** 审批：result 取 PASS 或 REJECT，具体环节由项目当前状态决定。 */
    public Result<Void> approve(@PathVariable Integer id, @Valid @RequestBody ApprovalForm form) {
        projectService.approve(id, form.getResult(), form.getOpinion(), UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/finish-apply")
/** 申请结题，要求里程碑全部完成且没有待审批支出。 */
    public Result<Void> finishApply(@PathVariable Integer id) {
        projectService.applyFinish(id, UserContext.get());
        return Result.ok();
    }

    /** 负责人撤回结题申请，状态回到执行中。 */
    @PostMapping("/{id}/finish-cancel")
/** 撤销结题申请：待结题 → 执行中。 */
    public Result<Void> finishCancel(@PathVariable Integer id) {
        projectService.cancelFinish(id, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/terminate")
/** 终止项目，必须填写原因；同时会驳回该项目全部待审支出。 */
    public Result<Void> terminate(@PathVariable Integer id, @Valid @RequestBody ApprovalForm form) {
        projectService.terminate(id, form.getOpinion(), UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
/** 删除草稿或已驳回项目，采用逻辑删除，审批轨迹保留。 */
    public Result<Void> delete(@PathVariable Integer id) {
        projectService.remove(id, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/{id}/approvals")
/** 审批轨迹，按时间正序。 */
    public Result<List<ApprovalRecord>> approvals(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.approvals(id));
    }

    @GetMapping("/{id}/members")
/** 参与成员列表，用于说明当前用户以什么身份参与。 */
    public Result<List<ProjectMember>> members(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.members(id));
    }

    @GetMapping("/{id}/nodes")
/** 里程碑节点列表。 */
    public Result<List<ProjectNode>> nodes(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.nodes(id));
    }

    @PostMapping("/{id}/nodes")
/** 新增或更新里程碑节点，仅执行中项目可写。 */
    public Result<Void> saveNode(@PathVariable Integer id, @RequestBody ProjectNode node) {
        node.setProjectId(id);
        projectService.saveNode(node, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}/nodes/{nodeId}")
/** 删除里程碑节点。 */
    public Result<Void> deleteNode(@PathVariable Integer id, @PathVariable Integer nodeId) {
        projectService.removeNode(nodeId, id, UserContext.get());
        return Result.ok();
    }
}
