package com.example.blackspace.Controller.user;


import com.example.blackspace.Model.User;
import com.example.blackspace.Recaptcha.RecaptchaConfig;
import com.example.blackspace.SMS.EmailService;
import com.example.blackspace.Service.User.UserService;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/register")
public class RegistrationController {

    private static final Logger log = LoggerFactory.getLogger(RegistrationController.class);
    private static final String ADMIN_EMAIL = "blackspaceonlinestore9@gmail.com";

    private final RecaptchaConfig recaptchaConfig;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final UserService userService;
    private final com.example.blackspace.Config.LoginAttemptService loginAttemptService;

    public RegistrationController(
            RecaptchaConfig recaptchaConfig,
            PasswordEncoder passwordEncoder,
            EmailService emailService,
            UserService userService,
            com.example.blackspace.Config.LoginAttemptService loginAttemptService) {

        this.loginAttemptService = loginAttemptService;
        this.recaptchaConfig = recaptchaConfig;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.userService = userService;
    }

    // ✅ FIXED GET METHOD
    @GetMapping
    public String showRegistrationForm(Model model) {
        model.addAttribute("user", new User());

        // ✅ ADD reCAPTCHA SITE KEY
        model.addAttribute(
                "recaptchaSiteKey",
                recaptchaConfig.getSiteKey()
        );

        return "auth/register";
    }

    @PostMapping
    public String registerUser(
            @Valid @ModelAttribute User user,
            BindingResult bindingResult,
            @RequestParam("confirmPassword") String confirmPassword,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request
    ) {

        if (bindingResult.hasErrors()) {
            sendRegistrationFailureEmail(user.getEmail(), "Validation error: " + bindingResult.getFieldError().getDefaultMessage(), request);
            redirectAttributes.addFlashAttribute("error", bindingResult.getFieldError().getDefaultMessage());
            return "redirect:/register";
        }

        if (!user.getPassword().equals(confirmPassword)) {
            sendRegistrationFailureEmail(user.getEmail(), "Passwords do not match", request);
            redirectAttributes.addFlashAttribute("error", "Passwords do not match");
            return "redirect:/register";
        }

        if (userService.emailExists(user.getEmail())) {
            sendRegistrationFailureEmail(user.getEmail(), "Email already exists", request);
            redirectAttributes.addFlashAttribute("error", "Email already exists");
            return "redirect:/register";
        }

        if (userService.phoneExists(user.getPhoneNumber())) {
            sendRegistrationFailureEmail(user.getEmail(), "Phone number already exists: " + user.getPhoneNumber(), request);
            redirectAttributes.addFlashAttribute("error", "Phone number already exists");
            return "redirect:/register";
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setUsername(generateUsername(user.getFirstName(), user.getLastName()));
        user.setRole("SELLER");
        user.setEnabled(true);
        user.setStatus("1");

        userService.saveUser(user);

        log.info("Successful registration for: {} (username: {}) from IP: {}", user.getEmail(), user.getUsername(), getClientIp(request));

        redirectAttributes.addFlashAttribute("registered", true);
        redirectAttributes.addFlashAttribute("registeredName", user.getFirstName());

        return "redirect:/login";
    }

    private void sendRegistrationFailureEmail(String attemptedEmail, String reason, HttpServletRequest request) {
        String ipAddress = getClientIp(request);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        loginAttemptService.registerFailedAttempt(ipAddress);

        log.warn("Failed registration attempt for: {} from IP: {} - Reason: {}", attemptedEmail, ipAddress, reason);

        String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
                + "<div style='background:linear-gradient(135deg,#e67e22,#d35400);padding:30px;text-align:center;'>"
                + "<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Security Alert</h1>"
                + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>Registration Failure</p>"
                + "</div>"
                + "<div style='padding:28px;'>"
                + "<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>Failed Registration Attempt</h2>"
                + "<p style='font-size:16px;color:#3A3A40;'>A failed account creation attempt was detected.</p>"
                + "<table style='width:100%;border-collapse:collapse;margin:16px 0;'>"
                + "<tr><td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;color:#8A8A93;'>Email Used</td>"
                + "<td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;font-weight:600;'>" + attemptedEmail + "</td></tr>"
                + "<tr><td style='padding:8px 12px;color:#8A8A93;'>IP Address</td>"
                + "<td style='padding:8px 12px;font-weight:600;'>" + ipAddress + "</td></tr>"
                + "<tr><td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;color:#8A8A93;'>Time</td>"
                + "<td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;font-weight:600;'>" + timestamp + "</td></tr>"
                + "<tr><td style='padding:8px 12px;color:#8A8A93;'>Reason</td>"
                + "<td style='padding:8px 12px;font-weight:600;color:#dc3545;'>" + reason + "</td></tr>"
                + "</table>"
                + "</div>"
                + "<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>"
                + "<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>"
                + "<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
                + "</div>"
                + "</div></body></html>";

        new Thread(() -> {
            try {
                emailService.sendHtmlEmail(ADMIN_EMAIL, "⚠ Failed Registration Attempt - BlackSpace", html);
            } catch (Exception e) {
                log.error("Failed to send registration failure notification email", e);
            }
        }).start();
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String generateUsername(String firstName, String lastName) {
        String base = (firstName.substring(0, 1) + lastName)
                .toLowerCase()
                .replaceAll("\\s+", "");

        String username = base;
        int i = 1;
        while (userService.getUserByUsername(username).isPresent()) {
            username = base + i++;
        }
        return username;
    }
}

