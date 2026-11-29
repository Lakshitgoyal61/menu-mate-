import com.sun.net.httpserver.HttpExchange;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Requests from a guest's phone after scanning the table QR code. No login needed. */
public class GuestApi {

    public static void handle(HttpExchange ex, String action) throws Exception {
        switch (action) {
            case "tables" -> Http.sendJson(ex, 200, toJson(TableDao.findAll()));
            case "menu" -> Http.sendJson(ex, 200, menuJson(MenuDao.findAll()));
            case "table" -> {
                DiningTable table = TableDao.findByToken(Http.query(ex).get("token"));
                Http.sendJson(ex, 200, table.toJson());
            }
            case "order" -> placeOrder(ex);
            case "orders" -> {
                DiningTable table = TableDao.findByToken(Http.query(ex).get("token"));
                Http.sendJson(ex, 200, ordersJson(OrderDao.findOpenForTable(table.id)));
            }
            case "received" -> orderReceived(ex);
            case "bill" -> {
                Map<String, String> q = Http.query(ex);
                DiningTable table = TableDao.findByToken(q.get("token"));
                int guests = Math.max(1, Math.min(20, Http.number(q, "guests")));
                Http.sendJson(ex, 200, Bill.make(OrderDao.findOpenForTable(table.id), guests).toJson());
            }
            case "pay" -> pay(ex);
            default -> throw new AppException(404, "Unknown request");
        }
    }

    /** Form: token, guestName, items = "3:2,7:1" (dish id : quantity) */
    private static void placeOrder(HttpExchange ex) throws Exception {
        Map<String, String> form = Http.form(ex);
        DiningTable table = TableDao.findByToken(form.get("token"));
        String guestName = form.getOrDefault("guestName", "").trim();
        if (guestName.isEmpty() || guestName.length() > 50) {
            throw new AppException(400, "Please enter your name.");
        }
        Map<Integer, Integer> cart = new LinkedHashMap<>();
        for (String line : form.getOrDefault("items", "").split(",")) {
            String[] parts = line.split(":");
            if (parts.length == 2) {
                int quantity = Integer.parseInt(parts[1]);
                if (quantity > 0 && quantity <= 20) {
                    cart.put(Integer.parseInt(parts[0]), quantity);
                }
            }
        }
        if (cart.isEmpty()) {
            throw new AppException(400, "Your cart is empty.");
        }
        int orderId = OrderDao.placeOrder(table, guestName, cart);
        Http.sendJson(ex, 200, "{\"orderId\":" + orderId + "}");
    }

    /** "Order received" button: a cooking or ready order becomes SERVED. */
    private static void orderReceived(HttpExchange ex) throws Exception {
        Map<String, String> form = Http.form(ex);
        DiningTable table = TableDao.findByToken(form.get("token"));
        Order order = OrderDao.findById(Http.number(form, "orderId"));
        if (order.tableId != table.id) {
            throw new AppException(404, "Order not found.");
        }
        if (!order.status.equals("PREPARING") && !order.status.equals("READY")) {
            throw new AppException(409, "This order cannot be marked as received now.");
        }
        OrderDao.changeStatus(order.id, order.status, "SERVED", order.version);
        Http.sendJson(ex, 200, "{\"ok\":true}");
    }

    /** Pays the bill. Only allowed when every order of the table has been served. */
    private static void pay(HttpExchange ex) throws Exception {
        DiningTable table = TableDao.findByToken(Http.form(ex).get("token"));
        List<Order> open = OrderDao.findOpenForTable(table.id);
        if (open.isEmpty()) {
            throw new AppException(409, "There is nothing to pay.");
        }
        for (Order order : open) {
            if (!order.status.equals("SERVED")) {
                throw new AppException(409, "Please wait until all your food is served.");
            }
        }
        OrderDao.payTable(table.id);
        Http.sendJson(ex, 200, "{\"ok\":true}");
    }

    static String menuJson(List<MenuItem> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(items.get(i).toJson());
        }
        return sb.append(']').toString();
    }

    static String ordersJson(List<Order> orders) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < orders.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(orders.get(i).toJson());
        }
        return sb.append(']').toString();
    }

    static String toJson(List<DiningTable> tables) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < tables.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(tables.get(i).toJson());
        }
        return sb.append(']').toString();
    }
}
