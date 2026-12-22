


//bu sınıf bir request dtosudur. amacı süresi dolmuş acces tokenini yenilemek için frontendin gönderdiği
//refresh token verisini karşılamaktır.
package com.watchcore.auth.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token boş olamaz.")
    private String refreshToken;
}
