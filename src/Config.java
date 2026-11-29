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

    public static String get(String key) {
        return props.getProperty(key);
    }

    public static int port() {
        return Integer.parseInt(get("port"));
    }

    /** run-phone.bat sets APP_BASE_URL to the laptop's Wi-Fi address so phones can scan the QR codes. */
    public static String baseUrl() {
        String fromWindows = System.getenv("APP_BASE_URL");
        return (fromWindows != null && !fromWindows.isBlank()) ? fromWindows : get("base.url");
    }
}
