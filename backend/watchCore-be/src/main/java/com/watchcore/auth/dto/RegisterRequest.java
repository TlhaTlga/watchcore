

//eğer kullanıcı uygulamaya ilk defa giriş yapacaksa kullanıcının veri tabanına benzersiz şekilde kaydedilebilmesi için vermesi gereken kullanıcı bilgilerini tutar

package com.watchcore.auth.dto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.apache.logging.log4j.message.Message;

@Getter
@Setter
public class RegisterRequest {
@NotBlank(message = "Ad boş olamaz!")
@Size(max = 100, message = "Ad en fazla 100 karakter olabilir!")
    private String firstName;

@NotBlank(message = "Soyad boş olamaz!")
@Size(max = 100, message = "Soyad en fazla 100 karakter olabilir!")
    private String lastName;

@NotBlank(message = "e-posta boş olamaz!")
@Size(max = 255, message = "e-posta en fazla 255 karakterden oluşabilir!")
@Email(message = "Geçerli bir e-posta giriniz!")
    private String email;



//güvenliği artırmak için @pattern anotasyonu eklenerek büyük küçük harf gibi detaylı kurallar eklenebilir.
@NotBlank(message = "Şifre boş olamaz!")
@Size(min = 8, max = 20, message = "Şifre en az 8 en fazla 20 karakterden oluşmalıdır!")
    private String password;
}