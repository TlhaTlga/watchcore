
//frontendden gelen ayar değişikliklerini taşır



package com.watchcore.usersettings.dto;

import com.watchcore.alert.enums.AlertSeverity;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateUserSettingsRequest {

    private Boolean emailNotificationsEnabled;

    private Boolean dailyReportEnabled;

    private AlertSeverity alertThreshold;

    @Email(message = "Geçerli bir bildirim e-posta adresi giriniz.")
    @Size(max = 255, message = "Bildirim e-postası en fazla 255 karakter olabilir.")
    private String notificationEmail;

    @Size(max = 100, message = "Timezone en fazla 100 karakter olabilir.")
    private String timezone;
}