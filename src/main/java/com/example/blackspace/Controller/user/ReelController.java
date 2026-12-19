package com.example.blackspace.Controller.user;

import com.example.blackspace.Config.FileUploadUtil;
import com.example.blackspace.Model.Reel;
import com.example.blackspace.Service.Reel.ReelService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Controller
public class ReelController {

    private final ReelService reelService;

    public ReelController(ReelService reelService) {
        this.reelService = reelService;
    }

    @GetMapping("/account/reels")
    public String myReels(Model model, HttpSession session) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");
        List<Reel> reels = reelService.getReelsByUsername(username);
        model.addAttribute("reels", reels);
        return "users/reels";
    }

    @PostMapping("/account/reels/save")
    public String saveReel(@RequestParam("video") MultipartFile video,
                           @RequestParam("title") String title,
                           @RequestParam(value = "description", required = false) String description,
                           HttpSession session, RedirectAttributes redirectAttributes) {

        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        if (video == null || video.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Please select a video file.");
            return "redirect:/account/reels";
        }

        try {
            FileUploadUtil.validateVideo(video);

            String originalFilename = video.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String filename = FileUploadUtil.sanitizeFilename(originalFilename, extension);

            Path uploadDir = Paths.get("uploads/reels");
            Files.createDirectories(uploadDir);
            Path filePath = uploadDir.resolve(filename);
            video.transferTo(filePath.toFile());

            Reel reel = new Reel();
            reel.setTitle(title);
            reel.setDescription(description);
            reel.setVideourl("reels/" + filename);
            reel.setUsername(username);
            reelService.saveReel(reel);

            redirectAttributes.addFlashAttribute("success", "Reel uploaded successfully!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("error", "Failed to upload video. Please try again.");
        }

        return "redirect:/account/reels";
    }

    @PostMapping("/account/reels/delete/{id}")
    public String deleteReel(@PathVariable Long id, HttpSession session, RedirectAttributes redirectAttributes) {
        String username = (String) session.getAttribute("LOGGED_IN_USERNAME");

        Reel reel = reelService.getReelById(id).orElse(null);
        if (reel != null && reel.getUsername().equals(username)) {
            // Delete the video file
            try {
                Path videoPath = Paths.get("uploads/" + reel.getVideourl());
                Files.deleteIfExists(videoPath);
            } catch (IOException ignored) {
            }
            reelService.deleteReel(id);
            redirectAttributes.addFlashAttribute("success", "Reel deleted successfully.");
        } else {
            redirectAttributes.addFlashAttribute("error", "Reel not found or access denied.");
        }

        return "redirect:/account/reels";
    }
}
