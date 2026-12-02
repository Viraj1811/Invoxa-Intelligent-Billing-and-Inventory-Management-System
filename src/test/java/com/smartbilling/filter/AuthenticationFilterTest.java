package com.smartbilling.filter;

import com.smartbilling.model.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for AuthenticationFilter route protection and session enforcement.
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationFilterTest {

    private AuthenticationFilter filter;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain chain;

    @Mock
    private HttpSession session;

    @BeforeEach
    void setUp() {
        filter = new AuthenticationFilter();
    }

    @Test
    @DisplayName("Should allow public login and static asset paths without session")
    void testAllowsPublicRoutes() throws Exception {
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/auth/login");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendRedirect(anyString());
    }

    @Test
    @DisplayName("Should redirect unauthenticated requests on protected routes to login")
    void testRedirectsUnauthenticatedProtectedRoute() throws Exception {
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/dashboard");
        when(request.getSession(false)).thenReturn(null);

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).sendRedirect("/smart-billing/auth/login");
    }

    @Test
    @DisplayName("Should block suffix bypass attempts like /dashboard/hack.css without session")
    void testBlocksStaticSuffixBypassOnProtectedRoutes() throws Exception {
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/dashboard/hack.css;jsessionid=123");
        when(request.getSession(false)).thenReturn(null);

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).sendRedirect("/smart-billing/auth/login");
    }

    @Test
    @DisplayName("Should reject directory traversal paths with 400 Bad Request")
    void testRejectsPathTraversal() throws Exception {
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/auth/../dashboard");

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request path");
    }

    @Test
    @DisplayName("Should return 401 JSON for unauthenticated API or AJAX requests")
    void testReturns401ForUnauthenticatedApiRequest() throws Exception {
        StringWriter body = new StringWriter();
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/products/api/1");
        when(request.getSession(false)).thenReturn(null);
        when(response.getWriter()).thenReturn(new PrintWriter(body));

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        assertTrue(body.toString().contains("Unauthorized"));
    }

    @Test
    @DisplayName("Should allow authenticated ADMIN user and apply no-cache headers")
    void testAllowsAuthenticatedAdminSession() throws Exception {
        User admin = new User(1, "admin", null, "ADMIN", null);
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/products");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("loggedInUser")).thenReturn(admin);

        filter.doFilter(request, response, chain);

        verify(response).setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        verify(response).setHeader("Pragma", "no-cache");
        verify(chain).doFilter(request, response);
    }

    @Test
    @DisplayName("Should invalidate session and redirect if logged-in user is not ADMIN")
    void testRejectsNonAdminSession() throws Exception {
        User nonAdmin = new User(2, "guest", null, "USER", null);
        when(request.getContextPath()).thenReturn("/smart-billing");
        when(request.getRequestURI()).thenReturn("/smart-billing/dashboard");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("loggedInUser")).thenReturn(nonAdmin);

        filter.doFilter(request, response, chain);

        verify(session).invalidate();
        verify(chain, never()).doFilter(request, response);
        verify(response).sendRedirect("/smart-billing/auth/login");
    }
}
