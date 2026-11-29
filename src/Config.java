import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/** Reads config.properties (database login, port, web address). */
public class Config {

    private static final Properties props = new Properties();

    public static void load(String fileName) throws IOException {
        try (FileInputStream in = new FileInputStream(fileName)) {
            props.load(in);
        }
    }

    /** An environment variable wins over config.properties: db.password -> DB_PASSWORD, port -> PORT. */
    public static String get(String key) {
        String fromEnv = System.getenv(key.toUpperCase().replace('.', '_'));
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return props.getProperty(key);
    }

    /** Railway sets PORT itself; on the laptop it comes from config.properties. */
    public static int port() {
        return Integer.parseInt(get("port"));
    }

    /**
     * Address used in QR codes.
     * On Railway: RAILWAY_PUBLIC_DOMAIN is set automatically, so QR codes point to the public site.
     * On the laptop: APP_BASE_URL (set by run.bat) or base.url from config.properties.
     */
    public static String baseUrl() {
        String railway = System.getenv("RAILWAY_PUBLIC_DOMAIN");
        if (railway != null && !railway.isBlank()) {
            return "https://" + railway;
        }
        String fromWindows = System.getenv("APP_BASE_URL");
        return (fromWindows != null && !fromWindows.isBlank()) ? fromWindows : get("base.url");
    }
}
