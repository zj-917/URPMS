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

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public Result<Page<Project>> page(@Valid ProjectQuery query) {
        return Result.ok(projectService.page(query, UserContext.get()));
    }

    @GetMapping("/meta")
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
    public Result<Project> detail(@PathVariable Integer id) {
        return Result.ok(projectService.detail(id, UserContext.get()));
    }

    @PostMapping
    public Result<Integer> create(@Valid @RequestBody ProjectForm form) {
        form.setId(null);
        return Result.ok(projectService.save(form, UserContext.get()));
    }

    @PutMapping("/{id}")
    public Result<Integer> update(@PathVariable Integer id, @Valid @RequestBody ProjectForm form) {
        form.setId(id);
        return Result.ok(projectService.save(form, UserContext.get()));
    }

    @PostMapping("/{id}/submit")
    public Result<Void> submit(@PathVariable Integer id) {
        projectService.submit(id, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Integer id, @Valid @RequestBody ApprovalForm form) {
        projectService.approve(id, form.getResult(), form.getOpinion(), UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/finish-apply")
    public Result<Void> finishApply(@PathVariable Integer id) {
        projectService.applyFinish(id, UserContext.get());
        return Result.ok();
    }

    /** 负责人撤回结题申请，状态回到执行中。 */
    @PostMapping("/{id}/finish-cancel")
    public Result<Void> finishCancel(@PathVariable Integer id) {
        projectService.cancelFinish(id, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/{id}/terminate")
    public Result<Void> terminate(@PathVariable Integer id, @Valid @RequestBody ApprovalForm form) {
        projectService.terminate(id, form.getOpinion(), UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        projectService.remove(id, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/{id}/approvals")
    public Result<List<ApprovalRecord>> approvals(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.approvals(id));
    }

    @GetMapping("/{id}/members")
    public Result<List<ProjectMember>> members(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.members(id));
    }

    @GetMapping("/{id}/nodes")
    public Result<List<ProjectNode>> nodes(@PathVariable Integer id) {
        projectService.detail(id, UserContext.get());
        return Result.ok(projectService.nodes(id));
    }

    @PostMapping("/{id}/nodes")
    public Result<Void> saveNode(@PathVariable Integer id, @RequestBody ProjectNode node) {
        node.setProjectId(id);
        projectService.saveNode(node, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}/nodes/{nodeId}")
    public Result<Void> deleteNode(@PathVariable Integer id, @PathVariable Integer nodeId) {
        projectService.removeNode(nodeId, id, UserContext.get());
        return Result.ok();
    }
}
