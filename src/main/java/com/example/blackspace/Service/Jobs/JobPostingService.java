package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobPosting;

import java.util.List;

public interface JobPostingService {

    List<JobPosting> getAllJobPostings();

    List<JobPosting> getOpenJobPostings();

    JobPosting findById(Long id);

    JobPosting saveJobPosting(JobPosting jobPosting);

    void deleteJobPosting(Long id);

    List<JobPosting> searchJobPostings(String query);
}
