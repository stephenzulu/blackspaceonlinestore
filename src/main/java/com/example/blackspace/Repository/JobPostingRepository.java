package com.example.blackspace.Repository;

import com.example.blackspace.Model.Jobs.JobPosting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    List<JobPosting> findAllByOrderByCreatedAtDesc();

    List<JobPosting> findByStatus(String status);

    List<JobPosting> findByStatusOrderByCreatedAtDesc(String status);

    long countByPostedBy(String username);

    @Query("SELECT j FROM JobPosting j WHERE " +
           "LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(j.description) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<JobPosting> searchByTitleOrDescription(@Param("q") String query);
}
