package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobApplication;

import java.util.List;

public interface JobApplicationService {

    List<JobApplication> getApplicationsForJob(Long jobPostingId);

    JobApplication findById(Long id);

    JobApplication saveApplication(JobApplication application);

    JobApplication updateStatus(Long id, String status);

    long countByJobId(Long jobPostingId);

    long countPendingByJobId(Long jobPostingId);
}
