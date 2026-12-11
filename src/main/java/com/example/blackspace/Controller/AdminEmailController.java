package com.example.blackspace.Controller;

import com.example.blackspace.Model.User;
import com.example.blackspace.SMS.EmailService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/email")
public class AdminEmailController {

    private static final Logger log = LoggerFactory.getLogger(AdminEmailController.class);

    private final UserService userService;
    private final EmailService emailService;

    public AdminEmailController(UserService userService, EmailService emailService) {
        this.userService = userService;
        this.emailService = emailService;
    }

    @GetMapping
    public String showEmailPage(Model model, HttpSession session) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
        User adminUser = userService.findByUsername(username);
        if (adminUser == null) {
            adminUser = new User();
            adminUser.setFirstName("Admin");
        }
        model.addAttribute("user", adminUser);
        model.addAttribute("allUsers", userService.getAllUsers());
        return "admin/email";
    }

    @PostMapping("/send-single")
    public String sendSingleEmail(@RequestParam String email,
                                  @RequestParam String subject,
                                  @RequestParam String message,
                                  RedirectAttributes redirect) {

        try {
            User recipient = userService.getUserByEmail(email).orElse(null);
            String firstName = recipient != null ? recipient.getFirstName() : "Customer";

            String html = buildBrandedEmail(subject,
                    "<p style='font-size:16px;color:#3A3A40;'>Hi <strong>" + firstName + "</strong>,</p>"
                    + "<div style='font-size:15px;color:#3A3A40;line-height:1.7;white-space:pre-line;'>" + message + "</div>");

            final String recipientEmail = email;
            new Thread(() -> {
                try {
                    emailService.sendHtmlEmail(recipientEmail, subject, html);
                    log.info("Single email sent to: {} | Subject: {}", recipientEmail, subject);
                } catch (Exception ex) {
                    log.error("Failed to send email to {}: {}", recipientEmail, ex.getMessage());
                }
            }).start();
            redirect.addFlashAttribute("success", "Email sent successfully to " + email);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", email, e.getMessage());
            redirect.addFlashAttribute("error", "Failed to send email to " + email);
        }

        return "redirect:/admin/email";
    }

    @PostMapping("/send-bulk")
    public String sendBulkEmail(@RequestParam String subject,
                                @RequestParam String message,
                                @RequestParam(value = "roleFilter", required = false) String roleFilter,
                                RedirectAttributes redirect) {

        List<User> allUsers = userService.getAllUsers();

        // Filter by role if specified
        List<User> recipients = allUsers.stream()
                .filter(u -> u.getEmail() != null && !u.getEmail().isEmpty())
                .filter(u -> u.getEnabled() != null && u.getEnabled())
                .filter(u -> roleFilter == null || roleFilter.equals("ALL") || roleFilter.equals(u.getRole()))
                .toList();

        if (recipients.isEmpty()) {
            redirect.addFlashAttribute("error", "No recipients found for the selected filter.");
            return "redirect:/admin/email";
        }

        int recipientCount = recipients.size();
        new Thread(() -> {
            int sent = 0;
            int failed = 0;
            for (User recipient : recipients) {
                try {
                    String firstName = recipient.getFirstName() != null ? recipient.getFirstName() : "Customer";
                    String html = buildBrandedEmail(subject,
                            "<p style='font-size:16px;color:#3A3A40;'>Hi <strong>" + firstName + "</strong>,</p>"
                            + "<div style='font-size:15px;color:#3A3A40;line-height:1.7;white-space:pre-line;'>" + message + "</div>");

                    emailService.sendHtmlEmail(recipient.getEmail(), subject, html);
                    sent++;
                } catch (Exception e) {
                    log.error("Failed to send bulk email to {}: {}", recipient.getEmail(), e.getMessage());
                    failed++;
                }
            }
            log.info("Bulk email completed | Subject: {} | Sent: {} | Failed: {} | Filter: {}", subject, sent, failed, roleFilter);
        }).start();

        redirect.addFlashAttribute("success", "Bulk email is being sent to " + recipientCount + " recipients.");
        return "redirect:/admin/email";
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
                + "<p style='margin:4px 0 0;color:#8A8A93;font-size:11px;'>www.blackspaceonline.com</p>"
                + "</div>"
                + "</div></body></html>";
    }
}
