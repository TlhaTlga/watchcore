//kullanıcınn ayarlarını bulur yoksa varsayılan ayar oluşturur.






package com.watchcore.usersettings.service;

import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import com.watchcore.usersettings.dto.UpdateUserSettingsRequest;
import com.watchcore.usersettings.dto.UserSettingsResponse;
import com.watchcore.usersettings.entity.UserSettings;
import com.watchcore.usersettings.repository.UserSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserSettingsService {

    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;

    @Transactional
    public UserSettingsResponse getCurrentUserSettings(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        UserSettings settings = getOrCreateSettings(user);

        return mapToResponse(settings);
    }

    @Transactional
    public UserSettingsResponse updateCurrentUserSettings(
            String userEmail,
            UpdateUserSettingsRequest request
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        UserSettings settings = getOrCreateSettings(user);

        if (request.getEmailNotificationsEnabled() != null) {
            settings.setEmailNotificationsEnabled(request.getEmailNotificationsEnabled());
        }

        if (request.getDailyReportEnabled() != null) {
            settings.setDailyReportEnabled(request.getDailyReportEnabled());
        }

        if (request.getAlertThreshold() != null) {
            settings.setAlertThreshold(request.getAlertThreshold());
        }

        if (request.getNotificationEmail() != null) {
            settings.setNotificationEmail(request.getNotificationEmail());
        }

        if (request.getTimezone() != null && !request.getTimezone().isBlank()) {
            settings.setTimezone(request.getTimezone());
        }

        UserSettings savedSettings = userSettingsRepository.save(settings);

        return mapToResponse(savedSettings);
    }

    private UserSettings getOrCreateSettings(User user) {
        return userSettingsRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserSettings settings = UserSettings.builder()
                            .user(user)
                            .emailNotificationsEnabled(true)
                            .dailyReportEnabled(false)
                            .alertThreshold(com.watchcore.alert.enums.AlertSeverity.LOW)
                            .notificationEmail(user.getEmail())
                            .timezone("Europe/Istanbul")
                            .build();

                    return userSettingsRepository.save(settings);
                });
    }

    private UserSettingsResponse mapToResponse(UserSettings settings) {
        return UserSettingsResponse.builder()
                .emailNotificationsEnabled(settings.getEmailNotificationsEnabled())
                .dailyReportEnabled(settings.getDailyReportEnabled())
                .alertThreshold(settings.getAlertThreshold())
                .notificationEmail(settings.getNotificationEmail())
                .timezone(settings.getTimezone())
                .build();
    }
}