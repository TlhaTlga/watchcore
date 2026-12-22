
//dış dğnyadan gelen auth isteklerini karşılar yani uygulamaya giriş için atuılan bütün istekleri karşılar.
// register ve login olmak üzere iki ayrı endpointi vardır.
// register yeni kullanıcıları temsil ederken login daha önceden kaydolmuş kullanıcıların gönderdiği istektir.
// requestleri alıp gerekli servis sınıfına ileterek alakalı response'u dönmekle mükellef bir sınftır.
//AuthService sınıfına parametre sağlar

//auth endpointlerini dış dünyadan alan rest controller
//kullandığı endpointler
//postlar: register, login, refresh, logout, verify-email, resend-verification, resend-verification, forgot-password, reset-password

//Request body içinde DTO'lar : RegisterRequest, LoginRequest, RefreshTokenRequest, TokenRequest, EmailRequest, ResetPasswordRequest veri olarak alır
//auth service parametre sağlar
//endpointler SecurityConfig içerisinde permitAll.
//Controller sadece request alır, validation tetikler, AuthService'e paslar ve response döner.


package com.watchcore.auth.controller;

import com.watchcore.auth.dto.*;
import com.watchcore.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController//http isteklerin karşılandığı api controllerdir
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/verify-email")
    public ResponseEntity<AuthMessageResponse> verifyEmail(@Valid @RequestBody TokenRequest request) {
        return ResponseEntity.ok(authService.verifyEmail(request));
    }

    @PostMapping("/resend-verification")
    public ResponseEntity<AuthMessageResponse> resendVerification(@Valid @RequestBody EmailRequest request) {
        return ResponseEntity.ok(authService.resendVerification(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<AuthMessageResponse> forgotPassword(@Valid @RequestBody EmailRequest request) {
        return ResponseEntity.ok(authService.forgotPassword(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<AuthMessageResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(authService.resetPassword(request));
    }
}
