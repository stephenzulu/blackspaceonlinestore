package com.example.blackspace.Controller.user;

import com.example.blackspace.Config.ProfileUrlUtil;
import com.example.blackspace.Model.FriendRequest;
import com.example.blackspace.Model.User;
import com.example.blackspace.SMS.EmailService;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class FriendRequestController {

    private static final Logger log = LoggerFactory.getLogger(FriendRequestController.class);

    private final FriendRequestService friendRequestService;
    private final UserService userService;
    private final EmailService emailService;

    public FriendRequestController(FriendRequestService friendRequestService, UserService userService,
                                   EmailService emailService) {
        this.friendRequestService = friendRequestService;
        this.userService = userService;
        this.emailService = emailService;
    }

    @PostMapping("/account/friends/request/{username}")
    public String sendFriendRequest(@PathVariable String username, HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        String senderUsername = (String) session.getAttribute("LOGGED_IN_USERNAME");
        String encodedUsername = ProfileUrlUtil.encode(username);

        if (senderUsername.equals(username)) {
            redirectAttributes.addFlashAttribute("error", "You cannot send a friend request to yourself.");
            return "redirect:/community/" + encodedUsername;
        }

        try {
            friendRequestService.sendRequest(senderUsername, username);
            redirectAttributes.addFlashAttribute("success", "Friend request sent!");

            // Send email notification to receiver
            try {
                User sender = userService.findByUsername(senderUsername);
                User receiver = userService.findByUsername(username);
                if (receiver != null && receiver.getEmail() != null) {
                    String senderName = (sender != null && sender.getFirstName() != null)
                            ? sender.getFirstName() + " " + (sender.getLastName() != null ? sender.getLastName() : "")
                            : senderUsername;
                    String html = buildFriendRequestEmail(senderName, receiver.getFirstName());
                    emailService.sendHtmlEmail(receiver.getEmail(), "New Friend Request from " + senderName, html);
                }
            } catch (Exception e) {
                log.warn("Failed to send friend request email notification", e);
            }
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/community/" + encodedUsername;
    }

    @PostMapping("/account/friends/accept/{id}")
    public String acceptRequest(@PathVariable Long id, HttpSession session,
                                RedirectAttributes redirectAttributes) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        try {
            // Verify ownership BEFORE performing action
            java.util.Optional<FriendRequest> opt = friendRequestService.getRequestBetween(username, "");
            FriendRequest check = friendRequestService.getPendingRequestsForUser(username)
                    .stream().filter(r -> r.getId().equals(id)).findFirst().orElse(null);
            if (check == null) {
                redirectAttributes.addFlashAttribute("error", "Access denied.");
                return "redirect:/account/friends";
            }
            friendRequestService.acceptRequest(id);
            redirectAttributes.addFlashAttribute("success", "Friend request accepted!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Request not found.");
        }

        return "redirect:/account/friends";
    }

    @PostMapping("/account/friends/reject/{id}")
    public String rejectRequest(@PathVariable Long id, HttpSession session,
                                RedirectAttributes redirectAttributes) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        try {
            // Verify ownership BEFORE performing action
            FriendRequest check = friendRequestService.getPendingRequestsForUser(username)
                    .stream().filter(r -> r.getId().equals(id)).findFirst().orElse(null);
            if (check == null) {
                redirectAttributes.addFlashAttribute("error", "Access denied.");
                return "redirect:/account/friends";
            }
            friendRequestService.rejectRequest(id);
            redirectAttributes.addFlashAttribute("success", "Friend request rejected.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", "Request not found.");
        }

        return "redirect:/account/friends";
    }

    @GetMapping("/account/friends")
    public String friendsPage(Model model, HttpSession session) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        // Pending requests received
        List<FriendRequest> pendingRequests = friendRequestService.getPendingRequestsForUser(username);
        model.addAttribute("pendingRequests", pendingRequests);

        // Resolve sender users for display
        List<User> pendingSenders = pendingRequests.stream()
                .map(fr -> userService.findByUsername(fr.getSenderUsername()))
                .filter(u -> u != null)
                .toList();
        model.addAttribute("pendingSenders", pendingSenders);

        // Friends list
        List<String> friendUsernames = friendRequestService.getFriendUsernames(username);
        List<User> friends = friendUsernames.stream()
                .map(userService::findByUsername)
                .filter(u -> u != null)
                .toList();
        model.addAttribute("friends", friends);

        model.addAttribute("friendCount", friends.size());
        model.addAttribute("pendingCount", pendingRequests.size());

        return "users/friends";
    }

    private String buildFriendRequestEmail(String senderName, String receiverFirstName) {
        String greeting = (receiverFirstName != null) ? "Hi " + receiverFirstName + "," : "Hello,";
        return """
            <div style="font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;max-width:500px;margin:0 auto;padding:24px;">
                <div style="text-align:center;margin-bottom:24px;">
                    <div style="display:inline-block;width:56px;height:56px;border-radius:14px;background:linear-gradient(135deg,#00B4D8,#90E0EF);line-height:56px;text-align:center;">
                        <span style="font-size:1.5rem;color:#fff;">&#x1F91D;</span>
                    </div>
                </div>
                <h2 style="text-align:center;color:#0E0E11;margin-bottom:8px;">New Friend Request</h2>
                <p style="text-align:center;color:#8A8A93;font-size:0.9rem;">%s</p>
                <div style="background:#F6F6F4;border-radius:12px;padding:20px;text-align:center;margin:20px 0;">
                    <p style="font-size:1rem;color:#3A3A40;margin:0;">
                        <strong>%s</strong> wants to connect with you on BlackSpace.
                    </p>
                </div>
                <div style="text-align:center;margin:24px 0;">
                    <a href="http://localhost:8090/account/friends" style="display:inline-block;background:#00B4D8;color:#fff;padding:12px 28px;border-radius:10px;text-decoration:none;font-weight:600;font-size:0.9rem;">
                        View Friend Request
                    </a>
                </div>
                <p style="text-align:center;color:#8A8A93;font-size:0.78rem;">
                    You can accept or decline this request from your Friends page.
                </p>
                <hr style="border:none;border-top:1px solid #E7E7EA;margin:24px 0;">
                <p style="text-align:center;color:#8A8A93;font-size:0.72rem;">
                    Sent from BlackSpace &mdash; Connecting buyers with trusted local sellers
                </p>
            </div>
            """.formatted(greeting, senderName);
    }
}
