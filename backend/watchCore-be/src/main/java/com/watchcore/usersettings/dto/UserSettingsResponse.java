
//güncel ayarları frontende döndürür.




package com.watchcore.usersettings.dto;

import com.watchcore.alert.enums.AlertSeverity;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserSettingsResponse {

    private Boolean emailNotificationsEnabled;
    private Boolean dailyReportEnabled;
    private AlertSeverity alertThreshold;
    private String notificationEmail;
    private String timezone;
}