package com.timebankseva.config;

import com.timebankseva.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String SESSION_USER_ID = "TB_USER_ID";
    public static final String SESSION_USER_ROLE = "TB_USER_ROLE";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        if (path.startsWith("/api/auth/") || path.equals("/api/health") || path.equals("/api/public/summary")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SESSION_USER_ID) == null) {
            throw new UnauthorizedException("Please sign in to access this feature");
        }

        // Server-side role verification for Coordinator endpoints
        if (path.startsWith("/api/coordinator/")) {
            Object role = session.getAttribute(SESSION_USER_ROLE);
            if (role == null || !"COORDINATOR".equals(role.toString())) {
                throw new UnauthorizedException("Coordinator privileges required", true);
            }
        }
        return true;
    }
}
