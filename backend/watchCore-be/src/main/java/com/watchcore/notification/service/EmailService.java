package com.watchcore.notification.service;

import com.watchcore.alert.entity.Alert;
import com.watchcore.alert.enums.AlertType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender javaMailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public void sendAlertOpenedEmail(String recipient, Alert alert) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject(buildAlertOpenedEmailSubject(alert));
        message.setText(buildAlertOpenedEmailBody(alert));

        javaMailSender.send(message);
    }

    public void sendAlertResolvedEmail(String recipient, Alert alert) {
        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject("[WatchCore] Monitor RECOVERED - " + alert.getMonitor().getName());
        message.setText(buildAlertResolvedEmailBody(alert));

        javaMailSender.send(message);//springin mail gönderme servisi. SMTP ayarları app.yml/properties içinde bulunur.
        //smtp: simple mail transfer protocol
        //email service --> JavaMailSender --> SMTP bağlantısı --> Mail sağlayıcısının SMTP sunucusu --> Alıcının mail sunucusu --> Kullanıcının gelen kutusu
    }

    public void sendEmailVerificationEmail(String recipient, String verificationUrl) {
        sendAuthEmail(
                recipient,
                "[WatchCore] E-posta adresinizi doğrulayın",
                "WatchCore hesabınızı doğrulamak için aşağıdaki bağlantıyı açın:\n\n"
                        + verificationUrl
                        + "\n\nBu bağlantı sınırlı bir süre geçerlidir."
        );
    }

    public void sendPasswordResetEmail(String recipient, String resetUrl) {
        sendAuthEmail(
                recipient,
                "[WatchCore] Parola sıfırlama isteği",
                "Parolanızı yenilemek için aşağıdaki bağlantıyı açın:\n\n"
                        + resetUrl
                        + "\n\nBu isteği siz yapmadıysanız e-postayı yok sayabilirsiniz."
        );
    }

    private void sendAuthEmail(String recipient, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(body);
        javaMailSender.send(message);
    }

    private String buildAlertOpenedEmailSubject(Alert alert) {
        String monitorName = alert.getMonitor().getName();

        if (alert.getAlertType() == AlertType.SSL_EXPIRING) {
            return "[WatchCore] SSL Expiring - " + monitorName;
        }

        if (alert.getAlertType() == AlertType.SSL_EXPIRED) {
            return "[WatchCore] SSL Expired - " + monitorName;
        }

        return "[WatchCore] Monitor DOWN - " + monitorName;
    }

    private String buildAlertOpenedEmailBody(Alert alert) {
        String alertExplanation = switch (alert.getAlertType()) {
            case SSL_EXPIRING -> "Monitorünüzün SSL sertifikası yakında sona erecek.";
            case SSL_EXPIRED -> "Monitorünüzün SSL sertifikası sona ermiş görünüyor.";
            default -> "Monitorünüz DOWN durumuna geçti.";
        };

        return "WatchCore Alert\n\n"
                + alertExplanation + "\n\n"
                + "Monitor: " + alert.getMonitor().getName() + "\n"
                + "Alert Tipi: " + alert.getAlertType() + "\n"
                + "Seviye: " + alert.getSeverity() + "\n"
                + "Durum: " + alert.getStatus() + "\n"
                + "Açılış Zamanı: " + alert.getOpenedAt() + "\n\n"
                + "Detay:\n"
                + alert.getMessage() + "\n\n"
                + "Bu mail WatchCore tarafından otomatik olarak gönderilmiştir.";
    }

    private String buildAlertResolvedEmailBody(Alert alert) {
        return "WatchCore Recovery Notification\n\n"
                + "Monitorünüz tekrar normal duruma döndü.\n\n"
                + "Monitor: " + alert.getMonitor().getName() + "\n"
                + "Alert Tipi: " + alert.getAlertType() + "\n"
                + "Alert Durumu: " + alert.getStatus() + "\n"
                + "Açılış Zamanı: " + alert.getOpenedAt() + "\n"
                + "Kapanış Zamanı: " + alert.getClosedAt() + "\n\n"
                + "Problem artık çözülmüş görünüyor.\n\n"
                + "Bu mail WatchCore tarafından otomatik olarak gönderilmiştir.";
    }
}
