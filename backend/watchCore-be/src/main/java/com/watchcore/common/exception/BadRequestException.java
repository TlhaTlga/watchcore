
//geçersiz kullanıcı veya domain verilerinde 400 status code basar

package com.watchcore.common.exception;

//hatalı kullanıcı ya da domain girişlerinde RuntimeExcepiton fırlatılır. Burada throw-new yapısı sayesinde istenilen hata mesajı basılır.
//GlobalExcepitonHandler bu hatayı yakalayarak 400 status code döner ve mesajla birlitkte temiz bir json cevabı oluşturur.
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}