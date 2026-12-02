package com.smartbilling.controller;

import com.smartbilling.model.User;
import com.smartbilling.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthController login validation, session rotation,
 * database failure handling, and logout behavior.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private HttpSession oldSession;

    @Mock
    private HttpSession newSession;

    @InjectMocks
    private AuthController authController;

    @Test
    @DisplayName("GET /auth/login should render login view without creating session for guests")
    void testShowLoginPageGuest() {
        when(request.getSession(false)).thenReturn(null);

        String view = authController.showLoginPage(request, response);

        assertEquals("login", view);
        verify(request, never()).getSession(true);
    }

    @Test
    @DisplayName("GET /auth/login should redirect authenticated admin to dashboard")
    void testShowLoginPageAlreadyAuthenticated() {
        User admin = new User(1, "admin", null, "ADMIN", null);
        when(request.getSession(false)).thenReturn(oldSession);
        when(oldSession.getAttribute("loggedInUser")).thenReturn(admin);

        String view = authController.showLoginPage(request, response);

        assertEquals("redirect:/dashboard", view);
    }

    @Test
    @DisplayName("POST /auth/login should return validation error when input validation fails")
    void testProcessLoginValidationError() {
        Model model = new ConcurrentModel();
        when(authService.validateLoginInput("ab", "123"))
                .thenReturn("Username must be 3-50 characters and contain only letters, numbers, dots, underscores, or hyphens");

        String view = authController.processLogin("ab", "123", request, response, model);

        assertEquals("login", view);
        assertNotNull(model.getAttribute("error"));
        assertEquals("ab", model.getAttribute("username"));
        verify(authService, never()).authenticate(anyString(), anyString());
    }

    @Test
    @DisplayName("POST /auth/login should rotate session and redirect to dashboard on valid credentials")
    void testProcessLoginSuccessRotatesSession() {
        Model model = new ConcurrentModel();
        User admin = new User(1, "admin", null, "ADMIN", null);
        when(authService.validateLoginInput("admin", "admin123")).thenReturn(null);
        when(authService.authenticate("admin", "admin123")).thenReturn(admin);
        when(request.getSession(false)).thenReturn(oldSession);
        when(request.getSession(true)).thenReturn(newSession);

        String view = authController.processLogin("admin", "admin123", request, response, model);

        assertEquals("redirect:/dashboard", view);
        verify(oldSession).invalidate();
        verify(newSession).setAttribute("loggedInUser", admin);
        verify(newSession).setAttribute("username", "admin");
        verify(newSession).setAttribute("role", "ADMIN");
        verify(newSession).setMaxInactiveInterval(30 * 60);
    }

    @Test
    @DisplayName("POST /auth/login should show friendly error on database connectivity failure")
    void testProcessLoginDatabaseFailure() {
        Model model = new ConcurrentModel();
        when(authService.validateLoginInput("admin", "admin123")).thenReturn(null);
        when(authService.authenticate("admin", "admin123"))
                .thenThrow(new RuntimeException("Connection refused"));

        String view = authController.processLogin("admin", "admin123", request, response, model);

        assertEquals("login", view);
        assertEquals("Unable to connect to the database. Please try again later.", model.getAttribute("error"));
        assertEquals("admin", model.getAttribute("username"));
    }

    @Test
    @DisplayName("Logout should clear attributes, invalidate active session, and redirect to login")
    void testLogoutInvalidatesExistingSession() {
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        when(request.getSession(false)).thenReturn(oldSession);

        String view = authController.logout(request, response, redirectAttributes);

        assertEquals("redirect:/auth/login", view);
        verify(oldSession).removeAttribute("loggedInUser");
        verify(oldSession).removeAttribute("username");
        verify(oldSession).removeAttribute("role");
        verify(oldSession).removeAttribute("loginTime");
        verify(oldSession).invalidate();
        assertEquals("You have been logged out successfully",
                redirectAttributes.getFlashAttributes().get("message"));
    }

    @Test
    @DisplayName("Logout should succeed gracefully even when no session exists")
    void testLogoutWithoutSession() {
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        when(request.getSession(false)).thenReturn(null);

        String view = authController.logout(request, response, redirectAttributes);

        assertEquals("redirect:/auth/login", view);
        verify(request, never()).getSession(true);
    }
}
