import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * Menu Mate - starts the web server (built into Java, no framework).
 *
 * Every request from the browser comes to handle():
 *   /api/guest/...  -> GuestApi  (customer at the table, no login)
 *   /api/staff/...  -> StaffApi  (login, kitchen, waiter)
 *   /api/admin/...  -> AdminApi  (menu editing, QR codes)
 *   anything else   -> a file from the "web" folder (HTML, CSS, JavaScript)
 */
public class Main {

    public static void main(String[] args) throws Exception {
        Config.load(args.length > 0 ? args[0] : "config.properties");
        Database.getConnection().close();   // check the database login right away

        HttpServer server = HttpServer.create(new InetSocketAddress(Config.port()), 0);
        server.createContext("/", Main::handle);
        server.setExecutor(Executors.newFixedThreadPool(10));   // 10 threads: many browsers at once
        server.start();
        System.out.println("Menu Mate is running on port " + Config.port() + "  (" + Config.baseUrl() + ")");
    }

    private static void handle(HttpExchange ex) {
        try {
            String path = ex.getRequestURI().getPath();
            if (path.startsWith("/api/guest/")) {
                GuestApi.handle(ex, path.substring("/api/guest/".length()));
            } else if (path.startsWith("/api/staff/")) {
                StaffApi.handle(ex, path.substring("/api/staff/".length()));
            } else if (path.startsWith("/api/admin/")) {
                AdminApi.handle(ex, path.substring("/api/admin/".length()));
            } else {
                Http.sendFile(ex, path);
            }
        } catch (AppException e) {
            Http.sendError(ex, e.status, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            Http.sendError(ex, 500, "Server error: " + e.getMessage());
        } finally {
            ex.close();
        }
    }
}
