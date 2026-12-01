package com.example.blackspace.Service.Jobs;

import com.example.blackspace.Model.Jobs.JobPosting;
import com.example.blackspace.Model.Jobs.JobSubscriber;

import java.util.List;

public interface JobSubscriberService {

    void subscribe(String email);

    void unsubscribe(String token);

    boolean isSubscribed(String email);

    List<JobSubscriber> getActiveSubscribers();

    void notifySubscribers(JobPosting job);
}
