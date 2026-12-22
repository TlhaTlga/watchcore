

//Uygulama genelindeki tüm hataları standardize etmek için kullanılır.

package com.watchcore.common.exception;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ErrorResponse {

    private LocalDateTime timestamp;
    private Integer status;
    private String error;
    private String message;
    private String path;//apı endpoint yolu. (isteğin atıldığı http url/endpoint yolu)
}