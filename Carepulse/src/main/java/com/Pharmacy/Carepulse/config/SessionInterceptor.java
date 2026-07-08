package com.Pharmacy.Carepulse.config;

import com.Pharmacy.Carepulse.model.Role;
import com.Pharmacy.Carepulse.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SessionInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();

        // Allow public pages and resources
        if (path.equals("/login") || path.equals("/register") || path.equals("/") || path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/") || path.startsWith("/favicon.ico")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("currentUser") == null) {
            response.sendRedirect("/login?error=Please log in to access this page");
            return false;
        }

        User user = (User) session.getAttribute("currentUser");
        Role role = user.getRole();

        // Role-based access checks
        if (path.startsWith("/admin") && role != Role.ADMIN) {
            response.sendRedirect("/login?error=Unauthorized access - Admin role required");
            return false;
        }
        if (path.startsWith("/pharmacist") && role != Role.PHARMACIST) {
            response.sendRedirect("/login?error=Unauthorized access - Pharmacist role required");
            return false;
        }
        if (path.startsWith("/stock") && role != Role.STOCK_MANAGER) {
            response.sendRedirect("/login?error=Unauthorized access - Stock Manager role required");
            return false;
        }

        return true;
    }
}
