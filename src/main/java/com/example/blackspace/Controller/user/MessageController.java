package com.example.blackspace.Controller.user;

import com.example.blackspace.Config.ProfileUrlUtil;
import com.example.blackspace.Model.DirectMessage;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.Message.MessageService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class MessageController {

    private final MessageService messageService;
    private final FriendRequestService friendRequestService;
    private final UserService userService;

    public MessageController(MessageService messageService, FriendRequestService friendRequestService,
                             UserService userService) {
        this.messageService = messageService;
        this.friendRequestService = friendRequestService;
        this.userService = userService;
    }

    @GetMapping("/account/messages/{username}")
    public String viewConversation(@PathVariable String username, Model model, HttpSession session) {
        String loggedInUsername = (String) session.getAttribute("LOGGED_IN_USERNAME");

        if (!friendRequestService.areFriends(loggedInUsername, username)) {
            return "redirect:/community/" + ProfileUrlUtil.encode(username);
        }

        User chatUser = userService.findByUsername(username);
        if (chatUser == null) {
            return "redirect:/account/friends";
        }

        User currentUser = userService.findByUsername(loggedInUsername);
        List<DirectMessage> messages = messageService.getConversation(loggedInUsername, username);

        model.addAttribute("chatUser", chatUser);
        model.addAttribute("user", currentUser);
        model.addAttribute("messages", messages);
        model.addAttribute("loggedInUsername", loggedInUsername);

        return "users/chat";
    }

    @PostMapping("/account/messages/send")
    public String sendMessage(@RequestParam String receiverUsername,
                              @RequestParam String content,
                              HttpSession session, RedirectAttributes redirectAttributes) {
        String senderUsername = (String) session.getAttribute("LOGGED_IN_USERNAME");

        if (!friendRequestService.areFriends(senderUsername, receiverUsername)) {
            redirectAttributes.addFlashAttribute("error", "You can only message friends.");
            return "redirect:/community/" + ProfileUrlUtil.encode(receiverUsername);
        }

        if (content != null && !content.trim().isEmpty()) {
            String safeContent = content.trim();
            if (safeContent.length() > 2000) safeContent = safeContent.substring(0, 2000);
            messageService.sendMessage(senderUsername, receiverUsername, safeContent);
        }

        return "redirect:/account/messages/" + receiverUsername;
    }
}
