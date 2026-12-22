

//kullanıcı tarafından girilen e posta adresinin backende taşınmadan
// kontrollerini sağlamak adına kontrollerinin yapıldığı sınıftır.



package com.watchcore.auth.dto;

import jakarta.validation.constraints.Email;//mailin geçerli olup olmadığı kontrolü
import jakarta.validation.constraints.NotBlank;//mail alanının boş olup olmadığı kontrolü

//lombok kütüphanesinin consturctor oluşturmak için otomatik metod üreticileri
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EmailRequest {

    @NotBlank(message = "E-posta boş olamaz.")
    @Email(message = "Geçerli bir e-posta adresi giriniz.")
    private String email;
}
