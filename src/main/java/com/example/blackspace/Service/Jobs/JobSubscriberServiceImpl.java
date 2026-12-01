package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobPosting;
import com.example.blackspace.Model.Jobs.JobSubscriber;
import com.example.blackspace.Repository.JobSubscriberRepository;
import com.example.blackspace.SMS.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class JobSubscriberServiceImpl implements JobSubscriberService {

    private static final Logger log = LoggerFactory.getLogger(JobSubscriberServiceImpl.class);

    private final JobSubscriberRepository jobSubscriberRepository;
    private final EmailService emailService;

    public JobSubscriberServiceImpl(JobSubscriberRepository jobSubscriberRepository,
                                    EmailService emailService) {
        this.jobSubscriberRepository = jobSubscriberRepository;
        this.emailService = emailService;
    }

    @Override
    public void subscribe(String email) {
        Optional<JobSubscriber> existing = jobSubscriberRepository.findByEmail(email);

        if (existing.isPresent()) {
            JobSubscriber subscriber = existing.get();
            if (subscriber.getActive()) {
                // Already subscribed
                return;
            }
            // Reactivate
            subscriber.setActive(true);
            subscriber.setSubscribedAt(LocalDateTime.now());
            subscriber.setUnsubscribeToken(UUID.randomUUID().toString());
            jobSubscriberRepository.save(subscriber);
        } else {
            JobSubscriber subscriber = new JobSubscriber(email);
            jobSubscriberRepository.save(subscriber);
        }

        // Send confirmation email
        try {
            String html = "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
                    + "<body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>"
                    + "<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>"
                    + "<div style='background:linear-gradient(135deg,#0E0E11,#3A3A40);padding:30px;text-align:center;'>"
                    + "<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Online Store</h1>"
                    + "<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>Job Alerts Subscription</p>"
                    + "</div>"
                    + "<div style='padding:28px;'>"
                    + "<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>You're Subscribed!</h2>"
                    + "<p style='font-size:15px;color:#3A3A40;line-height:1.6;'>You will now receive email notifications whenever new job opportunities are posted on BlackSpace.</p>"
                    + "<p style='color:#8A8A93;font-size:14px;'>You can unsubscribe at any time by clicking the unsubscribe link in any job notification email.</p>"
                    + "</div>"
                    + "<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>"
                    + "<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>"
                    + "<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>"
                    + "</div>"
                    + "</div></body></html>";
            emailService.sendHtmlEmail(email, "Job Alerts Subscription Confirmed - BlackSpace", html);
        } catch (Exception e) {
            log.error("Failed to send subscription confirmation email to {}", email, e);
        }
    }

    @Override
    public void unsubscribe(String token) {
        Optional<JobSubscriber> subscriber = jobSubscriberRepository.findByUnsubscribeToken(token);
        if (subscriber.isPresent()) {
            JobSubscriber sub = subscriber.get();
            sub.setActive(false);
            jobSubscriberRepository.save(sub);
        }
    }

    @Override
    public boolean isSubscribed(String email) {
        return jobSubscriberRepository.existsByEmailAndActiveTrue(email);
    }

    @Override
    public List<JobSubscriber> getActiveSubscribers() {
        return jobSubscriberRepository.findByActiveTrue();
    }

    @Override
    @Async
    public void notifySubscribers(JobPosting job) {
        List<JobSubscriber> subscribers = jobSubscriberRepository.findByActiveTrue();
        if (subscribers.isEmpty()) {
            return;
        }

        for (JobSubscriber subscriber : subscribers) {
            try {
                String html = buildJobNotificationEmail(job, subscriber);
                emailService.sendHtmlEmail(
                        subscriber.getEmail(),
                        "New Job Opening: " + job.getTitle() + " - BlackSpace",
                        html
                );
            } catch (Exception e) {
                log.error("Failed to send job notification to {}", subscriber.getEmail(), e);
            }
        }

        log.info("Job notification sent to {} subscribers for job: {}", subscribers.size(), job.getTitle());
    }

    private String buildJobNotificationEmail(JobPosting job, JobSubscriber subscriber) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'></head>")
                .append("<body style='margin:0;padding:0;background:#F6F6F4;font-family:Arial,sans-serif;'>")
                .append("<div style='max-width:500px;margin:30px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 20px rgba(0,0,0,.1);'>")

                // Header
                .append("<div style='background:linear-gradient(135deg,#0E0E11,#3A3A40);padding:30px;text-align:center;'>")
                .append("<h1 style='color:#fff;margin:12px 0 4px;font-size:20px;letter-spacing:1px;'>BlackSpace Online Store</h1>")
                .append("<p style='color:rgba(255,255,255,.6);margin:0;font-size:13px;'>New Job Opportunity</p>")
                .append("</div>")

                // Body
                .append("<div style='padding:28px;'>")
                .append("<h2 style='color:#3A3A40;margin:0 0 16px;font-size:18px;'>").append(escapeHtml(job.getTitle())).append("</h2>")
                .append("<table style='width:100%;border-collapse:collapse;margin-bottom:20px;'>");

        // Job details table
        if (job.getCompanyName() != null && !job.getCompanyName().isEmpty()) {
            html.append("<tr>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#8A8A93;font-size:13px;width:110px;'>Company</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#3A3A40;font-size:14px;font-weight:600;'>").append(escapeHtml(job.getCompanyName())).append("</td>")
                    .append("</tr>");
        }
        if (job.getLocation() != null && !job.getLocation().isEmpty()) {
            html.append("<tr>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#8A8A93;font-size:13px;'>Location</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#3A3A40;font-size:14px;'>").append(escapeHtml(job.getLocation())).append("</td>")
                    .append("</tr>");
        }
        if (job.getJobType() != null && !job.getJobType().isEmpty()) {
            html.append("<tr>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#8A8A93;font-size:13px;'>Type</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#3A3A40;font-size:14px;'>").append(escapeHtml(job.getJobType())).append("</td>")
                    .append("</tr>");
        }
        if (job.getSalaryRange() != null && !job.getSalaryRange().isEmpty()) {
            html.append("<tr>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#8A8A93;font-size:13px;'>Salary</td>")
                    .append("<td style='padding:8px 12px;border-bottom:1px solid #E7E7EA;color:#3A3A40;font-size:14px;'>").append(escapeHtml(job.getSalaryRange())).append("</td>")
                    .append("</tr>");
        }

        html.append("</table>");

        // Short description
        if (job.getShortDescription() != null && !job.getShortDescription().isEmpty()) {
            html.append("<p style='font-size:14px;color:#3A3A40;line-height:1.6;'>").append(escapeHtml(job.getShortDescription())).append("</p>");
        }

        // View Job button
        html.append("<div style='text-align:center;margin:24px 0 8px;'>")
                .append("<a href='/jobs/").append(job.getId()).append("' style='display:inline-block;padding:12px 32px;background:linear-gradient(135deg,#0E0E11,#3A3A40);color:#fff;text-decoration:none;border-radius:8px;font-size:14px;font-weight:600;letter-spacing:0.5px;'>View Job</a>")
                .append("</div>")
                .append("</div>");

        // Unsubscribe link
        html.append("<div style='padding:16px 28px;text-align:center;border-top:1px solid #E7E7EA;'>")
                .append("<a href='/jobs/unsubscribe?token=").append(subscriber.getUnsubscribeToken()).append("' style='color:#8A8A93;font-size:12px;text-decoration:underline;'>Unsubscribe from job alerts</a>")
                .append("</div>");

        // Footer
        html.append("<div style='background:#F6F6F4;padding:20px;text-align:center;border-top:1px solid #E7E7EA;'>")
                .append("<p style='margin:0 0 4px;color:#3A3A40;font-weight:600;font-size:13px;'>BlackSpace Online Store</p>")
                .append("<p style='margin:0;color:#8A8A93;font-size:12px;'>Lusaka, Zambia | +260 960 847 099</p>")
                .append("</div>")
                .append("</div></body></html>");

        return html.toString();
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
