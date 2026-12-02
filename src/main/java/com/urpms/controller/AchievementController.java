package com.urpms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.entity.Achievement;
import com.urpms.service.AchievementService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
    public Result<Page<Achievement>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                         @RequestParam(defaultValue = "10") Integer pageSize,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String type,
                                         @RequestParam(required = false) Integer projectId) {
        return Result.ok(achievementService.page(pageNum, pageSize, keyword, type, projectId, UserContext.get()));
    }

    @PostMapping
    public Result<Void> create(@RequestBody Achievement a) {
        a.setId(null);
        achievementService.save(a, UserContext.get());
        return Result.ok();
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Integer id, @RequestBody Achievement a) {
        a.setId(id);
        achievementService.save(a, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Integer id) {
        achievementService.remove(id, UserContext.get());
        return Result.ok();
    }
}
