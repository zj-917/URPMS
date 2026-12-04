package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.entity.SysDept;
import com.urpms.entity.SysLog;
import com.urpms.entity.SysNotice;
import com.urpms.entity.SysUser;
import com.urpms.service.SystemService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 系统管理入口，除 /options 外均为管理员操作：用户、学院、通知、操作日志。
 *
 * 控制器只负责转发，权限校验统一在 SystemService.requireAdmin 内完成。
 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/options")
/** 表单下拉数据：教师、学生、学院。普通用户也可访问，用于填报表单。 */
    public Result<Map<String, Object>> options() {
        return Result.ok(systemService.options());
    }

    @GetMapping("/users")
/** 用户列表，可按角色过滤，管理员专用。 */
    public Result<List<SysUser>> users(@RequestParam(required = false) String role) {
        return Result.ok(systemService.users(role, UserContext.get()));
    }

    @PostMapping("/users")
/** 新增或修改用户，管理员专用；口令留空则不改动原值。 */
    public Result<Void> saveUser(@RequestBody SysUser u) {
        systemService.saveUser(u, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/users/{id}/reset-password")
/** 重置口令，未指定新口令时回到默认值 123456。 */
    public Result<Void> resetPassword(@PathVariable Integer id, @RequestBody(required = false) Map<String, String> body) {
        systemService.resetPassword(id, body == null ? null : body.get("password"), UserContext.get());
        return Result.ok();
    }

    @GetMapping("/notices")
/** 通知列表，按发布时间倒序。 */
    public Result<List<SysNotice>> notices() {
        return Result.ok(systemService.notices());
    }

    @PostMapping("/notices")
/** 发布或修改通知。 */
    public Result<Void> saveNotice(@RequestBody SysNotice n) {
        systemService.saveNotice(n, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/notices/{id}")
/** 删除通知。 */
    public Result<Void> deleteNotice(@PathVariable Integer id) {
        systemService.removeNotice(id, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/logs")
/** 最近操作日志，默认 50 条，上限 500。 */
    public Result<List<SysLog>> logs(@RequestParam(required = false) Integer limit) {
        return Result.ok(systemService.logs(limit, UserContext.get()));
    }

    @GetMapping("/depts")
/** 学院列表。 */
    public Result<List<SysDept>> depts() {
        return Result.ok(systemService.depts());
    }

    @PostMapping("/depts")
/** 新增或修改学院。 */
    public Result<Void> saveDept(@RequestBody SysDept dept) {
        systemService.saveDept(dept, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/depts/{id}")
/** 删除学院，仍被用户或项目引用时拒绝。 */
    public Result<Void> deleteDept(@PathVariable Integer id) {
        systemService.removeDept(id, UserContext.get());
        return Result.ok();
    }
}
