package com.watchcore.auth.repository;

import com.watchcore.auth.entity.PasswordResetToken;
import com.watchcore.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {


    //bu metodun sql karşılığı:
    //findBy: arama yapar ( SELECT * FROM)
    // Token: token kolonu verilen parametreye eşit olsun ( WHERE token = ?)
    //AND: İkinci bir şart eklenir (AND)
    //UsedFalse: used kolonu false olsun  (used = false)

    //SELECT *
    //FROM password_reset_tokens
    //WHERE token = 'kullanıcının_gönderdiği_token_metni'
    //  AND used = false;
    Optional<PasswordResetToken> findByTokenAndUsedFalse(String token);


    //deleteAllBy: dbde toplu silme yap (DELETE FROM)
    //User: user_id: kolonu verilen kullanıcıya eşit olanları seç ( WHERE user_id = ?)


    //DELETE FROM password_reset_tokens
    //WHERE user_id = 'kullanıcının_uuid_bilgisi';
    void deleteAllByUser(User user);
}
