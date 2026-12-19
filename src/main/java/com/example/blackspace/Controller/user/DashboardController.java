package com.example.blackspace.Controller.user;


import com.example.blackspace.Model.Payment;
import com.example.blackspace.Model.Products.Productstock;
import com.example.blackspace.Model.Stores.Store;
import com.example.blackspace.Model.Subscription;
import com.example.blackspace.Model.User;
import com.example.blackspace.Service.FriendRequest.FriendRequestService;
import com.example.blackspace.Service.PageVisit.PageVisitService;
import com.example.blackspace.Service.Payment.PaymentService;
import com.example.blackspace.Service.Productstock.ProductstockService;
import com.example.blackspace.Service.Reel.ReelService;
import com.example.blackspace.Service.Store.StoreService;
import com.example.blackspace.Service.Subscription.SubscriptionService;
import com.example.blackspace.Service.User.UserService;
import com.example.blackspace.Config.FileUploadUtil;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class DashboardController {
    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final StoreService storeService;
    private final UserService userService;
    private final ProductstockService productstockService;
    private final PaymentService paymentService;
    private final PageVisitService pageVisitService;
    private final SubscriptionService subscriptionService;
    private final ReelService reelService;
    private final FriendRequestService friendRequestService;

    public DashboardController(StoreService storeService, UserService userService,
                               ProductstockService productstockService, PaymentService paymentService,
                               PageVisitService pageVisitService, SubscriptionService subscriptionService,
                               ReelService reelService, FriendRequestService friendRequestService) {
        this.storeService = storeService;
        this.userService = userService;
        this.productstockService = productstockService;
        this.paymentService = paymentService;
        this.pageVisitService = pageVisitService;
        this.subscriptionService = subscriptionService;
        this.reelService = reelService;
        this.friendRequestService = friendRequestService;
    }




    @GetMapping("/help")
    public String help() {
        return "redirect:/about";
    }
        // Display profile by username
    @GetMapping("/admin/dashboard")
    public String profileByUsername(Model model, HttpSession session) {


        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        // Get the user with username "boo1"
        User user = userService.findByUsername(username); // fetch User object
        if (user == null) {
            user = new User();           // create empty User
            user.setFirstName("User Null");  // default value to prevent template errors
        }

        model.addAttribute("user", user);


        // USER ID FIXED AS REQUESTED
       // String username = "1001";


        // Total products (ALL)
        long productCount = productstockService.countAllProducts();
        model.addAttribute("productCount", productCount);

        // Products per category (ALL)
        Map<String, Long> categoryData =
                productstockService.countProductsByCategory();

        model.addAttribute("categoryLabels", categoryData.keySet());
        model.addAttribute("categoryValues", categoryData.values());

        // Page visit data for chart
        model.addAttribute("visitDates", pageVisitService.getVisitDatesLast7Days());
        model.addAttribute("visitCounts", pageVisitService.getVisitCountsLast7Days());

        // Top pages by visits
        Map<String, Long> topPages = pageVisitService.getTopPagesByVisits();
        model.addAttribute("topPages", topPages);

        // Stats for dashboard cards
        long userCount = userService.getAllUsers().size();
        long storeCount = storeService.getAllStores().size();
        model.addAttribute("userCount", userCount);
        model.addAttribute("storeCount", storeCount);

        // Browser & device stats
        Map<String, Long> browserStats = pageVisitService.getBrowserStats();
        Map<String, Long> deviceStats = pageVisitService.getDeviceStats();
        model.addAttribute("browserLabels", browserStats.keySet());
        model.addAttribute("browserValues", browserStats.values());
        model.addAttribute("deviceLabels", deviceStats.keySet());
        model.addAttribute("deviceValues", deviceStats.values());

        // Recent visits log
        model.addAttribute("recentVisits", pageVisitService.getRecentVisits());

        return "admin/managedashboard"; // managedashboard.html
    }


    // Display profile by username
    @GetMapping("/account/dashboard")
    public String Dashboard_user( Model model,HttpSession session) {


        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        Store store = storeService.getStoreByUsername(username);
        model.addAttribute("store", store);


        // Get the user with username "boo1"
        User user = userService.findByUsername(username); // fetch User object
        if (user == null) {
            user = new User();           // create empty User
            user.setFirstName("User Null");  // default value to prevent template errors
        }

        model.addAttribute("user", user);


        // USER ID FIXED AS REQUESTED

        // Total products
        long productCount = productstockService.countByUsername(username);
        model.addAttribute("productuserChart", productCount);

        // Products per category
        Map<String, Long> categoryData =
                productstockService.countProductsByUsername(username);

        model.addAttribute("categoryLabels", categoryData.keySet());
        model.addAttribute("categoryValues", categoryData.values());





        Optional<Payment> paymentOpt = paymentService.getLatestPayment(username);
        boolean subscriptionActive = paymentService.isSubscriptionEnabled(username);

        log.debug("Payment found: {}", paymentOpt.isPresent());
        paymentOpt.ifPresent(p ->
                log.debug("Enabled={}, Type={}", p.getEnabled(), p.getPaymentType())
        );






        model.addAttribute("subscriptionActive", subscriptionActive);
        model.addAttribute("subscription", paymentOpt.orElse(null));
        model.addAttribute("username", username);

        // Product limit check
        boolean productLimitReached = false;
        long usedProducts = 0;
        long maxProducts = 0;

        Payment activePayment = paymentService.getActiveSubscription(username);
        if (activePayment != null && activePayment.getSubscriptionid() != null) {
            try {
                Subscription sub = subscriptionService.getSubscriptionById(
                        Long.valueOf(activePayment.getSubscriptionid()));
                maxProducts = Integer.parseInt(sub.getNumberofproducts());
                LocalDateTime subscriptionStart = activePayment.getCreatedtime();
                List<Productstock> userProducts = productstockService.getProductsByUsername(username);
                usedProducts = userProducts.stream()
                        .filter(p -> p.getCreatedAt() != null)
                        .filter(p -> !p.getCreatedAt().isBefore(subscriptionStart))
                        .count();
                productLimitReached = usedProducts >= maxProducts;
            } catch (Exception ignored) {
            }
        }

        model.addAttribute("productLimitReached", productLimitReached);
        model.addAttribute("usedProducts", usedProducts);
        model.addAttribute("maxProducts", maxProducts);

        // Social module data
        List<User> recentUsers = userService.getAllUsers();
        model.addAttribute("recentUsers", recentUsers);
        model.addAttribute("reelCount", reelService.countByUsername(username));
        model.addAttribute("friendCount", friendRequestService.countFriends(username));
        model.addAttribute("pendingRequests", friendRequestService.countPendingRequests(username));

        return "users/dashboard";
    }

    @PostMapping("/account/profile/update")
    public String updateProfile(@RequestParam(value = "profileImage", required = false) MultipartFile profileImage,
                                @RequestParam(value = "bio", required = false) String bio,
                                @RequestParam(value = "town", required = false) String town,
                                @RequestParam(value = "country", required = false) String country,
                                HttpSession session, RedirectAttributes redirectAttributes) {

        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
        User user = userService.findByUsername(username);
        if (user == null) {
            redirectAttributes.addFlashAttribute("error", "User not found.");
            return "redirect:/account/dashboard";
        }

        // Handle profile picture upload
        if (profileImage != null && !profileImage.isEmpty()) {
            try {
                FileUploadUtil.validateImage(profileImage);
                String originalFilename = profileImage.getOriginalFilename();
                String extension = "";
                if (originalFilename != null && originalFilename.contains(".")) {
                    extension = originalFilename.substring(originalFilename.lastIndexOf("."));
                }
                String filename = FileUploadUtil.sanitizeFilename(originalFilename, extension);

                Path uploadDir = Paths.get("uploads/profiles");
                Files.createDirectories(uploadDir);
                Path filePath = uploadDir.resolve(filename);
                profileImage.transferTo(filePath.toFile());

                user.setProfilePicture(filename);
            } catch (IllegalArgumentException e) {
                redirectAttributes.addFlashAttribute("error", e.getMessage());
                return "redirect:/account/dashboard";
            } catch (IOException e) {
                redirectAttributes.addFlashAttribute("error", "Failed to upload image.");
                return "redirect:/account/dashboard";
            }
        }

        if (bio != null) user.setBio(bio.length() > 500 ? bio.substring(0, 500) : bio);
        if (town != null) user.setTown(town.length() > 100 ? town.substring(0, 100) : town);
        if (country != null) user.setCountry(country.length() > 100 ? country.substring(0, 100) : country);

        userService.saveUser(user);
        redirectAttributes.addFlashAttribute("success", "Profile updated successfully!");
        return "redirect:/account/dashboard";
    }

}

