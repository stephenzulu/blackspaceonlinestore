package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobPosting;
import com.example.blackspace.Repository.JobPostingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class JobPostingServiceImpl implements JobPostingService {

    private final JobPostingRepository jobPostingRepository;

    public JobPostingServiceImpl(JobPostingRepository jobPostingRepository) {
        this.jobPostingRepository = jobPostingRepository;
    }

    @Override
    public List<JobPosting> getAllJobPostings() {
        return jobPostingRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public List<JobPosting> getOpenJobPostings() {
        return jobPostingRepository.findByStatusOrderByCreatedAtDesc("OPEN");
    }

    @Override
    public JobPosting findById(Long id) {
        return jobPostingRepository.findById(id).orElse(null);
    }

    @Override
    @Transactional
    public JobPosting saveJobPosting(JobPosting jobPosting) {
        return jobPostingRepository.save(jobPosting);
    }

    @Override
    @Transactional
    public void deleteJobPosting(Long id) {
        if (jobPostingRepository.existsById(id)) {
            jobPostingRepository.deleteById(id);
        } else {
            throw new RuntimeException("Job posting not found with ID: " + id);
        }
    }

    @Override
    public List<JobPosting> searchJobPostings(String query) {
        if (query == null || query.isBlank()) {
            return getAllJobPostings();
        }
        return jobPostingRepository.searchByTitleOrDescription(query);
    }
}
