
//frontende gönderilecek olan güvenli kullanıcı bilgilerini taşır.





package com.watchcore.user.dto;


import com.watchcore.common.enums.UserRole;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class UserProfileResponse {

    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private UserRole role;
}