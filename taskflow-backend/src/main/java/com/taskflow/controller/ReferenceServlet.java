package com.taskflow.controller;

import com.taskflow.dao.UserDao;
import com.taskflow.config.Database;
import com.taskflow.util.Json;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/users")
public class ReferenceServlet extends HttpServlet {
    protected void doGet(HttpServletRequest q, HttpServletResponse r) throws IOException {
        try {
            Json.write(r, 200, new UserDao(Database.getDataSource()).list());
        } catch (Exception e) {
            AuthServlet.handle(r, e);
        }
    }
}
