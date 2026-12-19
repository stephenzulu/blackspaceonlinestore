package com.example.blackspace.Service.Message;

import com.example.blackspace.Model.DirectMessage;

import java.util.List;

public interface MessageService {

    DirectMessage sendMessage(String senderUsername, String receiverUsername, String content);

    List<DirectMessage> getConversation(String user1, String user2);

    long countUnreadMessages(String username);
}
