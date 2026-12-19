package com.example.blackspace.Repository.user;

import com.example.blackspace.Model.FriendRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {

    List<FriendRequest> findByReceiverUsernameAndStatus(String receiverUsername, String status);

    List<FriendRequest> findBySenderUsernameAndStatus(String senderUsername, String status);

    @Query("SELECT fr FROM FriendRequest fr WHERE " +
           "((fr.senderUsername = :user1 AND fr.receiverUsername = :user2) OR " +
           "(fr.senderUsername = :user2 AND fr.receiverUsername = :user1))")
    Optional<FriendRequest> findBetweenUsers(@Param("user1") String user1, @Param("user2") String user2);

    @Query("SELECT fr FROM FriendRequest fr WHERE " +
           "(fr.senderUsername = :username OR fr.receiverUsername = :username) " +
           "AND fr.status = 'ACCEPTED'")
    List<FriendRequest> findAcceptedFriendships(@Param("username") String username);

    @Query("SELECT COUNT(fr) FROM FriendRequest fr WHERE " +
           "(fr.senderUsername = :username OR fr.receiverUsername = :username) " +
           "AND fr.status = 'ACCEPTED'")
    long countFriends(@Param("username") String username);

    long countByReceiverUsernameAndStatus(String receiverUsername, String status);
}
