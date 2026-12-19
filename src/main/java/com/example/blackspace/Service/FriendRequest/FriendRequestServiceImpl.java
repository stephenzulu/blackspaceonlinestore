package com.example.blackspace.Service.FriendRequest;

import com.example.blackspace.Model.FriendRequest;
import com.example.blackspace.Repository.user.FriendRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class FriendRequestServiceImpl implements FriendRequestService {

    private final FriendRequestRepository friendRequestRepository;

    public FriendRequestServiceImpl(FriendRequestRepository friendRequestRepository) {
        this.friendRequestRepository = friendRequestRepository;
    }

    @Override
    @Transactional
    public FriendRequest sendRequest(String senderUsername, String receiverUsername) {
        Optional<FriendRequest> existing = friendRequestRepository.findBetweenUsers(senderUsername, receiverUsername);
        if (existing.isPresent()) {
            throw new IllegalStateException("Friend request already exists between these users");
        }
        FriendRequest request = new FriendRequest();
        request.setSenderUsername(senderUsername);
        request.setReceiverUsername(receiverUsername);
        request.setStatus("PENDING");
        return friendRequestRepository.save(request);
    }

    @Override
    @Transactional
    public FriendRequest acceptRequest(Long requestId) {
        FriendRequest request = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));
        request.setStatus("ACCEPTED");
        return friendRequestRepository.save(request);
    }

    @Override
    @Transactional
    public FriendRequest rejectRequest(Long requestId) {
        FriendRequest request = friendRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));
        request.setStatus("REJECTED");
        return friendRequestRepository.save(request);
    }

    @Override
    public List<FriendRequest> getPendingRequestsForUser(String username) {
        return friendRequestRepository.findByReceiverUsernameAndStatus(username, "PENDING");
    }

    @Override
    public List<FriendRequest> getSentPendingRequests(String username) {
        return friendRequestRepository.findBySenderUsernameAndStatus(username, "PENDING");
    }

    @Override
    public List<FriendRequest> getFriendships(String username) {
        return friendRequestRepository.findAcceptedFriendships(username);
    }

    @Override
    public List<String> getFriendUsernames(String username) {
        List<FriendRequest> friendships = getFriendships(username);
        List<String> friends = new ArrayList<>();
        for (FriendRequest fr : friendships) {
            if (fr.getSenderUsername().equals(username)) {
                friends.add(fr.getReceiverUsername());
            } else {
                friends.add(fr.getSenderUsername());
            }
        }
        return friends;
    }

    @Override
    public Optional<FriendRequest> getRequestBetween(String user1, String user2) {
        return friendRequestRepository.findBetweenUsers(user1, user2);
    }

    @Override
    public long countFriends(String username) {
        return friendRequestRepository.countFriends(username);
    }

    @Override
    public long countPendingRequests(String username) {
        return friendRequestRepository.countByReceiverUsernameAndStatus(username, "PENDING");
    }

    @Override
    public boolean areFriends(String user1, String user2) {
        Optional<FriendRequest> req = friendRequestRepository.findBetweenUsers(user1, user2);
        return req.isPresent() && "ACCEPTED".equals(req.get().getStatus());
    }
}
