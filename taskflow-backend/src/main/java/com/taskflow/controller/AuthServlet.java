package com.taskflow.controller;

import com.taskflow.service.Services;
import com.taskflow.filter.CsrfFilter;
import com.taskflow.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {
    public record Register(String firstName, String lastName, String username, String email, String password,
            String confirmPassword) {
    }

    public record Login(String identity, String password) {
    }

    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            String path = req.getPathInfo();
            if ("/register".equals(path)) {
                Register x = Json.read(req, Register.class);
                if (x.password() == null || !x.password().equals(x.confirmPassword()))
                    throw new IllegalArgumentException("Password confirmation does not match");
                long id = Services.register(x.firstName(), x.lastName(), x.username(), x.email(), x.password());
                Json.write(res, 201, Map.of("message", "Registration successful", "userId", id));
                return;
            }
            if ("/login".equals(path)) {
                Login x = Json.read(req, Login.class);
                var user = Services.authenticate(x.identity(), x.password())
                        .orElseThrow(() -> new SecurityException("Invalid username/email or password"));
                req.changeSessionId();
                HttpSession s = req.getSession(true);
                s.setAttribute("userId", user.id());
                s.setAttribute("csrf", CsrfFilter.token());
                Json.write(res, 200, Map.of("user", user, "csrfToken", s.getAttribute("csrf")));
                return;
            }
            if ("/logout".equals(path)) {
                HttpSession s = req.getSession(false);
                if (s != null)
                    s.invalidate();
                Json.write(res, 200, Map.of("message", "Logged out"));
                return;
            }
            Json.error(res, 404, "Endpoint not found");
        } catch (Exception e) {
            handle(res, e);
        }
    }

    static void handle(HttpServletResponse res, Exception e) throws IOException {
        int code = e instanceof SecurityException ? 403
                : e instanceof IllegalArgumentException ? 400
                        : e instanceof java.util.NoSuchElementException ? 404 : 500;
        Json.error(res, code, code == 500 ? "Internal server error" : e.getMessage());
    }
}
