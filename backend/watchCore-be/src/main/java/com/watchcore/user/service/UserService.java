
//kullanıcıyı bulur ve profil DTO'suna dönüştürür.




package com.watchcore.user.service;

import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.user.dto.UserProfileResponse;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public UserProfileResponse getCurrentUserProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(UserNotFoundException::new);

        return UserProfileResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}