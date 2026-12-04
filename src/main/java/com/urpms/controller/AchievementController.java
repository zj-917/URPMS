package com.urpms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.entity.Achievement;
import com.urpms.service.AchievementService;
import org.springframework.web.bind.annotation.*;

/**
 * 成果归档入口：分页查询、登记、修改、删除。
 *
 * 可见范围与写权限都在 AchievementService 内判断，控制器不感知角色。
 */
@RestController
@RequestMapping("/api/achievements")
public class AchievementController {

    private final AchievementService achievementService;

    public AchievementController(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @GetMapping
/** 成果分页，按当前用户可见范围过滤。 */
    public Result<Page<Achievement>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                         @RequestParam(defaultValue = "10") Integer pageSize,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String type,
                                         @RequestParam(required = false) Integer projectId) {
        return Result.ok(achievementService.page(pageNum, pageSize, keyword, type, projectId, UserContext.get()));
    }

    @PostMapping
/** 登记成果，挂项目时会校验访问权并查重。 */
    public Result<Void> create(@RequestBody Achievement a) {
        a.setId(null);
        achievementService.save(a, UserContext.get());
        return Result.ok();
    }

    @PutMapping("/{id}")
/** 修改成果，仅登记人或管理员。 */
    public Result<Void> update(@PathVariable Integer id, @RequestBody Achievement a) {
        a.setId(id);
        achievementService.save(a, UserContext.get());
        return Result.ok();
    }

    @DeleteMapping("/{id}")
/** 删除成果。 */
    public Result<Void> delete(@PathVariable Integer id) {
        achievementService.remove(id, UserContext.get());
        return Result.ok();
    }
}
