package com.example.blackspace.Repository;

import com.example.blackspace.Model.Jobs.JobSubscriber;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobSubscriberRepository extends JpaRepository<JobSubscriber, Long> {

    Optional<JobSubscriber> findByEmail(String email);

    List<JobSubscriber> findByActiveTrue();

    Optional<JobSubscriber> findByUnsubscribeToken(String token);

    boolean existsByEmailAndActiveTrue(String email);
}
