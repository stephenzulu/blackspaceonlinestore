package com.example.blackspace.Controller;

import com.example.blackspace.Model.EmailLog;
import com.example.blackspace.Model.User;
import com.example.blackspace.Repository.EmailLogRepository;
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
    private final EmailLogRepository emailLogRepository;

    public AdminEmailController(UserService userService, EmailService emailService, EmailLogRepository emailLogRepository) {
        this.userService = userService;
        this.emailService = emailService;
        this.emailLogRepository = emailLogRepository;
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
        model.addAttribute("emailLogs", emailLogRepository.findAllByOrderBySentAtDesc());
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
            String fullName = recipient != null ? recipient.getFirstName() + " " + recipient.getLastName() : email;

            String html = buildBrandedEmail(subject,
                    "<p style='font-size:16px;color:#3A3A40;'>Hi <strong>" + firstName + "</strong>,</p>"
                    + "<div style='font-size:15px;color:#3A3A40;line-height:1.7;white-space:pre-line;'>" + message + "</div>");

            final String recipientEmail = email;
            new Thread(() -> {
                try {
                    emailService.sendHtmlEmail(recipientEmail, subject, html);
                    emailLogRepository.save(new EmailLog(recipientEmail, fullName, subject, message, "SINGLE", "SENT"));
                    log.info("Single email sent to: {} | Subject: {}", recipientEmail, subject);
                } catch (Exception ex) {
                    emailLogRepository.save(new EmailLog(recipientEmail, fullName, subject, message, "SINGLE", "FAILED"));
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
                String firstName = recipient.getFirstName() != null ? recipient.getFirstName() : "Customer";
                String fullName = firstName + " " + (recipient.getLastName() != null ? recipient.getLastName() : "");
                try {
                    String html = buildBrandedEmail(subject,
                            "<p style='font-size:16px;color:#3A3A40;'>Hi <strong>" + firstName + "</strong>,</p>"
                            + "<div style='font-size:15px;color:#3A3A40;line-height:1.7;white-space:pre-line;'>" + message + "</div>");

                    emailService.sendHtmlEmail(recipient.getEmail(), subject, html);
                    emailLogRepository.save(new EmailLog(recipient.getEmail(), fullName.trim(), subject, message, "BULK", "SENT"));
                    sent++;
                } catch (Exception e) {
                    emailLogRepository.save(new EmailLog(recipient.getEmail(), fullName.trim(), subject, message, "BULK", "FAILED"));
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
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
                + "<body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,Helvetica,sans-serif;'>"
                + "<div style='max-width:560px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.08);'>"
                + "<div style='background:linear-gradient(135deg,#0E0E11,#1a1a1e);padding:0;'>"
                + "<div style='height:4px;background:linear-gradient(90deg,#E8611D,#F59E0B,#E8611D);'></div>"
                + "<div style='padding:28px 32px;text-align:center;'>"
                + "<h1 style='color:#fff;margin:0 0 4px;font-size:22px;font-weight:700;letter-spacing:1.5px;'>BLACK<span style='color:#E8611D;'>SPACE</span></h1>"
                + "<p style='color:rgba(255,255,255,.5);margin:0;font-size:12px;letter-spacing:2px;text-transform:uppercase;'>Online Store</p>"
                + "</div></div>"
                + "<div style='padding:32px;'>"
                + "<h2 style='color:#0E0E11;margin:0 0 20px;font-size:20px;font-weight:700;border-bottom:2px solid #E8611D;padding-bottom:12px;display:inline-block;'>" + heading + "</h2>"
                + "<div style='margin-top:8px;'>" + bodyContent + "</div>"
                + "</div>"
                + "<div style='background:#0E0E11;padding:24px 32px;text-align:center;'>"
                + "<p style='margin:0 0 6px;color:#fff;font-weight:700;font-size:14px;letter-spacing:0.5px;'>BlackSpace Online Store</p>"
                + "<p style='margin:0 0 4px;color:rgba(255,255,255,.5);font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
                + "<p style='margin:0 0 12px;color:rgba(255,255,255,.4);font-size:11px;'>www.blackspaceonline.com</p>"
                + "<div style='border-top:1px solid rgba(255,255,255,.1);padding-top:12px;'>"
                + "<a href='mailto:blackspaceonlinestore9@gmail.com' style='color:#E8611D;text-decoration:none;font-size:12px;font-weight:600;'>blackspaceonlinestore9@gmail.com</a>"
                + "</div>"
                + "</div>"
                + "</div>"
                + "<p style='text-align:center;color:#8A8A93;font-size:11px;margin:16px 0;'>You received this email from BlackSpace Online Store.</p>"
                + "</body></html>";
    }
}
