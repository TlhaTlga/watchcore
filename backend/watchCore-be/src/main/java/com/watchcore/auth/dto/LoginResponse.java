



//kullanıcı başarılı bir giriş yaptığında frontendde gösterilecek olan jwt(java web token)
//bazlı kimlik doğrulama yanıtını taşıyan dto sınıfıdır
package com.watchcore.auth.dto;


import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginResponse {

    private String accessToken;//uygulama içerisinde yapılacak olan işlemlerin
    // hangi kullanıcı tarafından gerçekleştiridliğini ayırt etmek için
    // token tahsis edilir.

    // burda oluşturulan fieldler daha sonra buidler anotasyonu ile kullanılarak nesne oluşturulur.
    private String tokenType;

    private Long expiresIn;

    private String refreshToken;
}
