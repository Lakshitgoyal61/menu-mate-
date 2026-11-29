import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the dining_table table. */
public class TableDao {

    public static List<DiningTable> findAll() throws SQLException {
        String sql = "SELECT id, table_number, vip, qr_token FROM dining_table ORDER BY table_number";
        List<DiningTable> tables = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                tables.add(read(rs));
            }
        }
        return tables;
    }

    /** Finds the table from the code in its QR code. Answers 404 if the code is wrong. */
    public static DiningTable findByToken(String token) throws SQLException {
        String sql = "SELECT id, table_number, vip, qr_token FROM dining_table WHERE qr_token = ?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, token);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return read(rs);
                }
            }
        }
        throw new AppException(404, "Unknown table QR code. Please scan the code on your table again.");
    }

    private static DiningTable read(ResultSet rs) throws SQLException {
        DiningTable t = new DiningTable();
        t.id = rs.getInt("id");
        t.number = rs.getInt("table_number");
        t.vip = rs.getBoolean("vip");
        t.qrToken = rs.getString("qr_token");
        return t;
    }
}
