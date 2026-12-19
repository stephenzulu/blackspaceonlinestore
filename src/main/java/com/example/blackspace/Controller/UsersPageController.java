package com.example.blackspace.Controller;

import com.example.blackspace.Config.ProfileUrlUtil;
import com.example.blackspace.Model.FriendRequest;
import com.example.blackspace.Model.Products.Productstock;
import com.example.blackspace.Model.Stores.Store;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.Productstock.ProductstockService;
import com.example.blackspace.Service.Store.StoreService;
import com.example.blackspace.Service.User.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Optional;

@Controller
public class UsersPageController {

    private static final int PRODUCTS_PER_PAGE = 4;

    private final UserService userService;
    private final StoreService storeService;
    private final ProductstockService productstockService;
    private final FriendRequestService friendRequestService;

    public UsersPageController(UserService userService, StoreService storeService,
                               ProductstockService productstockService,
                               FriendRequestService friendRequestService) {
        this.userService = userService;
        this.storeService = storeService;
        this.productstockService = productstockService;
        this.friendRequestService = friendRequestService;
    }

    private static final int USERS_PER_PAGE = 12;

    @GetMapping("/users")
    public String usersRedirect() { return "redirect:/community"; }

    @GetMapping("/community")
    public String listUsers(@RequestParam(defaultValue = "0") int page, Model model) {
        List<User> allUsers = userService.getRecentUsers(Integer.MAX_VALUE).stream()
                .filter(u -> !"ADMIN".equalsIgnoreCase(u.getRole()))
                .toList();
        int totalUsers = allUsers.size();
        int totalPages = (int) Math.ceil((double) totalUsers / USERS_PER_PAGE);
        if (page < 0) page = 0;
        if (page >= totalPages && totalPages > 0) page = totalPages - 1;

        int from = page * USERS_PER_PAGE;
        int to = Math.min(from + USERS_PER_PAGE, totalUsers);
        List<User> users = allUsers.subList(from, to);

        model.addAttribute("users", users);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        return "social/users";
    }

    @GetMapping("/community/{encodedUsername}")
    public String viewProfile(@PathVariable String encodedUsername,
                              @RequestParam(defaultValue = "0") int page,
                              Model model, HttpSession session) {
        String username = ProfileUrlUtil.decode(encodedUsername);
        User profileUser = userService.findByUsername(username);
        if (profileUser == null || username.isEmpty()) {
            return "redirect:/community";
        }

        model.addAttribute("profileUser", profileUser);

        // Store
        Store store = storeService.getStoreByUsername(username);
        model.addAttribute("store", store);

        // Products with pagination
        List<Productstock> allProducts = productstockService.getProductsByUsername(username);
        int totalProducts = allProducts.size();
        int totalPages = (int) Math.ceil((double) totalProducts / PRODUCTS_PER_PAGE);
        if (page < 0) page = 0;
        if (page >= totalPages && totalPages > 0) page = totalPages - 1;

        int fromIndex = page * PRODUCTS_PER_PAGE;
        int toIndex = Math.min(fromIndex + PRODUCTS_PER_PAGE, totalProducts);
        List<Productstock> products = allProducts.subList(fromIndex, toIndex);

        model.addAttribute("products", products);
        model.addAttribute("productCount", totalProducts);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);

        // Friend stats
        long friendCount = friendRequestService.countFriends(username);
        model.addAttribute("friendCount", friendCount);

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
