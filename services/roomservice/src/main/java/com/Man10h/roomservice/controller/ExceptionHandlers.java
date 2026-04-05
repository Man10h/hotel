package com.Man10h.roomservice.controller;

import com.Man10h.roomservice.exceptions.GlobalException;
import com.Man10h.roomservice.exceptions.RoomNotFoundException;
import com.Man10h.roomservice.model.response.ErrorMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ExceptionHandlers {

    @ExceptionHandler(RoomNotFoundException.class)
    public ResponseEntity<ErrorMessage> roomNotFoundException(RoomNotFoundException ex) {
        return ResponseEntity.ok(
            new ErrorMessage(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                HttpStatus.NOT_FOUND.value()
            )
        );
    }

    @ExceptionHandler(GlobalException.class)
    public ResponseEntity<ErrorMessage> globalException(GlobalException ex) {
        return ResponseEntity.ok(
            new ErrorMessage(
                ex.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                HttpStatus.INTERNAL_SERVER_ERROR.value()
            )
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorMessage> illegalStateException(IllegalStateException ex) {
        return ResponseEntity.ok(
            new ErrorMessage(
                ex.getMessage(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                HttpStatus.CONFLICT.value()
            )
        );
    }
}
