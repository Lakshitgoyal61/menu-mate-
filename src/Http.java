import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Small helpers for reading requests and sending answers. */
public class Http {

    private static final Path WEB_FOLDER = Path.of("web").toAbsolutePath().normalize();

    /** Reads "?a=1&b=2" from the address. */
    public static Map<String, String> query(HttpExchange ex) {
        return parse(ex.getRequestURI().getRawQuery());
    }

    /** Reads a form sent with POST (a=1&b=2 in the body). Also rejects anything that is not a POST. */
    public static Map<String, String> form(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("POST")) {
            throw new AppException(405, "Use POST");
        }
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parse(body);
    }

    private static Map<String, String> parse(String text) {
        Map<String, String> values = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return values;
        }
        for (String pair : text.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length > 1 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            values.put(key, value);
        }
        return values;
    }

    /** Gets a required number from the request, or answers 400. */
    public static int number(Map<String, String> values, String key) {
        try {
            return Integer.parseInt(values.get(key));
        } catch (Exception e) {
            throw new AppException(400, "Missing or wrong value: " + key);
        }
    }

    public static String cookie(HttpExchange ex, String name) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) {
            return null;
        }
        for (String part : header.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) {
                return kv[1];
            }
        }
        return null;
    }

    public static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        send(ex, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    public static void sendError(HttpExchange ex, int status, String message) {
        try {
            sendJson(ex, status, "{\"error\":" + text(message) + "}");
        } catch (IOException ignored) {
            // the browser has gone away
        }
    }

    public static void send(HttpExchange ex, int status, String contentType, byte[] bytes) throws IOException {
        ex.getResponseHeaders().set("Content-Type", contentType);
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** Sends a file from the "web" folder: the HTML, CSS and JavaScript of the frontend. */
    public static void sendFile(HttpExchange ex, String path) throws IOException {
        if (path.equals("/")) {
            path = "/index.html";
        }
        Path file = WEB_FOLDER.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB_FOLDER) || !Files.isRegularFile(file)) {   // blocks "../" tricks
            throw new AppException(404, "Page not found");
        }
        String name = file.getFileName().toString();
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "text/javascript; charset=utf-8"
                : name.endsWith(".png") ? "image/png"
                : "application/octet-stream";
        send(ex, 200, type, Files.readAllBytes(file));
    }

    /** Turns a Java String into a JSON string: adds quotes and escapes special characters. */
    public static String text(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
