package com.hospital.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest req, Model model) {
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.NOT_FOUND, ex.getMessage());
        }
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler({BusinessValidationException.class, IllegalArgumentException.class})
    public Object handleBadRequest(RuntimeException ex, HttpServletRequest req, Model model) {
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req, Model model) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .findFirst()
                .orElse("Dữ liệu đầu vào không hợp lệ");
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.BAD_REQUEST, msg);
        }
        model.addAttribute("errorMessage", msg);
        return "error";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Object handleFileTooLarge(MaxUploadSizeExceededException ex, HttpServletRequest req, Model model) {
        String msg = "Kích thước tệp tải lên vượt quá giới hạn cho phép (50MB).";
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.PAYLOAD_TOO_LARGE, msg);
        }
        model.addAttribute("errorMessage", msg);
        return "error";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest req, Model model) {
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.FORBIDDEN, ex.getMessage());
        }
        model.addAttribute("errorMessage", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest req, Model model) {
        if (isApiRequest(req)) {
            return buildJsonError(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
        }
        model.addAttribute("errorMessage", "Lỗi hệ thống: " + ex.getMessage());
        return "error";
    }

    private boolean isApiRequest(HttpServletRequest req) {
        String uri = req.getRequestURI();
        String accept = req.getHeader("Accept");
        return (uri != null && uri.startsWith("/api/")) ||
               (accept != null && accept.contains("application/json"));
    }

    private ResponseEntity<Map<String, Object>> buildJsonError(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
