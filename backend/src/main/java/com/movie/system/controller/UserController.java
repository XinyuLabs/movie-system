package com.movie.system.controller;

import com.movie.system.common.Result;
import com.movie.system.dto.request.ChangePasswordRequest;
import com.movie.system.dto.request.UpdateProfileRequest;
import com.movie.system.security.UserPrincipal;
import com.movie.system.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PutMapping("/profile")
    public Result<Void> updateProfile(@Valid @RequestBody UpdateProfileRequest req,
                                      @AuthenticationPrincipal UserPrincipal user) {
        userService.updateProfile(user.id(), req);
        return Result.success();
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req,
                                       @AuthenticationPrincipal UserPrincipal user) {
        userService.changePassword(user.id(), req);
        return Result.success();
    }
}
