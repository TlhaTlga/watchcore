
//mevcut ayarları getirir ve günceller



package com.watchcore.usersettings.controller;

import com.watchcore.usersettings.dto.UpdateUserSettingsRequest;
import com.watchcore.usersettings.dto.UserSettingsResponse;
import com.watchcore.usersettings.service.UserSettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/user-settings")
@RequiredArgsConstructor
public class UserSettingsController {

    private final UserSettingsService userSettingsService;

    @GetMapping("/me")
    public ResponseEntity<UserSettingsResponse> getCurrentUserSettings(
            Authentication authentication
    ) {
        String userEmail = authentication.getName();

        UserSettingsResponse response = userSettingsService.getCurrentUserSettings(userEmail);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    public ResponseEntity<UserSettingsResponse> updateCurrentUserSettings(
            Authentication authentication,
            @Valid @RequestBody UpdateUserSettingsRequest request
    ) {
        String userEmail = authentication.getName();

        UserSettingsResponse response =
                userSettingsService.updateCurrentUserSettings(userEmail, request);

        return ResponseEntity.ok(response);
    }
}