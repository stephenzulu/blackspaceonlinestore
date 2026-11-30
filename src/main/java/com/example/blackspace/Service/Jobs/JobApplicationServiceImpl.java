package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobApplication;
import com.example.blackspace.Repository.JobApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class JobApplicationServiceImpl implements JobApplicationService {

    private final JobApplicationRepository jobApplicationRepository;

    public JobApplicationServiceImpl(JobApplicationRepository jobApplicationRepository) {
        this.jobApplicationRepository = jobApplicationRepository;
    }

    @Override
    public List<JobApplication> getApplicationsForJob(Long jobPostingId) {
        return jobApplicationRepository.findByJobPostingIdOrderByCreatedAtDesc(jobPostingId);
    }

    @Override
    public JobApplication findById(Long id) {
        return jobApplicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Job application not found with id: " + id));
    }

    @Override
    @Transactional
    public JobApplication saveApplication(JobApplication application) {
        return jobApplicationRepository.save(application);
    }

    @Override
    @Transactional
    public JobApplication updateStatus(Long id, String status) {
        JobApplication application = findById(id);
        application.setStatus(status);
        return jobApplicationRepository.save(application);
    }

    @Override
    public long countByJobId(Long jobPostingId) {
        return jobApplicationRepository.countByJobPostingId(jobPostingId);
    }

    @Override
    public long countPendingByJobId(Long jobPostingId) {
        return jobApplicationRepository.countByJobPostingIdAndStatus(jobPostingId, "PENDING");
    }
}
