package com.Man10h.paymentservice.controller;

import com.Man10h.paymentservice.exception.GlobalException;
import com.Man10h.paymentservice.exception.PaymentNotFoundException;
import com.Man10h.paymentservice.model.response.ErrorMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExceptionHandlers {

    @ExceptionHandler(GlobalException.class)
    public ResponseEntity<ErrorMessage> handleGlobalException(GlobalException e) {
        return ResponseEntity.ok(
            new ErrorMessage(
                e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                HttpStatus.INTERNAL_SERVER_ERROR.value()
            )
        );
    }

    @ExceptionHandler(PaymentNotFoundException.class)
    public ResponseEntity<ErrorMessage> paymentNotFoundException(PaymentNotFoundException e) {
        return ResponseEntity.ok(
            new ErrorMessage(
                e.getMessage(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                HttpStatus.NOT_FOUND.value()
            )
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorMessage> illegalStateException(IllegalStateException e) {
        return ResponseEntity.ok(
            new ErrorMessage(
                e.getMessage(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                HttpStatus.CONFLICT.value()
            )
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorMessage> illegalArgumentException(IllegalArgumentException e) {
        return ResponseEntity.ok(
            new ErrorMessage(
                e.getMessage(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                HttpStatus.BAD_REQUEST.value()
            )
        );
    }
}
