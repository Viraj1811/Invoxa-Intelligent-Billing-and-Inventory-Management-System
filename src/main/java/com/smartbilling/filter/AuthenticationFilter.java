package com.smartbilling.filter;

import com.smartbilling.model.User;
import com.smartbilling.service.AuthService;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Locale;

/**
 * Authentication filter that protects all application routes except explicit
 * public endpoints (login, logout, support, static asset folders, and error pages).
 * Enforces valid ADMIN session state, prevents path/suffix bypasses, and sets
 * no-cache headers on protected responses.
 */
public class AuthenticationFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // No initialization needed
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = normalizePath(httpRequest);
        if (path == null) {
            httpResponse.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request path");
            return;
        }

        // Allow access to explicit public endpoints and static resource directories
        if (isPublicResource(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Check for a valid authenticated ADMIN session
        HttpSession session = httpRequest.getSession(false);
        if (isAuthorizedSession(session)) {
            // Prevent browsers from caching protected pages after logout
            httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            httpResponse.setHeader("Pragma", "no-cache");
            httpResponse.setDateHeader("Expires", 0);
            chain.doFilter(request, response);
            return;
        }

        // Invalidate malformed or unauthorized sessions before redirecting
        if (session != null) {
            session.invalidate();
        }

        if (isApiOrAjaxRequest(httpRequest, path)) {
            httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            httpResponse.setContentType("application/json;charset=UTF-8");
            httpResponse.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Authentication required\"}");
            return;
        }

        httpResponse.sendRedirect(httpRequest.getContextPath() + "/auth/login");
    }

    /**
     * Normalize request URI relative to context path, stripping matrix params
     * (such as ;jsessionid=...) and rejecting directory traversal attempts.
     */
    String normalizePath(HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        if (requestURI == null) {
            return "";
        }
        String contextPath = request.getContextPath();
        String path = (contextPath != null && !contextPath.isEmpty() && requestURI.startsWith(contextPath))
                ? requestURI.substring(contextPath.length())
                : requestURI;

        int semicolonIdx = path.indexOf(';');
        if (semicolonIdx >= 0) {
            path = path.substring(0, semicolonIdx);
        }

        // Collapse consecutive slashes
        while (path.contains("//")) {
            path = path.replace("//", "/");
        }

        String lower = path.toLowerCase(Locale.ROOT);
        if (path.contains("..") || lower.contains("%2e%2e") || path.contains("\\")) {
            return null;
        }

        return path;
    }

    /**
     * Check if the requested path is an explicit public route or static resource directory.
     */
    boolean isPublicResource(String path) {
        return path.equals("/") ||
                path.isEmpty() ||
                path.equals("/index.jsp") ||
                path.equals("/favicon.ico") ||
                path.equals("/auth") ||
                path.equals("/auth/") ||
                path.equals("/auth/login") ||
                path.equals("/auth/logout") ||
                path.equals("/support") ||
                path.startsWith("/support/") ||
                path.startsWith("/css/") ||
                path.startsWith("/js/") ||
                path.startsWith("/images/") ||
                path.startsWith("/error/");
    }

    private boolean isAuthorizedSession(HttpSession session) {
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

    private boolean isApiOrAjaxRequest(HttpServletRequest request, String path) {
        String requestedWith = request.getHeader("X-Requested-With");
        String accept = request.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(requestedWith)
                || (accept != null && accept.contains("application/json"))
                || path.contains("/api/");
    }

    @Override
    public void destroy() {
        // No cleanup needed
    }
}
