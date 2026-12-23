package com.project.blog_application.controller;

import com.project.blog_application.dto.RegistrationRequestDto;
import com.project.blog_application.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/register")
    public String showRegistrationForm(Model model) {

        model.addAttribute(
                "registrationRequestDto",
                new RegistrationRequestDto()
        );

        return "auth/register";
    }

    /*@PostMapping("/register")
    public String registerUser(
            @ModelAttribute("registrationRequestDto")
            RegistrationRequestDto dto,
            RedirectAttributes redirectAttributes) {

        try {
            registrationService.registerUser(dto);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Registration successful! Please log in."
            );

            return "redirect:/login";

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );

            return "redirect:/register";
        }
    }*/

    @PostMapping("/register")
    public String registerUser(
            @Valid @ModelAttribute("registrationRequestDto")
            RegistrationRequestDto dto,

            BindingResult bindingResult,

            RedirectAttributes redirectAttributes) {

        // Check DTO validation errors
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {

            registrationService.registerUser(dto);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Registration successful! Please log in."
            );

            return "redirect:/login";

        } catch (IllegalArgumentException e) {

            bindingResult.reject("registration.failed", e.getMessage());

            return "auth/register";
        }
    }

}
