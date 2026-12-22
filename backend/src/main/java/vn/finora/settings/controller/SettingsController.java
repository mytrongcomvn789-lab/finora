package vn.finora.settings.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.finora.common.security.AuthenticatedUserId;
import vn.finora.settings.dto.SettingsResponse;
import vn.finora.settings.dto.UpdateSettingsRequest;
import vn.finora.settings.service.SettingsService;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

    private final SettingsService settings;

    SettingsController(SettingsService settings) {
        this.settings = settings;
    }

    @GetMapping
    SettingsResponse get(@AuthenticatedUserId Long userId) {
        return settings.get(userId);
    }

    @PutMapping
    SettingsResponse update(@AuthenticatedUserId Long userId, @Valid @RequestBody UpdateSettingsRequest body) {
        return settings.update(userId, body);
    }
}
