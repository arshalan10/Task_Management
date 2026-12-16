package com.taskflow.filter;

import com.taskflow.util.Json;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

@WebFilter(urlPatterns = { "/api/*" })
public class CsrfFilter implements Filter {
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String method = req.getMethod();
        if (method.equals("GET") || method.equals("HEAD") || req.getRequestURI().endsWith("/auth/login")
                || req.getRequestURI().endsWith("/auth/register")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession s = req.getSession(false);
        String expected = s == null ? null : (String) s.getAttribute("csrf");
        if (expected == null || !expected.equals(req.getHeader("X-CSRF-Token"))) {
            Json.error(res, 403, "Invalid CSRF token");
            return;
        }
        chain.doFilter(request, response);
    }

    public static String token() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
