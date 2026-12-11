package com.example.blackspace.Controller;

import com.example.blackspace.Model.Jobs.JobApplication;
import com.example.blackspace.Model.Jobs.JobPosting;
import com.example.blackspace.Recaptcha.RecaptchaConfig;
import com.example.blackspace.Recaptcha.RecaptchaService;
import com.example.blackspace.Repository.JobApplicationRepository;
import com.example.blackspace.SMS.EmailService;
import com.example.blackspace.Service.Jobs.JobApplicationService;
import com.example.blackspace.Service.Jobs.JobPostingService;
import com.example.blackspace.Service.Jobs.JobSubscriberService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Controller
public class JobsController {

    private static final Logger log = LoggerFactory.getLogger(JobsController.class);

    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;
    private final JobApplicationRepository jobApplicationRepository;
    private final EmailService emailService;
    private final JobSubscriberService jobSubscriberService;
    private final RecaptchaService recaptchaService;
    private final RecaptchaConfig recaptchaConfig;

    public JobsController(JobPostingService jobPostingService,
                          JobApplicationService jobApplicationService,
                          JobApplicationRepository jobApplicationRepository,
                          EmailService emailService,
                          JobSubscriberService jobSubscriberService,
                          RecaptchaService recaptchaService,
                          RecaptchaConfig recaptchaConfig) {
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
        this.jobApplicationRepository = jobApplicationRepository;
        this.emailService = emailService;
        this.jobSubscriberService = jobSubscriberService;
        this.recaptchaService = recaptchaService;
        this.recaptchaConfig = recaptchaConfig;
    }

    @GetMapping("/jobs")
    public String listJobs(Model model, @RequestParam(value = "q", required = false) String query) {
        if (query != null && !query.isBlank()) {
            model.addAttribute("jobs", jobPostingService.searchJobPostings(query));
            model.addAttribute("searchQuery", query);
        } else {
            model.addAttribute("jobs", jobPostingService.getOpenJobPostings());
        }
        return "jobs";
    }

    @PostMapping("/jobs/subscribe")
    public String subscribe(@RequestParam("email") String email,
                            RedirectAttributes redirectAttributes) {
        try {
            if (jobSubscriberService.isSubscribed(email)) {
                redirectAttributes.addFlashAttribute("subscribeInfo", "You are already subscribed to job alerts.");
            } else {
                jobSubscriberService.subscribe(email);
                redirectAttributes.addFlashAttribute("subscribeSuccess", "You have been subscribed to job alerts! Check your email for confirmation.");
            }
        } catch (Exception e) {
            log.error("Failed to subscribe email: {}", email, e);
            redirectAttributes.addFlashAttribute("subscribeError", "Failed to subscribe. Please try again.");
        }
        return "redirect:/jobs";
    }

    @GetMapping("/jobs/unsubscribe")
    public String unsubscribe(@RequestParam("token") String token,
                              RedirectAttributes redirectAttributes) {
        try {
            jobSubscriberService.unsubscribe(token);
            redirectAttributes.addFlashAttribute("subscribeSuccess", "You have been unsubscribed from job alerts.");
        } catch (Exception e) {
            log.error("Failed to unsubscribe with token: {}", token, e);
            redirectAttributes.addFlashAttribute("subscribeError", "Failed to unsubscribe. Please try again.");
        }
        return "redirect:/jobs";
    }

    @GetMapping("/jobs/{id}")
    public String viewJob(@PathVariable Long id, Model model) {
        JobPosting job = jobPostingService.findById(id);
        if (job == null) {
            return "redirect:/jobs";
        }
        model.addAttribute("job", job);
        model.addAttribute("application", new JobApplication());
        model.addAttribute("recaptchaSiteKey", recaptchaConfig.getSiteKey());
        return "viewjob";
    }

    @PostMapping("/jobs/{id}/apply")
    public String applyForJob(@PathVariable Long id,
                              @ModelAttribute JobApplication application,
                              @RequestParam(value = "resume", required = false) MultipartFile resume,
                              @RequestParam(value = "g-recaptcha-response", required = false) String captchaResponse,
                              RedirectAttributes redirectAttributes) {
        try {
            // Verify reCAPTCHA
            if (!recaptchaService.verify(captchaResponse)) {
                redirectAttributes.addFlashAttribute("error", "Please complete the reCAPTCHA verification.");
                return "redirect:/jobs/" + id;
            }

            JobPosting job = jobPostingService.findById(id);
            if (job == null || !"OPEN".equals(job.getStatus())) {
                redirectAttributes.addFlashAttribute("error", "This job is no longer accepting applications.");
                return "redirect:/jobs";
            }

            // Check duplicate email
            if (jobApplicationRepository.existsByJobPostingIdAndApplicantEmail(id, application.getApplicantEmail())) {
                redirectAttributes.addFlashAttribute("error", "An application with this email has already been submitted for this job.");
                return "redirect:/jobs/" + id;
            }

            // Check duplicate phone
            if (application.getApplicantPhone() != null && !application.getApplicantPhone().isBlank()
                    && jobApplicationRepository.existsByJobPostingIdAndApplicantPhone(id, application.getApplicantPhone())) {
                redirectAttributes.addFlashAttribute("error", "An application with this phone number has already been submitted for this job.");
                return "redirect:/jobs/" + id;
            }

            // Handle resume upload
            if (resume != null && !resume.isEmpty()) {
                String uploadDir = System.getProperty("user.dir") + "/uploads/jobs/resumes";
                Path uploadPath = Paths.get(uploadDir);
                Files.createDirectories(uploadPath);

                String filename = System.currentTimeMillis() + "_" + resume.getOriginalFilename();
                resume.transferTo(uploadPath.resolve(filename).toFile());
                application.setResumeFile(filename);
            }

            application.setId(null);
            application.setJobPostingId(id);
            application.setStatus("PENDING");
            jobApplicationService.saveApplication(application);

            // Send confirmation email to applicant
            try {
                String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'></head><body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
                        + "<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
                        + "<div style='background:linear-gradient(135deg,#0E0E11,#3A3A40);padding:30px;text-align:center;'>"
                        + "<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Online Store</h1>"
                        + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>Job Application Received</p>"
                        + "</div>"
                        + "<div style='padding:28px;'>"
                        + "<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>Thank you, " + application.getApplicantName() + "!</h2>"
                        + "<p style='font-size:16px;color:#3A3A40;'>Your application for <strong>" + job.getTitle() + "</strong> has been received.</p>"
                        + "<p style='color:#8A8A93;font-size:14px;'>We will review your application and get back to you soon.</p>"
                        + "</div>"
                        + "<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>"
                        + "<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>"
                        + "<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
                        + "</div>"
                        + "</div></body></html>";
                final String applicantEmail = application.getApplicantEmail();
                final String jobTitle = job.getTitle();
                new Thread(() -> {
                    try {
                        emailService.sendHtmlEmail(applicantEmail, "Application Received - " + jobTitle, html);
                    } catch (Exception ex) {
                        log.error("Failed to send application confirmation email to {}", applicantEmail, ex);
                    }
                }).start();
            } catch (Exception e) {
                log.error("Failed to build application confirmation email", e);
            }

            redirectAttributes.addFlashAttribute("success", "Your application has been submitted successfully! Check your email for confirmation.");
            return "redirect:/jobs/" + id;

        } catch (Exception e) {
            log.error("Failed to submit job application", e);
            redirectAttributes.addFlashAttribute("error", "Failed to submit application. Please try again.");
            return "redirect:/jobs/" + id;
        }
    }
}
