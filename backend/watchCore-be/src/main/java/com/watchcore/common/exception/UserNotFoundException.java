package com.watchcore.common.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("Kullanıcı bulunamadı.");
    }

    public UserNotFoundException(String message) {
        super(message);
    }
}