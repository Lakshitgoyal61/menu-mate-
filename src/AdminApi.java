import com.sun.net.httpserver.HttpExchange;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Admin only: edit the menu and get the table QR codes. */
public class AdminApi {

    public static void handle(HttpExchange ex, String action) throws Exception {
        StaffApi.requireRole(ex, "ADMIN");
        switch (action) {
            case "menu" -> Http.sendJson(ex, 200, GuestApi.menuJson(MenuDao.findAll()));
            case "save" -> saveDish(ex);
            case "toggle" -> {
                MenuDao.toggleAvailable(Http.number(Http.form(ex), "id"));
                Http.sendJson(ex, 200, "{\"ok\":true}");
            }
            case "tables" -> {
                List<DiningTable> tables = TableDao.findAll();
                Http.sendJson(ex, 200, "{\"baseUrl\":" + Http.text(Config.baseUrl()) + ",\"tables\":" + GuestApi.toJson(tables) + "}");
            }
            case "qr" -> {
                // the QR code contains the link that opens this table's menu
                DiningTable table = TableDao.findByToken(Http.query(ex).get("token"));
                String link = Config.baseUrl() + "/menu.html?table=" + table.qrToken;
                Http.send(ex, 200, "image/png", QrCode.png(link, 300));
            }
            default -> throw new AppException(404, "Unknown request");
        }
    }

    /** Adds a new dish (no id) or updates an existing one (with id). */
    private static void saveDish(HttpExchange ex) throws Exception {
        Map<String, String> form = Http.form(ex);
        MenuItem m = new MenuItem();
        m.name = form.getOrDefault("name", "").trim();
        m.category = form.getOrDefault("category", "").trim();
        m.prepMinutes = Http.number(form, "prepMinutes");
        m.available = "true".equals(form.get("available"));
        try {
            m.price = new BigDecimal(form.get("price"));
        } catch (Exception e) {
            throw new AppException(400, "Please enter a valid price.");
        }
        if (m.name.isEmpty() || m.category.isEmpty() || m.price.signum() <= 0 || m.prepMinutes <= 0) {
            throw new AppException(400, "Please fill in name, category, a price above 0 and the prep time.");
        }
        String id = form.get("id");
        if (id == null || id.isEmpty()) {
            MenuDao.insert(m);
        } else {
            m.id = Integer.parseInt(id);
            MenuDao.update(m);
        }
        Http.sendJson(ex, 200, "{\"ok\":true}");
    }
}
