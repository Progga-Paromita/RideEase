package com.kuet.rideease.exception;

import com.kuet.rideease.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(),
                "We couldn't find what you were looking for.", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public Object handleStaticOrPathNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, "The requested resource was not found.",
                "We couldn't find that page.", request);
    }

    @ExceptionHandler({InvalidRideStateException.class, DuplicateResourceException.class, OptimisticLockingFailureException.class})
    public Object handleConflict(RuntimeException ex, HttpServletRequest request) {
        String msg = ex instanceof OptimisticLockingFailureException
                ? "This trip was just updated by someone else. Please refresh and try again."
                : ex.getMessage();
        return respond(HttpStatus.CONFLICT, msg, msg, request);
    }

    @ExceptionHandler(UnprocessableRequestException.class)
    public Object handleUnprocessable(UnprocessableRequestException ex, HttpServletRequest request) {
        return respond(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String combined = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .distinct()
                .collect(Collectors.joining(" "));
        if (combined.isBlank()) {
            combined = "Please check your details and try again.";
        }
        return respond(HttpStatus.BAD_REQUEST, combined, combined, request);
    }

    @ExceptionHandler({IllegalArgumentException.class, HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public Object handleBadRequest(Exception ex, HttpServletRequest request) {
        String message = ex instanceof IllegalArgumentException
                ? ex.getMessage()
                : "Please check the information you entered and try again.";
        return respond(HttpStatus.BAD_REQUEST, message, message, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Object handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN,
                ex.getMessage() != null ? ex.getMessage() : "You don't have access to this page.",
                "You don't have access to this page",
                request);
    }

    @ExceptionHandler(Exception.class)
    public Object handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error on {}", request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong, please try again.",
                "Something went wrong, please try again",
                request);
    }

    private Object respond(HttpStatus status, String apiMessage, String friendlyPageMessage, HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path != null && path.startsWith("/api/")) {
            ApiErrorResponse body = ApiErrorResponse.builder()
                    .timestamp(Instant.now())
                    .status(status.value())
                    .error(status.getReasonPhrase())
                    .message(apiMessage)
                    .path(path)
                    .build();
            return ResponseEntity.status(status)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body);
        }
        ModelAndView mav = new ModelAndView("error/friendly-error");
        mav.setStatus(status);
        mav.addObject("pageTitle", status == HttpStatus.FORBIDDEN ? "Access Restricted" : "Notice");
        mav.addObject("friendlyHeading", status == HttpStatus.FORBIDDEN
                ? "You don't have access to this page"
                : (status == HttpStatus.NOT_FOUND ? "We couldn't find that page" : "Something went wrong, please try again"));
        mav.addObject("friendlyMessage", friendlyPageMessage);
        return mav;
    }
}
