package com.Pharmacy.Carepulse.controller;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;
import com.Pharmacy.Carepulse.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/")
    public String index(HttpSession session) {
        User user = (User) session.getAttribute("currentUser");
        if (user != null) {
            return getDashboardRedirect(user.getRole());
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session, @RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "message", required = false) String message, Model model) {
        User user = (User) session.getAttribute("currentUser");
        if (user != null) {
            return getDashboardRedirect(user.getRole());
        }
        if (error != null) {
            model.addAttribute("error", error);
        }
        if (message != null) {
            model.addAttribute("message", message);
        }
        return "login";
    }

    @PostMapping("/login")
    public String loginProcess(@RequestParam("username") String username,
                               @RequestParam("password") String password,
                               HttpSession session, Model model) {
        User user = userService.authenticate(username, password);
        if (user != null) {
            session.setAttribute("currentUser", user);
            session.setAttribute("currentRole", user.getRole().name());
            return getDashboardRedirect(user.getRole());
        }
        model.addAttribute("error", "Invalid username, password, or inactive account.");
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(HttpSession session, Model model) {
        User user = (User) session.getAttribute("currentUser");
        if (user != null) {
            return getDashboardRedirect(user.getRole());
        }
        model.addAttribute("roles", Role.values());
        return "register";
    }

    @PostMapping("/register")
    public String registerProcess(@RequestParam("username") String username,
                                   @RequestParam("email") String email,
                                   @RequestParam("role") String roleStr,
                                   @RequestParam("password") String password,
                                   @RequestParam("confirmPassword") String confirmPassword,
                                   @RequestParam(value = "profilePic", required = false) org.springframework.web.multipart.MultipartFile profilePic,
                                   Model model) {
        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Passwords do not match!");
            model.addAttribute("roles", Role.values());
            return "register";
        }
        if (userService.getUserByUsername(username).isPresent()) {
            model.addAttribute("error", "Username already exists!");
            model.addAttribute("roles", Role.values());
            return "register";
        }

        try {
            User newUser = new User();
            newUser.setUsername(username);
            newUser.setEmail(email);
            newUser.setFullName(username); // default fullname to username
            newUser.setRole(Role.valueOf(roleStr));
            newUser.setPassword(password);
            newUser.setPhone("9999999999"); // placeholder phone
            newUser.setActive(true);

            userService.saveUser(newUser);

            // Handle Profile Picture upload without changing the User entity schema
            if (profilePic != null && !profilePic.isEmpty()) {
                // Ensure target directory folders exist
                java.io.File folder = new java.io.File("src/main/resources/static/images/profiles");
                if (!folder.exists()) {
                    folder.mkdirs();
                }
                java.io.File targetFolder = new java.io.File("target/classes/static/images/profiles");
                if (!targetFolder.exists()) {
                    targetFolder.mkdirs();
                }

                // Save as username.png
                String filename = username + ".png";
                java.nio.file.Path path = java.nio.file.Paths.get("src/main/resources/static/images/profiles/" + filename);
                java.nio.file.Files.write(path, profilePic.getBytes());

                java.nio.file.Path targetPath = java.nio.file.Paths.get("target/classes/static/images/profiles/" + filename);
                java.nio.file.Files.write(targetPath, profilePic.getBytes());
            }

            return "redirect:/login?message=Account registered successfully. Please sign in.";
        } catch (Exception e) {
            model.addAttribute("error", "Registration failed: " + e.getMessage());
            model.addAttribute("roles", Role.values());
            return "register";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?message=Logged out successfully";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(HttpSession session, Model model) {
        User currentUser = (User) session.getAttribute("currentUser");
        model.addAttribute("user", currentUser);
        return "change-password";
    }

    @PostMapping("/change-password")
    public String changePasswordProcess(@RequestParam("oldPassword") String oldPassword,
                                        @RequestParam("newPassword") String newPassword,
                                        @RequestParam("confirmPassword") String confirmPassword,
                                        HttpSession session, Model model) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (!newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "New passwords do not match!");
            return "change-password";
        }
        if (newPassword.length() < 6) {
            model.addAttribute("error", "New password must be at least 6 characters long!");
            return "change-password";
        }
        boolean success = userService.changePassword(currentUser.getId(), oldPassword, newPassword);
        if (success) {
            model.addAttribute("success", "Password changed successfully!");
        } else {
            model.addAttribute("error", "Incorrect current password!");
        }
        return "change-password";
    }

    @PostMapping("/profile/update-picture")
    public String updateProfilePicture(@RequestParam("profilePic") org.springframework.web.multipart.MultipartFile profilePic,
                                       HttpSession session,
                                       org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            return "redirect:/login";
        }

        if (profilePic != null && !profilePic.isEmpty()) {
            try {
                // Ensure directories exist
                java.io.File folder = new java.io.File("src/main/resources/static/images/profiles");
                if (!folder.exists()) {
                    folder.mkdirs();
                }
                java.io.File targetFolder = new java.io.File("target/classes/static/images/profiles");
                if (!targetFolder.exists()) {
                    targetFolder.mkdirs();
                }

                String filename = currentUser.getUsername() + ".png";
                
                // Write to src path
                java.nio.file.Path path = java.nio.file.Paths.get("src/main/resources/static/images/profiles/" + filename);
                java.nio.file.Files.write(path, profilePic.getBytes());
                
                // Write to target path
                java.nio.file.Path targetPath = java.nio.file.Paths.get("target/classes/static/images/profiles/" + filename);
                java.nio.file.Files.write(targetPath, profilePic.getBytes());
                
                redirectAttributes.addFlashAttribute("success", "Profile picture updated successfully!");
            } catch (Exception e) {
                redirectAttributes.addFlashAttribute("error", "Failed to update profile picture: " + e.getMessage());
            }
        } else {
            redirectAttributes.addFlashAttribute("error", "Please select a valid image file to upload.");
        }
        return "redirect:/change-password";
    }

    @PostMapping("/profile/delete-picture")
    public String deleteProfilePicture(HttpSession session, org.springframework.web.servlet.mvc.support.RedirectAttributes redirectAttributes) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            return "redirect:/login";
        }

        try {
            String filename = currentUser.getUsername() + ".png";
            
            // Delete from src directory
            java.nio.file.Path path = java.nio.file.Paths.get("src/main/resources/static/images/profiles/" + filename);
            java.nio.file.Files.deleteIfExists(path);
            
            // Delete from target class directory
            java.nio.file.Path targetPath = java.nio.file.Paths.get("target/classes/static/images/profiles/" + filename);
            java.nio.file.Files.deleteIfExists(targetPath);
            
            redirectAttributes.addFlashAttribute("success", "Profile picture removed successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Failed to remove profile picture: " + e.getMessage());
        }
        return "redirect:/change-password";
    }

    private String getDashboardRedirect(Role role) {
        switch (role) {
            case ADMIN:
                return "redirect:/admin/dashboard";
            case PHARMACIST:
                return "redirect:/pharmacist/dashboard";
            case STOCK_MANAGER:
                return "redirect:/stock/dashboard";
            default:
                return "redirect:/login";
        }
    }
}
