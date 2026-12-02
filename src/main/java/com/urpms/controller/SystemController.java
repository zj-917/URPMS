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

@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/options")
    public Result<Map<String, Object>> options() {
        return Result.ok(systemService.options());
    }

    @GetMapping("/users")
    public Result<List<SysUser>> users(@RequestParam(required = false) String role) {
        return Result.ok(systemService.users(role, UserContext.get()));
    }

    @PostMapping("/users")
    public Result<Void> saveUser(@RequestBody SysUser u) {
        systemService.saveUser(u, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/users/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Integer id, @RequestBody(required = false) Map<String, String> body) {
        systemService.resetPassword(id, body == null ? null : body.get("password"), UserContext.get());
        return Result.ok();
    }

    @GetMapping("/notices")
    public Result<List<SysNotice>> notices() {
        return Result.ok(systemService.notices());
    }

    @PostMapping("/notices")
    public Result<Void> saveNotice(@RequestBody SysNotice n) {
        systemService.saveNotice(n, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/notices/{id}")
    public Result<Void> deleteNotice(@PathVariable Integer id) {
        systemService.removeNotice(id, UserContext.get());
        return Result.ok();
    }

    @GetMapping("/logs")
    public Result<List<SysLog>> logs(@RequestParam(required = false) Integer limit) {
        return Result.ok(systemService.logs(limit, UserContext.get()));
    }

    @GetMapping("/depts")
    public Result<List<SysDept>> depts() {
        return Result.ok(systemService.depts());
    }

    @PostMapping("/depts")
    public Result<Void> saveDept(@RequestBody SysDept dept) {
        systemService.saveDept(dept, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/depts/{id}")
    public Result<Void> deleteDept(@PathVariable Integer id) {
        systemService.removeDept(id, UserContext.get());
        return Result.ok();
    }
}
