import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Opens a JDBC connection to MySQL using DB_URL / DB_USER / DB_PASSWORD (environment, .env or config.properties). */
public class Database {

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(Config.get("db.url"), Config.get("db.user"), Config.get("db.password"));
    }
}
