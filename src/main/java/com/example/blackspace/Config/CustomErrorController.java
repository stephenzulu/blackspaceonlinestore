package com.example.blackspace.Config;

import com.example.blackspace.SMS.EmailService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class CustomErrorController implements ErrorController {

    private static final Logger log = LoggerFactory.getLogger(CustomErrorController.class);
    private static final String ADMIN_EMAIL = "blackspaceonlinestore9@gmail.com";

    private final EmailService emailService;

    public CustomErrorController(EmailService emailService) {
        this.emailService = emailService;
    }

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object errorMessage = request.getAttribute(RequestDispatcher.ERROR_MESSAGE);
        Object requestUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        Throwable exception = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);

        int statusCode = 500;
        if (status != null) {
            statusCode = Integer.parseInt(status.toString());
        }

        String uri = requestUri != null ? requestUri.toString() : request.getRequestURI();
        String message = errorMessage != null && !errorMessage.toString().isEmpty()
                ? errorMessage.toString()
                : HttpStatus.resolve(statusCode) != null
                    ? HttpStatus.resolve(statusCode).getReasonPhrase()
                    : "Unknown error";

        // Send email for server errors (4xx and 5xx)
        sendErrorNotification(statusCode, message, uri, request, exception);

        model.addAttribute("status", statusCode);
        model.addAttribute("error", message);

        // Return specific error page if exists, otherwise generic
        if (statusCode == 404) {
            return "error/404";
        } else if (statusCode == 503) {
            return "error/503";
        }

        return "error";
    }

    private void sendErrorNotification(int statusCode, String message, String uri,
                                       HttpServletRequest request, Throwable exception) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            String method = request.getMethod();
            String userAgent = request.getHeader("User-Agent");
            String ip = getClientIp(request);
            String referer = request.getHeader("Referer");

            String exceptionInfo = "";
            if (exception != null) {
                exceptionInfo = "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;'>Exception:</td>"
                        + "<td style='padding:10px 12px;color:#C33636;font-weight:600;'>" + exception.getClass().getSimpleName() + "</td></tr>"
                        + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;'>Detail:</td>"
                        + "<td style='padding:10px 12px;'>" + (exception.getMessage() != null ? exception.getMessage() : "No message") + "</td></tr>";
            }

            // Pick header color based on status
            String headerColor = statusCode >= 500 ? "#C33636" : statusCode == 404 ? "#3B82F6" : "#E8611D";
            String statusLabel = statusCode >= 500 ? "Server Error" : statusCode == 404 ? "Not Found" : "Client Error";

            String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
                    + "<div style='max-width:560px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
                    // Header
                    + "<div style='background:linear-gradient(135deg," + headerColor + "," + headerColor + "cc);padding:24px 28px;'>"
                    + "<h1 style='color:#fff;margin:0 0 4px;font-size:18px;letter-spacing:0.5px;'>HTTP " + statusCode + " — " + statusLabel + "</h1>"
                    + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:12px;'>BlackSpace Error Notification</p>"
                    + "</div>"
                    // Body
                    + "<div style='padding:24px 28px;'>"
                    + "<table style='width:100%;border-collapse:collapse;'>"
                    + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;background:#F6F6F4;border-radius:6px;'>Time</td>"
                    + "<td style='padding:10px 12px;background:#F6F6F4;border-radius:6px;'>" + timestamp + "</td></tr>"
                    + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;'>Status</td>"
                    + "<td style='padding:10px 12px;font-weight:700;color:" + headerColor + ";'>" + statusCode + " " + message + "</td></tr>"
                    + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;background:#F6F6F4;border-radius:6px;'>URL</td>"
                    + "<td style='padding:10px 12px;background:#F6F6F4;border-radius:6px;'>" + method + " " + uri + "</td></tr>"
                    + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;'>IP</td>"
                    + "<td style='padding:10px 12px;'>" + ip + "</td></tr>"
                    + (referer != null ? "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;background:#F6F6F4;border-radius:6px;'>Referer</td>"
                    + "<td style='padding:10px 12px;background:#F6F6F4;border-radius:6px;font-size:0.85em;'>" + referer + "</td></tr>" : "")
                    + "<tr><td style='padding:10px 12px;font-weight:600;color:#8A8A93;white-space:nowrap;'>Browser</td>"
                    + "<td style='padding:10px 12px;font-size:0.82em;'>" + (userAgent != null ? userAgent : "Unknown") + "</td></tr>"
                    + exceptionInfo
                    + "</table>"
                    + "</div>"
                    // Footer
                    + "<div style='background:#F6F6F4;padding:16px 28px;text-align:center;border-top:1px solid #E7E7EA;'>"
                    + "<p style='margin:0;color:#8A8A93;font-size:11px;'>BlackSpace Online Store &middot; Automated Error Alert</p>"
                    + "</div>"
                    + "</div></body></html>";

            String subject = "HTTP " + statusCode + " on BlackSpace — " + method + " " + uri;
            new Thread(() -> {
                try {
                    emailService.sendHtmlEmail(ADMIN_EMAIL, subject, html);
                } catch (Exception ex) {
                    log.error("Failed to send error notification email", ex);
                }
            }).start();

        } catch (Exception e) {
            log.error("Failed to build error notification email for HTTP {}", statusCode, e);
        }
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
