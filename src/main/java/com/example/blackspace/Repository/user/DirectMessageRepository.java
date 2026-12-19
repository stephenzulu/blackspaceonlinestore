package com.example.blackspace.Repository.user;

import com.example.blackspace.Model.DirectMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

    @Query("SELECT m FROM DirectMessage m WHERE " +
           "((m.senderUsername = :user1 AND m.receiverUsername = :user2) OR " +
           "(m.senderUsername = :user2 AND m.receiverUsername = :user1)) " +
           "ORDER BY m.createdAt ASC")
    List<DirectMessage> findConversation(@Param("user1") String user1, @Param("user2") String user2);

    long countByReceiverUsernameAndIsRead(String receiverUsername, Boolean isRead);
}
