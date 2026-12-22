package com.watchcore.auth.service;

import com.watchcore.auth.dto.*;
import com.watchcore.auth.entity.EmailVerificationToken;
import com.watchcore.auth.entity.PasswordResetToken;
import com.watchcore.auth.entity.RefreshToken;
import com.watchcore.auth.repository.EmailVerificationTokenRepository;
import com.watchcore.auth.repository.PasswordResetTokenRepository;
import com.watchcore.auth.repository.RefreshTokenRepository;
import com.watchcore.common.enums.UserRole;
import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.ConflictException;
import com.watchcore.notification.service.EmailService;
import com.watchcore.security.jwt.JwtService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

//lombok kütüphanesine ait bir anotasyondur. Sınıf içinde arka planda log basılmasını sağlar.
//E-posta atılamadığıdna uyarılara log basılmasını (log.warn()) sağlar.
@Slf4j

//Springe bu sınıfın iş mantığı servisi olduğunu ve spring konteyneri tarafından yönetilmesi gerektiğini söyler.
@Service

//sınıftaki private final olarak tanımlanmıi tüm değişkenler otomtatik bir constructor oluşturur.
//Buna springde Constructor injection denir.
@RequiredArgsConstructor
public class AuthService {

    //Db tablolarıyla haberleşen repository katmanları
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    //Şifreleri dbde açık metin yazmamak için Bcyrpt ile hashler
    private final PasswordEncoder passwordEncoder;

    //AccesToken üreten servis
    private final JwtService jwtService;

    //Raw token üretimi ve tokenleri dbye kaydetmeden önce SHA-256 ile hashleme işlemine yardımcı olan servis.
    private final AuthTokenService authTokenService;

    //Onay ve şifre sıfırlama e-postalarını atan servis
    private final EmailService emailService;


    //kodun içine hardcoding mandığıyla sayı atamak yerine application.properties dosyasındaki yapılandırma ayarlarını okur.
    //Eğer ayar dosyasında bu değer yoksa varsayılan değer olarak :'dan sonraki değeri atar.
    @Value("${watchcore.auth.refresh-token-days:30}")
    private long refreshTokenDays;
    @Value("${watchcore.auth.email-verification-hours:24}")
    private long emailVerificationHours;
    @Value("${watchcore.auth.password-reset-minutes:30}")
    private long passwordResetMinutes;
    @Value("${watchcore.auth.frontend-url:http://localhost:5173}")
    private String frontendUrl;


    //metot içindeki veritabanı işlemlerinden herhangi biri patlarsa o ana kadar yapılan tüm değişiklikler geri alınır.
    //Bu sayede db yarım kalmaz.
    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.getEmail());//eposta küçük harfe çevrilip boşluklar temizlenir
        if (userRepository.existsByEmail(normalizedEmail)) {//mailin kayıtlı olup olmadığı kontrolü
            throw new ConflictException("Bu e-posta adresi zaten kullanılıyor.");
        }

        User savedUser = userRepository.save(User.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(UserRole.USER)
                .enabled(true)
                .emailVerified(false)
                .build());

        //doğrulama tokeni üretilir ve e-posta atılır
        issueEmailVerification(savedUser);

        //dto olarak döndürülür
        return RegisterResponse.builder()
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .message("Kullanıcı başarıyla oluşturuldu. Doğrulama bağlantısı e-posta adresinize gönderildi.")
                .verificationRequired(true)
                .build();
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        //Kullanıcı e-posta ile aranır ve bulunamazsa BadRequestException fırlatılır.
        User user = userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .orElseThrow(() -> new BadRequestException("E-posta veya şifre hatalı."));

        //kullanıcının girdiği düz şifre ile dbdeki hashlenmiş şifre karşılaştırılır. Yanlışsa hata atılır
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadRequestException("E-posta veya şifre hatalı.");
        }
        //hesabın aktifliği kontrol edilir
        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new BadRequestException("Bu kullanıcı hesabı devre dışı bırakılmış.");
        }


        //son giriş tarihi güncellenir ve dbye kaydedilir
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);
        return issueSession(user);
    }

    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        RefreshToken currentToken = refreshTokenRepository
                .findByTokenAndRevokedFalse(authTokenService.hash(request.getRefreshToken()))
                .orElseThrow(() -> new BadRequestException("Refresh token geçersiz."));

        if (currentToken.getExpireAt().isBefore(LocalDateTime.now())) {
            currentToken.setRevoked(true);
            throw new BadRequestException("Oturum süresi dolmuş. Lütfen yeniden giriş yapın.");
        }
        if (!Boolean.TRUE.equals(currentToken.getUser().getEnabled())) {
            throw new BadRequestException("Bu kullanıcı hesabı devre dışı bırakılmış.");
        }

        currentToken.setRevoked(true);
        return issueSession(currentToken.getUser());
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenRepository
                .findByTokenAndRevokedFalse(authTokenService.hash(request.getRefreshToken()))
                .ifPresent(token -> token.setRevoked(true));
    }

    @Transactional
    public AuthMessageResponse verifyEmail(TokenRequest request) {
        EmailVerificationToken token = emailVerificationTokenRepository
                .findByTokenAndVerifiedFalse(authTokenService.hash(request.getToken()))
                .orElseThrow(() -> new BadRequestException("Doğrulama bağlantısı geçersiz."));

        if (token.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Doğrulama bağlantısının süresi dolmuş.");
        }

        token.setVerified(true);
        token.getUser().setEmailVerified(true);
        return message("E-posta adresiniz doğrulandı.");
    }

    @Transactional
    public AuthMessageResponse resendVerification(EmailRequest request) {
        userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .filter(user -> !Boolean.TRUE.equals(user.getEmailVerified()))
                .ifPresent(this::issueEmailVerification);

        return message("Hesap mevcut ve doğrulanmamışsa yeni doğrulama bağlantısı gönderildi.");
    }

    @Transactional
    public AuthMessageResponse forgotPassword(EmailRequest request) {
        userRepository.findByEmail(normalizeEmail(request.getEmail()))
                .filter(user -> Boolean.TRUE.equals(user.getEnabled()))
                .ifPresent(this::issuePasswordReset);

        return message("Bu e-posta ile eşleşen bir hesap varsa parola sıfırlama bağlantısı gönderildi.");
    }

    @Transactional
    public AuthMessageResponse resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = passwordResetTokenRepository
                .findByTokenAndUsedFalse(authTokenService.hash(request.getToken()))
                .orElseThrow(() -> new BadRequestException("Parola sıfırlama bağlantısı geçersiz."));

        if (token.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Parola sıfırlama bağlantısının süresi dolmuş.");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        token.setUsed(true);
        refreshTokenRepository.deleteAllByUser(user);
        return message("Parolanız güncellendi. Yeni parolanızla giriş yapabilirsiniz.");
    }


    //raw bir refresh token üretir ve hashleyip dbye kaydeder. İstemciye ise ham refresh tokeni ve
    // JwtService üzerinden ürettiği accesTokeni döner
    private LoginResponse issueSession(User user) {
        String rawRefreshToken = authTokenService.generateRawToken();
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .token(authTokenService.hash(rawRefreshToken))
                .expireAt(LocalDateTime.now().plusDays(refreshTokenDays))
                .revoked(false)
                .build());

        return LoginResponse.builder()
                .accessToken(jwtService.generateToken(user.getEmail()))
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationMs())
                .build();
    }



    //eski tokenleri dbden siler ve yeni token üretip dbye kaydeder ve mail gönderir.
    private void issueEmailVerification(User user) {
        emailVerificationTokenRepository.deleteAllByUser(user);
        String rawToken = authTokenService.generateRawToken();
        emailVerificationTokenRepository.save(EmailVerificationToken.builder()
                .user(user)
                .token(authTokenService.hash(rawToken))
                .expireAt(LocalDateTime.now().plusHours(emailVerificationHours))
                .verified(false)
                .build());

        String url = frontendUrl + "/verify-email?token=" + encode(rawToken);

        //eposta sunucusunda sorun çıkartıp mail gitmese dahi ana kayıt işlemi patlamasın diye
        //mail tama işlemi try-catche alınmış ve sadece log bastırılmıştır.
        try {
            emailService.sendEmailVerificationEmail(user.getEmail(), url);
        } catch (MailException exception) {
            log.warn("E-posta doğrulama mesajı gönderilemedi: {}", user.getEmail(), exception);
        }
    }

    private void issuePasswordReset(User user) {
        passwordResetTokenRepository.deleteAllByUser(user);
        String rawToken = authTokenService.generateRawToken();
        passwordResetTokenRepository.save(PasswordResetToken.builder()
                .user(user)
                .token(authTokenService.hash(rawToken))
                .expireAt(LocalDateTime.now().plusMinutes(passwordResetMinutes))
                .used(false)
                .build());

        String url = frontendUrl + "/reset-password?token=" + encode(rawToken);
        try {
            emailService.sendPasswordResetEmail(user.getEmail(), url);
        } catch (MailException exception) {
            log.warn("Parola sıfırlama mesajı gönderilemedi: {}", user.getEmail(), exception);
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private AuthMessageResponse message(String value) {
        return AuthMessageResponse.builder().message(value).build();
    }
}
