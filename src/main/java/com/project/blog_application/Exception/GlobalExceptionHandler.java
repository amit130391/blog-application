package com.project.blog_application.Exception;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.nio.file.AccessDeniedException;

@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(UserNotFoundException.class)
    public String handleUserNotFound(
            UserNotFoundException ex, Model model) {

        model.addAttribute("errorMessage", ex.getMessage());

        return "error/404";
    }

    @ExceptionHandler(PostNotFoundException.class)
    public String handlePostNotFound(
            PostNotFoundException ex, Model model) {

        model.addAttribute("errorMessage", ex.getMessage());

        return "error/404";
    }

    @ExceptionHandler(Exception.class)
    public String handleGenericException(
            Exception ex, Model model) {

        model.addAttribute(
                "errorMessage",
                "Something went wrong. Please try again later."
        );

        return "error/500";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String handleAccessDeniedException(
            AccessDeniedException exception,
            Model model) {

        model.addAttribute("errorMessage", exception.getMessage());

        return "error/403";
    }

}
