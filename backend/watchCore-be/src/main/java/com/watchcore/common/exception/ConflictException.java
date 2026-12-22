//Email çakışması durumlarında 409 status code basar
//400 değil de 409 basılır çünkü 400BadRequest istemcinin gönderdiği verinin formatı veya yapısı
//bozuk olduğunda dönülür ancak ConflictExceptionda format doğrudur yalnızca daha önce kullanılmıştır.
package com.watchcore.common.exception;

public class ConflictException extends RuntimeException {

    //GlobalException ile bu hata yakalanarak 409 status code basılır ve message metni ile birlikte temiz bir json cevap döner.
    public ConflictException(String message) {
        super(message);
    }
}