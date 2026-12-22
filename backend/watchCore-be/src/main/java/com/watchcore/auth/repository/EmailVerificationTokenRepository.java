package com.watchcore.auth.repository;

//işlem yapacağımız entity sınıflarını projeye dahil eder
import com.watchcore.auth.entity.EmailVerificationToken;
import com.watchcore.user.entity.User;

//jpanın crud metodlarını hazır olarak sunar
import org.springframework.data.jpa.repository.JpaRepository;

//dbden dönebilecek olan null değerini hesaba katar ve null pointer exception hatasını önler
import java.util.Optional;
import java.util.UUID;



//bu interface'i kullanarak arka planda EmailVerificationToken tablosu üzerinde çalışacak
// ve Primary Keyi UUID olan hazır bir repository sınıfı üret
//class değil interface kullanıldı çünkü sql sorguları springe aşağıdaki delivery queryler aracılığıyla otomatik olarak yazdırılacak.
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {


    //Metod adı spring'in anlayacağı şekilde yazıldığından spring bunu otomatik olarak
    //SELECT * FROM email_verification_tokens WHERE token = ? AND verified = false;
    //sorgusuna dönüştürür. Yani kullanıcı e-posta onay linkine tıkladığında o tokenin
    //henüz dbde olup olmadığı ve onaylanıp onaylanmama durumu kontrol edilir
    Optional<EmailVerificationToken> findByTokenAndVerifiedFalse(String token);


    //Spring bu kodu otomatik olarak
    //DELETE FROM email_verification_tokens WHERE user_id = ?;
    //sorgusuna çevirir. Yani kullanıcı bir onay e-postası istediğinde
    //kirlilik olmaması adına kullanıcıya ait tüm eski onay tokenlerini dbden silmek için kullanılır.
    void deleteAllByUser(User user);
}
