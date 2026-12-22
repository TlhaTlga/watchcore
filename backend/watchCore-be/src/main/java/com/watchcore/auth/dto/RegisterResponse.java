package com.watchcore.auth.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class RegisterResponse {

    private UUID userId;

    private String email;

    private String message;

    private Boolean verificationRequired;
}
