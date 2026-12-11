package com.example.blackspace.Passwordreset;

import com.example.blackspace.Recaptcha.RecaptchaConfig;
import com.example.blackspace.Recaptcha.RecaptchaService;
import com.example.blackspace.Repository.user.UserRepository;
import com.example.blackspace.SMS.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PasswordResetController {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetController.class);

    private final UserRepository userRepo;
    private final PasswordResetService resetService;
    private final EmailService emailService;
    private final RecaptchaConfig recaptchaConfig;
    private final RecaptchaService recaptchaService;

    public PasswordResetController(
            UserRepository userRepo,
            PasswordResetService resetService,
            EmailService emailService,
            RecaptchaConfig recaptchaConfig,
            RecaptchaService recaptchaService) {
        this.userRepo = userRepo;
        this.resetService = resetService;
        this.emailService = emailService;
        this.recaptchaConfig = recaptchaConfig;
        this.recaptchaService = recaptchaService;
    }

    // Forgot password page
    @GetMapping("/forgot-password")
    public String forgotPassword(Model model) {
        model.addAttribute("recaptchaSiteKey", recaptchaConfig.getSiteKey());
        return "forgot-password";
    }

    // Submit email
    @PostMapping("/forgot-password")
    public String processForgotPassword(
            @RequestParam String email,
            @RequestParam(value = "g-recaptcha-response", required = false) String captchaResponse,
            RedirectAttributes redirect,
            HttpServletRequest request) {

        String ipAddress = getClientIp(request);

        if (captchaResponse == null || !recaptchaService.verify(captchaResponse)) {
            log.warn("Failed forgot-password attempt for: {} from IP: {} - Reason: reCAPTCHA verification failed", email, ipAddress);
            redirect.addFlashAttribute("error", "Please complete the reCAPTCHA verification.");
            return "redirect:/forgot-password";
        }

        var userOpt = userRepo.findByEmail(email);
        if (userOpt.isEmpty()) {
            log.warn("Failed forgot-password attempt for: {} from IP: {} - Reason: Email not found", email, ipAddress);
            redirect.addFlashAttribute("error", "No account found with that email address.");
            return "redirect:/forgot-password";
        }

        try {
            var user = userOpt.get();
            String token = resetService.createResetToken(user);

            String baseUrl = request.getScheme() + "://" + request.getServerName();
            int port = request.getServerPort();
            if (port != 80 && port != 443) {
                baseUrl += ":" + port;
            }
            String link = baseUrl + "/reset-password?token=" + token;

            String html = buildBrandedEmail(
                "Password Reset Request",
                "<p style='font-size:16px;color:#3A3A40;'>We received a request to reset your password for your <strong>BlackSpace Online Store</strong> account.</p>"
                + "<div style='text-align:center;margin:24px 0;'>"
                + "<a href='" + link + "' style='display:inline-block;padding:14px 36px;"
                + "background:linear-gradient(135deg,#E8611D,#B8480F);color:#fff;text-decoration:none;"
                + "border-radius:10px;font-weight:600;font-size:15px;'>Reset My Password</a>"
                + "</div>"
                + "<p style='color:#8A8A93;font-size:13px;'>This link will expire in <strong>30 minutes</strong>.</p>"
                + "<p style='color:#8A8A93;font-size:12px;'>If you didn't request this, you can safely ignore this email.</p>"
            );

            final String userEmail = user.getEmail();
            new Thread(() -> {
                try {
                    emailService.sendHtmlEmail(userEmail, "BlackSpace - Password Reset", html);
                    log.info("Password reset link sent to: {}", userEmail);
                } catch (Exception ex) {
                    log.error("Failed to send password reset email to {}", userEmail, ex);
                }
            }).start();
            log.info("Password reset link requested for: {} from IP: {}", email, ipAddress);
        } catch (Exception e) {
            log.error("Failed to process forgot-password request for email: {} from IP: {}", email, ipAddress, e);
            redirect.addFlashAttribute("error", "Something went wrong. Please try again.");
            return "redirect:/forgot-password";
        }

        redirect.addFlashAttribute("message",
                "A password reset link has been sent to your email.");
        return "redirect:/forgot-password";
    }

    // Reset page
    @GetMapping("/reset-password")
    public String resetPassword(@RequestParam String token, Model model) {
        if (!resetService.isValid(token)) {
            log.warn("Invalid or expired password reset token used");
            return "redirect:/login?invalid-token";
        }
        model.addAttribute("token", token);
        return "reset-password";
    }

    // Save new password
    @PostMapping("/reset-password")
    public String savePassword(
            @RequestParam String token,
            @RequestParam String password,
            RedirectAttributes redirect) {

        try {
            resetService.resetPassword(token, password);
            log.info("Password reset successful for token");
            redirect.addFlashAttribute("success", "Password reset successful");
            return "redirect:/login";
        } catch (RuntimeException e) {
            log.warn("Failed password reset attempt - Reason: {}", e.getMessage());
            redirect.addFlashAttribute("error", "Invalid or expired reset link");
            return "redirect:/forgot-password";
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String buildBrandedEmail(String heading, String bodyContent) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
            + "<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
            + "<div style='background:linear-gradient(135deg,#0E0E11,#3A3A40);padding:30px;text-align:center;'>"
            + "<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Online Store</h1>"
            + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>Your AI-Powered Marketplace</p>"
            + "</div>"
            + "<div style='padding:28px;'>"
            + "<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>" + heading + "</h2>"
            + bodyContent
            + "</div>"
            + "<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>"
            + "<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>"
            + "<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
            + "<p style='margin:4px 0 0;color:#8A8A93;font-size:11px;'>Sent from: <a href='mailto:blackspaceonlinestore9@gmail.com' style='color:#E8611D;text-decoration:none;'>blackspaceonlinestore9@gmail.com</a></p>"
            + "<p style='margin:4px 0 0;color:#8A8A93;font-size:11px;'>www.blackspaceonline.com</p>"
            + "</div>"
            + "</div></body></html>";
    }

}

