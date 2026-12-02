import java.io.FileInputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Properties;

/** Reads config.properties (database login, port, web address). */
public class Config {

    private static final Properties props = new Properties();

    private static final Properties dotenv = new Properties();

    public static void load(String fileName) throws IOException {
        java.io.File envFile = new java.io.File(".env");
        if (envFile.exists()) {
            try (FileInputStream in = new FileInputStream(envFile)) {
                dotenv.load(in);
            }
        }
        java.io.File f = new java.io.File(fileName);
        if (!f.exists()) {
            return; // on a hosting server, settings come from environment variables instead
        }
        try (FileInputStream in = new FileInputStream(f)) {
            props.load(in);
        }
    }

    /** Environment variable wins (db.url -> DB_URL, port -> PORT), otherwise config.properties. */
    public static String get(String key) {
        String name = key.toUpperCase().replace('.', '_');
        String env = System.getenv(name);
        if (env == null || env.isBlank()) {
            env = dotenv.getProperty(name);
        }
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return props.getProperty(key);
    }

    public static int port() {
        return Integer.parseInt(get("port"));
    }

    /**
     * The address written inside the QR codes. A phone cannot open "localhost" (that means the phone itself),
     * so when base.url points to this laptop we use the laptop's Wi-Fi/LAN address instead.
     * APP_BASE_URL (if set) always wins.
     */
    public static String baseUrl() {
        String fromEnv = get("app.base.url");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        String render = System.getenv("RENDER_EXTERNAL_URL");   // set automatically by Render
        if (render != null && !render.isBlank()) {
            return render;
        }
        String configured = get("base.url");
        if (configured == null || configured.contains("localhost") || configured.contains("127.0.0.1")) {
            String lan = lanAddress();
            if (lan != null) {
                return "http://" + lan + ":" + port();
            }
        }
        return configured;
    }

    /** Finds this laptop's private IPv4 address (for example 192.168.x.x), or null if there is none. */
    private static String lanAddress() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof Inet4Address && addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception e) {
            // no network information available - fall back to base.url
        }
        return null;
    }
}
