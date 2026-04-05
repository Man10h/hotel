package com.Man10h.bookingservice.controller;

import com.Man10h.bookingservice.exception.GlobalException;
import com.Man10h.bookingservice.model.response.ErrorMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExceptionHandlers {

    @ExceptionHandler(GlobalException.class)
    public ResponseEntity<ErrorMessage> globalExceptionHandler(GlobalException e){
        return ResponseEntity.ok(
            new ErrorMessage(
                e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                HttpStatus.INTERNAL_SERVER_ERROR.value()
            )
        );
    }
}
