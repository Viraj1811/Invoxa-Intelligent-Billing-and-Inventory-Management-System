package com.smartbilling.service;

import com.smartbilling.dao.UserDAO;
import com.smartbilling.model.User;
import com.smartbilling.util.PasswordUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthService.
 * Covers admin authentication, BCrypt & legacy password verification,
 * input validation, credential sanitization, and admin registration.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserDAO userDAO;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Should authenticate valid legacy credentials and clear password from returned user")
    void testValidAuthentication() {
        User user = new User();
        user.setId(1);
        user.setUsername("admin");
        user.setPassword("admin123");
        user.setRole("ADMIN");

        when(userDAO.findByUsername("admin")).thenReturn(user);

        User result = authService.authenticate("admin", "admin123");

        assertNotNull(result);
        assertEquals("admin", result.getUsername());
        assertEquals("ADMIN", result.getRole());
        assertNull(result.getPassword(), "Authenticated user returned to session must not retain password");
        verify(userDAO, times(1)).findByUsername("admin");
    }

    @Test
    @DisplayName("Should authenticate BCrypt-hashed admin user and trim username")
    void testValidBCryptAuthentication() {
        User user = new User();
        user.setId(2);
        user.setUsername("admin_user");
        user.setPassword(PasswordUtil.hashPassword("SecurePass123"));
        user.setRole("ADMIN");

        when(userDAO.findByUsername("admin_user")).thenReturn(user);

        User result = authService.authenticate("  admin_user  ", "SecurePass123");

        assertNotNull(result);
        assertEquals(2, result.getId());
        assertEquals("admin_user", result.getUsername());
        assertNull(result.getPassword());
    }

    @Test
    @DisplayName("Should reject non-ADMIN role even when password matches")
    void testRejectNonAdminRole() {
        User user = new User();
        user.setId(3);
        user.setUsername("staff1");
        user.setPassword(PasswordUtil.hashPassword("staffPass123"));
        user.setRole("STAFF");

        when(userDAO.findByUsername("staff1")).thenReturn(user);

        User result = authService.authenticate("staff1", "staffPass123");
        assertNull(result);
    }

    @Test
    @DisplayName("Should reject wrong password")
    void testWrongPassword() {
        User user = new User();
        user.setUsername("admin");
        user.setPassword("admin123");
        user.setRole("ADMIN");

        when(userDAO.findByUsername("admin")).thenReturn(user);

        User result = authService.authenticate("admin", "wrongpassword");
        assertNull(result);
    }

    @Test
    @DisplayName("Should reject non-existent user")
    void testNonExistentUser() {
        when(userDAO.findByUsername("unknown")).thenReturn(null);

        User result = authService.authenticate("unknown", "password");
        assertNull(result);
    }

    @Test
    @DisplayName("Should reject null username")
    void testNullUsername() {
        User result = authService.authenticate(null, "password");
        assertNull(result);
        verifyNoInteractions(userDAO);
    }

    @Test
    @DisplayName("Should reject empty password")
    void testEmptyPassword() {
        User result = authService.authenticate("admin", "");
        assertNull(result);
        verifyNoInteractions(userDAO);
    }

    @Test
    @DisplayName("Should reject blank username")
    void testBlankUsername() {
        User result = authService.authenticate("   ", "password");
        assertNull(result);
        verifyNoInteractions(userDAO);
    }

    @Test
    @DisplayName("Should reject invalid username characters without hitting DAO")
    void testInvalidUsernameCharacters() {
        assertNotNull(authService.validateLoginInput("admin user!", "password"));
        assertNull(authService.authenticate("admin user!", "password"));
        assertNull(authService.authenticate("ab", "password"));
        verifyNoInteractions(userDAO);
    }

    @Test
    @DisplayName("Should reject short or oversized passwords on login validation")
    void testPasswordLengthValidation() {
        assertNotNull(authService.validateLoginInput("admin", "123"));
        assertNotNull(authService.validateLoginInput("admin", "a".repeat(73)));
        assertNull(authService.validateLoginInput("admin", "admin123"));
    }

    @Test
    @DisplayName("Should register admin user with BCrypt-hashed password")
    void testRegisterUserSuccess() {
        when(userDAO.findByUsername("new_admin")).thenReturn(null);
        when(userDAO.insert(any(User.class))).thenReturn(10);

        int id = authService.registerUser("new_admin", "StrongPass123");

        assertEquals(10, id);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userDAO).insert(captor.capture());
        User saved = captor.getValue();
        assertEquals("new_admin", saved.getUsername());
        assertEquals("ADMIN", saved.getRole());
        assertTrue(PasswordUtil.isBcryptHash(saved.getPassword()));
        assertTrue(PasswordUtil.verifyPassword("StrongPass123", saved.getPassword()));
    }

    @Test
    @DisplayName("Should reject weak password or duplicate username during registration")
    void testRegisterUserValidationAndDuplicate() {
        assertThrows(IllegalArgumentException.class,
                () -> authService.registerUser("new_admin", "short"));

        User existing = new User();
        existing.setUsername("admin");
        when(userDAO.findByUsername("admin")).thenReturn(existing);

        assertThrows(IllegalArgumentException.class,
                () -> authService.registerUser("admin", "StrongPass123"));
        verify(userDAO, never()).insert(any());
    }
}
