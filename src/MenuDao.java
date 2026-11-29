import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the menu_item table. (DAO = Data Access Object) */
public class MenuDao {

    public static List<MenuItem> findAll() throws SQLException {
        String sql = "SELECT id, name, category, price, prep_minutes, available FROM menu_item ORDER BY category, name";
        List<MenuItem> items = new ArrayList<>();
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                items.add(read(rs));
            }
        }
        return items;
    }

    public static MenuItem findById(Connection con, int id) throws SQLException {
        String sql = "SELECT id, name, category, price, prep_minutes, available FROM menu_item WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? read(rs) : null;
            }
        }
    }

    public static void insert(MenuItem m) throws SQLException {
        String sql = "INSERT INTO menu_item (name, category, price, prep_minutes, available) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, m.name);
            ps.setString(2, m.category);
            ps.setBigDecimal(3, m.price);
            ps.setInt(4, m.prepMinutes);
            ps.setBoolean(5, m.available);
            ps.executeUpdate();
        }
    }

    public static void update(MenuItem m) throws SQLException {
        String sql = "UPDATE menu_item SET name = ?, category = ?, price = ?, prep_minutes = ?, available = ? WHERE id = ?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, m.name);
            ps.setString(2, m.category);
            ps.setBigDecimal(3, m.price);
            ps.setInt(4, m.prepMinutes);
            ps.setBoolean(5, m.available);
            ps.setInt(6, m.id);
            ps.executeUpdate();
        }
    }

    /** Available -> Sold out, or Sold out -> Available. */
    public static void toggleAvailable(int id) throws SQLException {
        String sql = "UPDATE menu_item SET available = NOT available WHERE id = ?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private static MenuItem read(ResultSet rs) throws SQLException {
        MenuItem m = new MenuItem();
        m.id = rs.getInt("id");
        m.name = rs.getString("name");
        m.category = rs.getString("category");
        m.price = rs.getBigDecimal("price");
        m.prepMinutes = rs.getInt("prep_minutes");
        m.available = rs.getBoolean("available");
        return m;
    }
}
