package com.taskflow.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

public final class Json {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private Json() {
    }

    public static void write(HttpServletResponse r, int status, Object body) throws IOException {
        r.setStatus(status);
        r.setContentType("application/json");
        r.setCharacterEncoding("UTF-8");
        MAPPER.writeValue(r.getOutputStream(), body);
    }

    public static void error(HttpServletResponse r, int status, String message) throws IOException {
        write(r, status, Map.of("error", message));
    }

    public static <T> T read(jakarta.servlet.http.HttpServletRequest req, Class<T> type) throws IOException {
        return MAPPER.readValue(req.getInputStream(), type);
    }
}
