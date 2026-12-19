package com.example.blackspace.Service.FriendRequest;

import com.example.blackspace.Model.FriendRequest;

import java.util.List;
import java.util.Optional;

public interface FriendRequestService {

    FriendRequest sendRequest(String senderUsername, String receiverUsername);

    FriendRequest acceptRequest(Long requestId);

    FriendRequest rejectRequest(Long requestId);

    List<FriendRequest> getPendingRequestsForUser(String username);

    List<FriendRequest> getSentPendingRequests(String username);

    List<FriendRequest> getFriendships(String username);

    List<String> getFriendUsernames(String username);

    Optional<FriendRequest> getRequestBetween(String user1, String user2);

    long countFriends(String username);

    long countPendingRequests(String username);

    boolean areFriends(String user1, String user2);
}
