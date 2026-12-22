//agent tokeni geçersiz olduğunda kullanılır.

package com.watchcore.common.exception;



//RuntimeExcepiton kullanılmasının sebebi hatayı fırlatan her metodun sonunda
// bu exceptionu try-catch içine alma zorundalığının kaldırılmasıdır.
//RuntimeExcepiton sayesinde istediğimiz yerde throw new içerisinde hata fırlatılabilir.
public class AgentAuthenticationException extends RuntimeException {

    //üst sınıf olan RuntimeException consturctoruna varsayılan hata mesajı gönderilir
    //böylece hata fırlatıldığında mesaj otomatik olarak aşağıdaki olur.
    public AgentAuthenticationException() {
        super("Geçersiz veya eksik WatchCore agent tokenı.");
    }

    //Bu hata fırlatıldığında GlobalExceptionHandler bu hatayı yakalayarak 401 status codu ile belirlediğimiz hata mesajı olan
    //"Geçersiz veya eksik WatchCore agent tokenı" mesajını dönerek temiz bir json yanıtı döner.



}
