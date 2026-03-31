package com.Man10h.authservice.controller;

import com.Man10h.authservice.exceptions.*;

import com.Man10h.authservice.model.response.ErrorMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExceptionHandlers {

    @ExceptionHandler(GlobalException.class)
    public ResponseEntity<ErrorMessage> handleException(GlobalException exception) {
        return ResponseEntity.ok(
          new ErrorMessage(
              exception.getMessage(),
              HttpStatus.NOT_FOUND.getReasonPhrase(),
              HttpStatus.NOT_FOUND.value()
          )
        );
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorMessage> handleException(UserNotFoundException exception) {
        return ResponseEntity.ok(
            new ErrorMessage(
                exception.getMessage(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                HttpStatus.NOT_FOUND.value()
            )
        );
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<ErrorMessage> handleException(AuthenticationFailedException exception) {
        return ResponseEntity.ok(
            new ErrorMessage(
                exception.getMessage(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                HttpStatus.BAD_REQUEST.value()
            )
        );
    }

    @ExceptionHandler(AccountNotEnabledException.class)
    public ResponseEntity<ErrorMessage> handleException(AccountNotEnabledException exception) {
        return ResponseEntity.ok(
            new ErrorMessage(
                exception.getMessage(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                HttpStatus.UNAUTHORIZED.value()
            )
        );
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ErrorMessage> handleException(UserAlreadyExistsException exception) {
        return ResponseEntity.ok(
            new ErrorMessage(
                exception.getMessage(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                HttpStatus.BAD_REQUEST.value()
            )
        );
    }
}
