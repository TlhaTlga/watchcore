
//Giriş yapan kullanıcının profil endpointini sunar.



package com.watchcore.user.controller;

import com.watchcore.user.dto.UserProfileResponse;
import com.watchcore.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUser(Authentication authentication) {
        String email = authentication.getName();

        UserProfileResponse response = userService.getCurrentUserProfile(email);

        return ResponseEntity.ok(response);
    }
}