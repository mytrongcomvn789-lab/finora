package vn.finora.user.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.user.dto.CurrentUserResponse;
import vn.finora.user.dto.UpdateProfileRequest;
import vn.finora.user.service.UserService;

/** Đổi mật khẩu ({@code PUT /users/me/password}) nằm ở module auth, cùng các phần khác về mật khẩu. */
@RestController
@RequestMapping("/api/v1/users/me")
public class ProfileController {

    private final UserService userService;

    ProfileController(UserService userService) {
        this.userService = userService;
    }

    @PutMapping
    CurrentUserResponse update(@AuthenticatedUserId Long userId, @Valid @RequestBody UpdateProfileRequest body) {
        return CurrentUserResponse.of(userService.rename(userId, body.fullName()));
    }
}
