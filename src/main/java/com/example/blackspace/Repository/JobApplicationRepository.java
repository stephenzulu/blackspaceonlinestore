package com.example.blackspace.Repository;

import com.example.blackspace.Model.Jobs.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByJobPostingIdOrderByCreatedAtDesc(Long jobPostingId);

    List<JobApplication> findByApplicantEmail(String email);

    long countByJobPostingId(Long jobPostingId);

    long countByJobPostingIdAndStatus(Long jobPostingId, String status);

    boolean existsByJobPostingIdAndApplicantEmail(Long jobPostingId, String email);

    boolean existsByJobPostingIdAndApplicantPhone(Long jobPostingId, String phone);
}
