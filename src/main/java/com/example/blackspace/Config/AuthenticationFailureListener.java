package com.example.blackspace.Config;

import com.example.blackspace.SMS.EmailService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class AuthenticationFailureListener {

    private static final Logger log = LoggerFactory.getLogger(AuthenticationFailureListener.class);

    private final EmailService emailService;
    private final LoginAttemptService loginAttemptService;

    private static final String ADMIN_EMAIL = "blackspaceonlinestore9@gmail.com";

    public AuthenticationFailureListener(EmailService emailService, LoginAttemptService loginAttemptService) {
        this.emailService = emailService;
        this.loginAttemptService = loginAttemptService;
    }

    @EventListener
    public void onAuthenticationFailure(AuthenticationFailureBadCredentialsEvent event) {
        String email = event.getAuthentication().getName();
        String ipAddress = getClientIp();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        loginAttemptService.registerFailedAttempt(ipAddress);
        int attemptCount = loginAttemptService.getAttemptCount(ipAddress);
        boolean blocked = loginAttemptService.isBlocked(ipAddress);

        log.warn("Failed login attempt #{} for: {} from IP: {} | Blocked: {}", attemptCount, email, ipAddress, blocked);

        String blockedRow = blocked
                ? "<tr><td style='padding:8px 12px;background:#fff3cd;border-radius:6px;color:#8A8A93;'>Status</td>"
                + "<td style='padding:8px 12px;background:#fff3cd;border-radius:6px;font-weight:600;color:#dc3545;'>IP BLOCKED until "
                + loginAttemptService.getBlockedUntil(ipAddress).format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "</td></tr>"
                : "";

        String html = buildAlertEmail(
                blocked ? "IP Address Blocked" : "Failed Login Attempt",
                "<p style='font-size:16px;color:#3A3A40;'>A failed login attempt was detected on your platform.</p>"
                        + "<table style='width:100%;border-collapse:collapse;margin:16px 0;'>"
                        + "<tr><td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;color:#8A8A93;'>Email Used</td>"
                        + "<td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;font-weight:600;'>" + email + "</td></tr>"
                        + "<tr><td style='padding:8px 12px;color:#8A8A93;'>IP Address</td>"
                        + "<td style='padding:8px 12px;font-weight:600;'>" + ipAddress + "</td></tr>"
                        + "<tr><td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;color:#8A8A93;'>Time</td>"
                        + "<td style='padding:8px 12px;background:#F6F6F4;border-radius:6px;font-weight:600;'>" + timestamp + "</td></tr>"
                        + "<tr><td style='padding:8px 12px;color:#8A8A93;'>Attempt #</td>"
                        + "<td style='padding:8px 12px;font-weight:600;color:#dc3545;'>" + attemptCount + " of 5</td></tr>"
                        + blockedRow
                        + "</table>"
                        + "<p style='color:#8A8A93;font-size:14px;'>IPs are automatically blocked for 15 minutes after 5 failed attempts.</p>"
        );

        final String subject = (blocked ? "🚫 IP Blocked" : "⚠ Failed Login Attempt") + " - BlackSpace";
        new Thread(() -> {
            try {
                emailService.sendHtmlEmail(ADMIN_EMAIL, subject, html);
            } catch (Exception e) {
                log.error("Failed to send login failure notification email", e);
            }
        }).start();
    }

    @EventListener
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        String email = event.getAuthentication().getName();
        String ipAddress = getClientIp();
        loginAttemptService.resetAttempts(ipAddress);
        log.info("Successful login for: {} from IP: {}", email, ipAddress);
    }

    private String getClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String forwarded = request.getHeader("X-Forwarded-For");
                if (forwarded != null && !forwarded.isEmpty()) {
                    return forwarded.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            log.debug("Could not determine client IP", e);
        }
        return "Unknown";
    }

    private String buildAlertEmail(String heading, String bodyContent) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
                + "<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
                + "<div style='background:linear-gradient(135deg,#dc3545,#c82333);padding:30px;text-align:center;'>"
                + "<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Security Alert</h1>"
                + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>Automated Notification</p>"
                + "</div>"
                + "<div style='padding:28px;'>"
                + "<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>" + heading + "</h2>"
                + bodyContent
                + "</div>"
                + "<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>"
                + "<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>"
                + "<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
                + "</div>"
                + "</div></body></html>";
    }
}
