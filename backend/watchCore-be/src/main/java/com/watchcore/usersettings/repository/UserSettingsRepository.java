



//ayarları kullanıcı idsine göre bulur



package com.watchcore.usersettings.repository;


import com.watchcore.usersettings.entity.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserSettingsRepository extends JpaRepository<UserSettings, UUID> {

    Optional<UserSettings> findByUserId(UUID userId);
}