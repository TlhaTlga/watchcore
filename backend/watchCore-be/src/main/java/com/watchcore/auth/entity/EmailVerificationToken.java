


package com.watchcore.auth.entity;

import com.watchcore.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor//boş bir consturctor üretir. hibernate dbden veriyi çekerken arka planda nesne oluşturabilmek için
//mutlaka parametresiz boş constructora ihtiyaç duyar.
@AllArgsConstructor//lombok builder anotasyonunu düzgün çalıştırsın diye dolu bir constructor oluşturur. //builder yalnızca final stateleri constructor içine alırken allargs hepsini alır.
@Builder
@Entity// bu sınııfın dbde bir tablo olduğunu bildirir.
@Table(name = "email_verification_tokens")
public class EmailVerificationToken {


    //tablonun primary key kolonudur
    //veritabanına yeni bir kayıt eklendiğinde benzersiz bir uuid atanır
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;


    //refresh token sebebiyle bir kullanıcı için birden fazla token oluşabilir.
    // bu yüzden çok token --> tek kullanıcı mantığı oluşur
    @ManyToOne(fetch = FetchType.LAZY, optional = false)

    //db tablosunda user_id adında bir foreign key kolonu açarak users tablosuna bağlar.
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token", nullable = false, unique = true, length = 255)
    private String token;

    @Column(name = "expire_at", nullable = false)
    private LocalDateTime expireAt;

    @Column(name = "verified", nullable = false)
    private Boolean verified;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;



    //db kayıt atılmadan önce verified alanı varsayılan olarak null yapılır.
    // (bunu bi sor kral ya)
    @PrePersist
    public void prePersist() {
        if (this.verified == null) {
            this.verified = false;
        }
    }
}