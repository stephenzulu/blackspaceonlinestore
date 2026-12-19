package com.example.blackspace.Service.Message;

import com.example.blackspace.Model.DirectMessage;
import com.example.blackspace.Repository.user.DirectMessageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MessageServiceImpl implements MessageService {

    private final DirectMessageRepository messageRepository;

    public MessageServiceImpl(DirectMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @Override
    @Transactional
    public DirectMessage sendMessage(String senderUsername, String receiverUsername, String content) {
        DirectMessage message = new DirectMessage();
        message.setSenderUsername(senderUsername);
        message.setReceiverUsername(receiverUsername);
        message.setContent(content);
        return messageRepository.save(message);
    }

    @Override
    public List<DirectMessage> getConversation(String user1, String user2) {
        return messageRepository.findConversation(user1, user2);
    }

    @Override
    public long countUnreadMessages(String username) {
        return messageRepository.countByReceiverUsernameAndIsRead(username, false);
    }
}
