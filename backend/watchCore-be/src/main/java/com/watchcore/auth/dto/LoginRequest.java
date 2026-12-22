//uygulamaya daha önceden kaydolmuş kullanıcının uygulamaya giriş yaparken vermesi gereken bilgileri tutan sayfadır.
//kullanıcı kaydolduktan sonra girişlerinde yalnzıca e-posta ve şifre ile giriş yapabilmektedir
package com.watchcore.auth.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {


    @NotBlank(message = "e-posta boş olamaz!")
    @Email(message = "Geerli bir e-posta adresi giriniz!")
    private String email;


    @NotBlank(message = "şifre boş olamaz")
    private String password;
}