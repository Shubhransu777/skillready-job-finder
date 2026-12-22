package com.jobfinder.auth;

import com.jobfinder.common.Enums.Role;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new AuthService.RegisterRequest("", "", "", Role.JOB_SEEKER));
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("form") AuthService.RegisterRequest form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account created! Check your email (or dev mail preview log) to verify your address and activate job alerts.");
            return "redirect:/auth/login";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/verify")
    public String verify(@RequestParam String token, RedirectAttributes redirectAttributes) {
        boolean ok = authService.verifyEmail(token);
        if (ok) {
            redirectAttributes.addFlashAttribute("successMessage",
                    "Email verified! Automated skill-matched job alerts are now active.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "This verification link is invalid or has expired.");
        }
        return "redirect:/auth/login";
    }

    @GetMapping("/forgot-password")
    public String forgotPasswordPage() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam String email, RedirectAttributes redirectAttributes) {
        authService.requestPasswordReset(email);
        redirectAttributes.addFlashAttribute("successMessage",
                "If an account exists for that email, a password reset link has been sent.");
        return "redirect:/auth/login";
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam String token,
            @RequestParam String password,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        try {
            boolean ok = authService.resetPassword(token, password);
            if (ok) {
                redirectAttributes.addFlashAttribute("successMessage", "Password updated. You can now sign in.");
                return "redirect:/auth/login";
            }
            model.addAttribute("token", token);
            model.addAttribute("errorMessage", "Reset link is invalid or expired.");
            return "auth/reset-password";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("token", token);
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/reset-password";
        }
    }
}
