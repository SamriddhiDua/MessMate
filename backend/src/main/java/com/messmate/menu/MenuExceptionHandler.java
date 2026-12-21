package com.messmate.menu;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice(basePackages="com.messmate.menu")
public class MenuExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class) ResponseEntity<Map<String,String>> invalid(IllegalArgumentException ex) { return ResponseEntity.badRequest().body(Map.of("code","INVALID_MENU","message",ex.getMessage()==null?"Invalid menu data.":ex.getMessage())); }
    @ExceptionHandler(IllegalStateException.class) ResponseEntity<Map<String,String>> state(IllegalStateException ex) { return ResponseEntity.status(409).body(Map.of("code","INVALID_STATE","message",ex.getMessage()==null?"Operation unavailable.":ex.getMessage())); }
    @ExceptionHandler(NoSuchElementException.class) ResponseEntity<Map<String,String>> missing() { return ResponseEntity.status(404).body(Map.of("code","NOT_FOUND","message","Record not found.")); }
}
