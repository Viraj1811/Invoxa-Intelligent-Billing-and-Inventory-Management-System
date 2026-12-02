package com.smartbilling.controller;

import com.smartbilling.model.User;
import com.smartbilling.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller for authentication operations.
 * Handles login validation, session fixation protection, logout, and database error feedback.
 */
@Controller
@RequestMapping("/auth")
public class AuthController {

    private static final Logger LOGGER = Logger.getLogger(AuthController.class.getName());
    private static final int SESSION_TIMEOUT_SECONDS = 30 * 60;

    @Autowired
    private AuthService authService;

    /**
     * Display the login page.
     * If already logged in with a valid admin session, redirect to dashboard.
     */
    @GetMapping("/login")
    public String showLoginPage(HttpServletRequest request, HttpServletResponse response) {
        applyNoCacheHeaders(response);
        HttpSession existingSession = request.getSession(false);
        if (isAuthenticatedSession(existingSession)) {
            return "redirect:/dashboard";
        }
        return "login";
    }

    /**
     * Process login form submission with server-side validation,
     * session rotation, and graceful database failure handling.
     */
    @PostMapping("/login")
    public String processLogin(@RequestParam(required = false) String username,
                               @RequestParam(required = false) String password,
                               HttpServletRequest request,
                               HttpServletResponse response,
                               Model model) {
        applyNoCacheHeaders(response);
        String trimmedUsername = username != null ? username.trim() : "";

        String validationError = authService.validateLoginInput(username, password);
        if (validationError != null) {
            model.addAttribute("error", validationError);
            model.addAttribute("username", trimmedUsername);
            return "login";
        }

        User user;
        try {
            user = authService.authenticate(trimmedUsername, password);
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Authentication failed due to a database or system error", e);
            model.addAttribute("error", "Unable to connect to the database. Please try again later.");
            model.addAttribute("username", trimmedUsername);
            return "login";
        }

        if (user != null) {
            // Rotate session to prevent session fixation attacks
            HttpSession oldSession = request.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }

            HttpSession newSession = request.getSession(true);
            newSession.setAttribute("loggedInUser", user);
            newSession.setAttribute("username", user.getUsername());
            newSession.setAttribute("role", user.getRole());
            newSession.setAttribute("loginTime", System.currentTimeMillis());
            newSession.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);

            return "redirect:/dashboard";
        }

        model.addAttribute("error", "Invalid username or password");
        model.addAttribute("username", trimmedUsername);
        return "login";
    }

    /**
     * Logout and invalidate any active session.
     */
    @RequestMapping(value = "/logout")
    public String logout(HttpServletRequest request,
                         HttpServletResponse response,
                         RedirectAttributes redirectAttributes) {
        applyNoCacheHeaders(response);
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute("loggedInUser");
            session.removeAttribute("username");
            session.removeAttribute("role");
            session.removeAttribute("loginTime");
            session.invalidate();
        }
        redirectAttributes.addFlashAttribute("message", "You have been logged out successfully");
        return "redirect:/auth/login";
    }

    /**
     * Root URL handler — redirect to login or dashboard.
     */
    @GetMapping("")
    public String root(HttpServletRequest request) {
        HttpSession existingSession = request.getSession(false);
        if (isAuthenticatedSession(existingSession)) {
            return "redirect:/dashboard";
        }
        return "redirect:/auth/login";
    }

    private boolean isAuthenticatedSession(HttpSession session) {
        if (session == null) {
            return false;
        }
        Object attr = session.getAttribute("loggedInUser");
        if (!(attr instanceof User)) {
            return false;
        }
        User user = (User) attr;
        return user.getUsername() != null
                && !user.getUsername().trim().isEmpty()
                && AuthService.ADMIN_ROLE.equalsIgnoreCase(user.getRole());
    }

    private void applyNoCacheHeaders(HttpServletResponse response) {
        if (response != null) {
            response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            response.setHeader("Pragma", "no-cache");
            response.setDateHeader("Expires", 0);
        }
    }
}
