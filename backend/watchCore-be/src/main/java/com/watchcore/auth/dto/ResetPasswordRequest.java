package com.watchcore.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {

    @NotBlank(message = "Token boş olamaz.")
    private String token;

    @NotBlank(message = "Şifre boş olamaz.")
    @Size(min = 8, max = 20, message = "Şifre en az 8 en fazla 20 karakterden oluşmalıdır.")
    private String password;
}
