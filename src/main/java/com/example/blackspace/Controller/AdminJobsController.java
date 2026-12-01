package com.example.blackspace.Controller;

import com.example.blackspace.Model.Jobs.JobApplication;
import com.example.blackspace.Model.Jobs.JobPosting;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.Jobs.JobApplicationService;
import com.example.blackspace.Service.Jobs.JobPostingService;
import com.example.blackspace.Service.Jobs.JobSubscriberService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminJobsController {

    private static final Logger log = LoggerFactory.getLogger(AdminJobsController.class);

    private final JobPostingService jobPostingService;
    private final JobApplicationService jobApplicationService;
    private final UserService userService;
    private final JobSubscriberService jobSubscriberService;

    public AdminJobsController(JobPostingService jobPostingService,
                               JobApplicationService jobApplicationService,
                               UserService userService,
                               JobSubscriberService jobSubscriberService) {
        this.jobPostingService = jobPostingService;
        this.jobApplicationService = jobApplicationService;
        this.userService = userService;
        this.jobSubscriberService = jobSubscriberService;
    }

    @GetMapping("/admin/jobs")
    public String manageJobs(Model model, HttpSession session) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
        User user = userService.findByUsername(username);
        if (user == null) {
            user = new User();
            user.setFirstName("User Null");
        }
        model.addAttribute("user", user);
        model.addAttribute("jobs", jobPostingService.getAllJobPostings());
        model.addAttribute("jobPosting", new JobPosting());
        return "admin/managejobs";
    }

    @PostMapping("/admin/jobs/add")
    public String addJob(@ModelAttribute JobPosting jobPosting,
                         HttpSession session,
                         RedirectAttributes redirectAttributes) {
        try {
            String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
            jobPosting.setPostedBy(username);
            jobPosting.setStatus("OPEN");
            JobPosting savedJob = jobPostingService.saveJobPosting(jobPosting);
            jobSubscriberService.notifySubscribers(savedJob);
            redirectAttributes.addFlashAttribute("success", "Job posted successfully!");
        } catch (Exception e) {
            log.error("Failed to add job", e);
            redirectAttributes.addFlashAttribute("error", "Failed to add job!");
        }
        return "redirect:/admin/jobs";
    }

    @PostMapping("/admin/jobs/update")
    public String updateJob(@ModelAttribute JobPosting jobPosting,
                            RedirectAttributes redirectAttributes) {
        try {
            JobPosting existing = jobPostingService.findById(jobPosting.getId());
            if (existing != null) {
                existing.setTitle(jobPosting.getTitle());
                existing.setDescription(jobPosting.getDescription());
                existing.setShortDescription(jobPosting.getShortDescription());
                existing.setCategory(jobPosting.getCategory());
                existing.setLocation(jobPosting.getLocation());
                existing.setJobType(jobPosting.getJobType());
                existing.setSalaryRange(jobPosting.getSalaryRange());
                existing.setRequirements(jobPosting.getRequirements());
                existing.setCompanyName(jobPosting.getCompanyName());
                existing.setDeadline(jobPosting.getDeadline());
                existing.setStatus(jobPosting.getStatus());
                jobPostingService.saveJobPosting(existing);
                redirectAttributes.addFlashAttribute("success", "Job updated successfully!");
            }
        } catch (Exception e) {
            log.error("Failed to update job", e);
            redirectAttributes.addFlashAttribute("error", "Failed to update job!");
        }
        return "redirect:/admin/jobs";
    }

    @GetMapping("/admin/jobs/delete/{id}")
    public String deleteJob(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        jobPostingService.deleteJobPosting(id);
        redirectAttributes.addFlashAttribute("success", "Job deleted successfully!");
        return "redirect:/admin/jobs";
    }

    @GetMapping("/admin/jobs/{id}/applications")
    public String viewApplications(@PathVariable Long id, Model model, HttpSession session) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
        User user = userService.findByUsername(username);
        if (user == null) {
            user = new User();
            user.setFirstName("User Null");
        }
        model.addAttribute("user", user);

        JobPosting job = jobPostingService.findById(id);
        model.addAttribute("job", job);
        model.addAttribute("applications", jobApplicationService.getApplicationsForJob(id));
        model.addAttribute("totalApplications", jobApplicationService.countByJobId(id));
        model.addAttribute("pendingApplications", jobApplicationService.countPendingByJobId(id));
        return "admin/jobapplications";
    }

    @PostMapping("/admin/jobs/applications/{id}/status")
    public String updateApplicationStatus(@PathVariable Long id,
                                          @RequestParam("status") String status,
                                          @RequestParam("jobId") Long jobId,
                                          RedirectAttributes redirectAttributes) {
        jobApplicationService.updateStatus(id, status);
        redirectAttributes.addFlashAttribute("success", "Application status updated!");
        return "redirect:/admin/jobs/" + jobId + "/applications";
    }
}
