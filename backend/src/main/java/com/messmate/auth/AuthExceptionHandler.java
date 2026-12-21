package com.messmate.auth;
import com.messmate.auth.dto.AuthDtos.ErrorResponse;
import com.messmate.auth.service.AuthService.DuplicateEmailException;
import com.messmate.auth.service.AuthService.InvalidCredentialsException;
import com.messmate.auth.service.AuthService.PasswordRejectedException;
import com.messmate.auth.service.AuthService.InvalidProfileException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
@RestControllerAdvice
public class AuthExceptionHandler {
 @ExceptionHandler(HttpMessageNotReadableException.class) ResponseEntity<ErrorResponse> unreadable(){return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_REQUEST","Request body is invalid."));}
 @ExceptionHandler(DuplicateEmailException.class) ResponseEntity<ErrorResponse> duplicate(){return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("EMAIL_EXISTS","An account with this email already exists."));}
 @ExceptionHandler(PasswordRejectedException.class) ResponseEntity<ErrorResponse> passwordRejected(){return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_ERROR","Password exceeds the supported UTF-8 byte length."));}
 @ExceptionHandler(InvalidCredentialsException.class) ResponseEntity<ErrorResponse> invalid(){return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ErrorResponse("INVALID_CREDENTIALS","Email or password is incorrect."));}
 @ExceptionHandler(InvalidProfileException.class) ResponseEntity<ErrorResponse> invalidProfile(){return ResponseEntity.badRequest().body(new ErrorResponse("INVALID_PROFILE","Select an active hostel belonging to the selected campus."));}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e){String message=e.getBindingResult().getFieldErrors().stream().findFirst().map(x->x.getField()+": invalid value").orElse("Request validation failed.");return ResponseEntity.badRequest().body(new ErrorResponse("VALIDATION_ERROR",message));}
}


