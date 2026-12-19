package com.example.blackspace.Controller.user;

import com.example.blackspace.Model.FriendRequest;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class FriendRequestController {

    private final FriendRequestService friendRequestService;
    private final UserService userService;

    public FriendRequestController(FriendRequestService friendRequestService, UserService userService) {
        this.friendRequestService = friendRequestService;
        this.userService = userService;
    }

    @PostMapping("/account/friends/request/{username}")
    public String sendFriendRequest(@PathVariable String username, HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        String senderUsername = (String) session.getAttribute("LOGGED_IN_USERNAME");

        if (senderUsername.equals(username)) {
            redirectAttributes.addFlashAttribute("error", "You cannot send a friend request to yourself.");
            return "redirect:/users/" + username;
        }

        try {
            friendRequestService.sendRequest(senderUsername, username);
            redirectAttributes.addFlashAttribute("success", "Friend request sent!");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/users/" + username;
    }

    @PostMapping("/account/friends/accept/{id}")
    public String acceptRequest(@PathVariable Long id, HttpSession session,
                                RedirectAttributes redirectAttributes) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        try {
            // Verify the request exists and belongs to this user before accepting
            FriendRequest fr = friendRequestService.acceptRequest(id);
            if (!fr.getReceiverUsername().equals(username)) {
                // Revert — user is not the receiver
                friendRequestService.rejectRequest(id);
                redirectAttributes.addFlashAttribute("error", "Access denied.");
                return "redirect:/account/friends";
            }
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
            FriendRequest fr = friendRequestService.rejectRequest(id);
            if (!fr.getReceiverUsername().equals(username)) {
                redirectAttributes.addFlashAttribute("error", "Access denied.");
                return "redirect:/account/friends";
            }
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
}
