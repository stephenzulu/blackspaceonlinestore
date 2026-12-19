package com.example.blackspace.Controller;

import com.example.blackspace.Model.FriendRequest;
import com.example.blackspace.Model.Products.Productstock;
import com.example.blackspace.Model.Reel;
import com.example.blackspace.Model.Stores.Store;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.Productstock.ProductstockService;
import com.example.blackspace.Service.Reel.ReelService;
import com.example.blackspace.Service.Store.StoreService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

@Controller
public class UsersPageController {

    private final UserService userService;
    private final StoreService storeService;
    private final ProductstockService productstockService;
    private final ReelService reelService;
    private final FriendRequestService friendRequestService;

    public UsersPageController(UserService userService, StoreService storeService,
                               ProductstockService productstockService, ReelService reelService,
                               FriendRequestService friendRequestService) {
        this.userService = userService;
        this.storeService = storeService;
        this.productstockService = productstockService;
        this.reelService = reelService;
        this.friendRequestService = friendRequestService;
    }

    @GetMapping("/users")
    public String listUsers(Model model) {
        List<User> users = userService.getAllUsers();
        model.addAttribute("users", users);
        return "social/users";
    }

    @GetMapping("/users/{username}")
    public String viewProfile(@PathVariable String username, Model model, HttpSession session) {
        User profileUser = userService.findByUsername(username);
        if (profileUser == null) {
            return "redirect:/users";
        }

        model.addAttribute("profileUser", profileUser);

        // Store
        Store store = storeService.getStoreByUsername(username);
        model.addAttribute("store", store);

        // Products
        List<Productstock> products = productstockService.getProductsByUsername(username);
        model.addAttribute("products", products);

        // Reels
        List<Reel> reels = reelService.getReelsByUsername(username);
        model.addAttribute("reels", reels);

        // Friend stats
        long friendCount = friendRequestService.countFriends(username);
        model.addAttribute("friendCount", friendCount);
        model.addAttribute("reelCount", reels.size());
        model.addAttribute("productCount", products.size());

        // Friends list
        List<String> friendUsernames = friendRequestService.getFriendUsernames(username);
        List<User> friends = friendUsernames.stream()
                .map(userService::findByUsername)
                .filter(u -> u != null)
                .toList();
        model.addAttribute("friends", friends);

        // Friendship status for logged-in viewer
        String loggedInUsername = (String) session.getAttribute("LOGGED_IN_USERNAME");
        if (loggedInUsername != null && !loggedInUsername.equals(username)) {
            Optional<FriendRequest> request = friendRequestService.getRequestBetween(loggedInUsername, username);
            if (request.isPresent()) {
                model.addAttribute("friendshipStatus", request.get().getStatus());
                model.addAttribute("friendRequestId", request.get().getId());
                // Check if the logged-in user is the receiver (can accept)
                model.addAttribute("isReceiver", request.get().getReceiverUsername().equals(loggedInUsername));
            } else {
                model.addAttribute("friendshipStatus", "NONE");
            }
            model.addAttribute("isOwnProfile", false);
        } else if (loggedInUsername != null) {
            model.addAttribute("isOwnProfile", true);
            model.addAttribute("friendshipStatus", "SELF");
        } else {
            model.addAttribute("isOwnProfile", false);
            model.addAttribute("friendshipStatus", "NOT_LOGGED_IN");
        }

        return "social/profile";
    }
}
