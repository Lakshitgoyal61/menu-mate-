import com.sun.net.httpserver.HttpExchange;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Staff login, the kitchen screen and the waiter screen. */
public class StaffApi {

    /** Logged-in staff: session code (kept in a browser cookie) -> {email, role}. */
    private static final Map<String, String[]> sessions = new ConcurrentHashMap<>();

    public static void handle(HttpExchange ex, String action) throws Exception {
        switch (action) {
            case "login" -> login(ex);
            case "logout" -> {
                Http.form(ex);
                String session = Http.cookie(ex, "session");
                if (session != null) sessions.remove(session);
                Http.sendJson(ex, 200, "{\"ok\":true}");
            }
            case "me" -> {
                String[] user = currentUser(ex);
                Http.sendJson(ex, 200, "{\"email\":" + Http.text(user[0]) + ",\"role\":" + Http.text(user[1]) + "}");
            }
            case "kitchen" -> kitchenQueue(ex);
            case "kitchen-next" -> kitchenNextStep(ex);
            case "waiter" -> {
                requireRole(ex, "WAITER", "ADMIN");
                Http.sendJson(ex, 200, GuestApi.ordersJson(OrderDao.findByStatus("READY", "READY")));
            }
            case "served" -> {
                requireRole(ex, "WAITER", "ADMIN");
                Map<String, String> form = Http.form(ex);
                OrderDao.changeStatus(Http.number(form, "orderId"), "READY", "SERVED", Http.number(form, "version"));
                Http.sendJson(ex, 200, "{\"ok\":true}");
            }
            default -> throw new AppException(404, "Unknown request");
        }
    }

    private static void login(HttpExchange ex) throws Exception {
        Map<String, String> form = Http.form(ex);
        String email = form.getOrDefault("email", "");
        String role = StaffDao.login(email, form.getOrDefault("password", ""));
        if (role == null) {
            throw new AppException(401, "Wrong email or password.");
        }
        String session = UUID.randomUUID().toString();
        sessions.put(session, new String[]{email.trim().toLowerCase(), role});
        ex.getResponseHeaders().add("Set-Cookie", "session=" + session + "; Path=/; HttpOnly; SameSite=Strict");
        Http.sendJson(ex, 200, "{\"role\":" + Http.text(role) + "}");
    }

    /** Kitchen screen: PLACED and PREPARING orders, highest priority score first. */
    private static void kitchenQueue(HttpExchange ex) throws Exception {
        requireRole(ex, "KITCHEN", "ADMIN");
        LocalDateTime now = LocalDateTime.now();
        List<Order> sorted = Kitchen.inCookingOrder(OrderDao.findByStatus("PLACED", "PREPARING"), now);
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < sorted.size(); i++) {
            Order o = sorted.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"score\":").append(Math.round(Kitchen.score(o, now) * 10) / 10.0)
              .append(",\"order\":").append(o.toJson()).append('}');
        }
        Http.sendJson(ex, 200, sb.append(']').toString());
    }

    /** Kitchen button: PLACED -> PREPARING, or PREPARING -> READY. */
    private static void kitchenNextStep(HttpExchange ex) throws Exception {
        requireRole(ex, "KITCHEN", "ADMIN");
        Map<String, String> form = Http.form(ex);
        Order order = OrderDao.findById(Http.number(form, "orderId"));
        String next = switch (order.status) {
            case "PLACED" -> "PREPARING";
            case "PREPARING" -> "READY";
            default -> throw new AppException(409, "This order has already left the kitchen.");
        };
        OrderDao.changeStatus(order.id, order.status, next, Http.number(form, "version"));
        Http.sendJson(ex, 200, "{\"ok\":true}");
    }

    /** Who is logged in? Answers 401 if nobody. */
    static String[] currentUser(HttpExchange ex) {
        String session = Http.cookie(ex, "session");
        String[] user = session == null ? null : sessions.get(session);
        if (user == null) {
            throw new AppException(401, "Please log in.");
        }
        return user;
    }

    /** Role check: answers 403 if the logged-in person has none of these roles. */
    static void requireRole(HttpExchange ex, String... allowed) {
        String role = currentUser(ex)[1];
        for (String r : allowed) {
            if (r.equals(role)) {
                return;
            }
        }
        throw new AppException(403, "Your role is not allowed to do this.");
    }
}
