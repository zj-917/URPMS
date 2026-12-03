package com.urpms.controller;

import com.urpms.auth.UserContext;
import com.urpms.common.Result;
import com.urpms.dto.ProfileForm;
import com.urpms.service.ProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 个人中心：查看资料、维护联系方式、自助修改口令。 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Result<Map<String, Object>> profile() {
        return Result.ok(profileService.profile(UserContext.get()));
    }

    @PutMapping
    public Result<Void> update(@RequestBody ProfileForm form) {
        profileService.update(form, UserContext.get());
        return Result.ok();
    }

    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        profileService.changePassword(body.get("oldPassword"), body.get("newPassword"), UserContext.get());
        return Result.ok();
    }
}
