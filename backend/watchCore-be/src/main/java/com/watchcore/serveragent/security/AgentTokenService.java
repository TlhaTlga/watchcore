
//agentin backende metrics göndermek için özel token üretir.
//sınfı tokeni random olarak üretir.
//tokenin düz halini dbde saklamak yerine sha-256 hashini üretir
//Böylece db geçirilse bile gerçek agent token direkt görünmez
package com.watchcore.serveragent.security;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class AgentTokenService {

    private static final String TOKEN_PREFIX = "wc_agent_";

    private static final int TOKEN_BYTES = 32;//kendine güvenen buraya brute force dener

    private final SecureRandom secureRandom = new SecureRandom();

    //yeni agent token üretme işlemi burada gerçekleşir.
    public String generateToken() {
        byte[] tokenBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(tokenBytes);

        return TOKEN_PREFIX + Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(tokenBytes);
    }

    public String hash(String token) {
        if (token == null || token.isBlank()) {
            return "";
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algoritması kullanılamıyor.",
                    exception
            );
        }
    }
}
