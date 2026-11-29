import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** All SQL for the orders and order_item tables. */
public class OrderDao {

    private static final String SELECT_ORDER =
            "SELECT o.id, o.table_id, t.table_number, t.vip, o.guest_name, o.status, o.created_at, o.version "
          + "FROM orders o JOIN dining_table t ON t.id = o.table_id ";

    /**
     * Saves a new order and its dishes in ONE transaction:
     * if any step fails, rollback() undoes everything, so we never get half an order.
     * cart = dish id -> quantity
     */
    public static int placeOrder(DiningTable table, String guestName, Map<Integer, Integer> cart) throws SQLException {
        try (Connection con = Database.getConnection()) {
            con.setAutoCommit(false);   // start the transaction
            try {
                int orderId;
                String insertOrder = "INSERT INTO orders (table_id, guest_name, status, created_at, version) VALUES (?, ?, 'PLACED', ?, 0)";
                try (PreparedStatement ps = con.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, table.id);
                    ps.setString(2, guestName);
                    ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        orderId = keys.getInt(1);   // the new order's id made by AUTO_INCREMENT
                    }
                }

                String insertItem = "INSERT INTO order_item (order_id, menu_item_id, quantity, price) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(insertItem)) {
                    for (Map.Entry<Integer, Integer> line : cart.entrySet()) {
                        MenuItem dish = MenuDao.findById(con, line.getKey());
                        if (dish == null) {
                            throw new AppException(404, "Dish not found.");
                        }
                        if (!dish.available) {
                            throw new AppException(409, dish.name + " is sold out. Please remove it from your cart.");
                        }
                        ps.setInt(1, orderId);
                        ps.setInt(2, dish.id);
                        ps.setInt(3, line.getValue());
                        ps.setBigDecimal(4, dish.price);   // price at the time of ordering
                        ps.executeUpdate();
                    }
                }
                con.commit();   // save everything
                return orderId;
            } catch (SQLException | RuntimeException e) {
                con.rollback(); // undo everything
                throw e;
            }
        }
    }

    public static Order findById(int id) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ORDER + "WHERE o.id = ?")) {
            ps.setInt(1, id);
            List<Order> found = readOrders(con, ps);
            if (found.isEmpty()) {
                throw new AppException(404, "Order not found.");
            }
            return found.get(0);
        }
    }

    /** e.g. findByStatus("PLACED", "PREPARING") for the kitchen. */
    public static List<Order> findByStatus(String status1, String status2) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ORDER + "WHERE o.status IN (?, ?) ORDER BY o.created_at")) {
            ps.setString(1, status1);
            ps.setString(2, status2);
            return readOrders(con, ps);
        }
    }

    /** Orders of one table that are not paid yet (the current bill). */
    public static List<Order> findOpenForTable(int tableId) throws SQLException {
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_ORDER + "WHERE o.table_id = ? AND o.status <> 'PAID' ORDER BY o.created_at")) {
            ps.setInt(1, tableId);
            return readOrders(con, ps);
        }
    }

    /**
     * Changes the status only if nobody changed the order in the meantime (optimistic locking):
     * the UPDATE matches only when status AND version are still what the screen showed.
     * If someone else was faster, 0 rows change and we tell the user.
     */
    public static void changeStatus(int orderId, String fromStatus, String toStatus, int version) throws SQLException {
        String sql = "UPDATE orders SET status = ?, version = version + 1 WHERE id = ? AND status = ? AND version = ?";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, toStatus);
            ps.setInt(2, orderId);
            ps.setString(3, fromStatus);
            ps.setInt(4, version);
            if (ps.executeUpdate() == 0) {
                throw new AppException(409, "Someone else changed this order at the same moment. The screen will refresh.");
            }
        }
    }

    /** Marks every served order of a table as PAID. */
    public static void payTable(int tableId) throws SQLException {
        String sql = "UPDATE orders SET status = 'PAID', version = version + 1 WHERE table_id = ? AND status = 'SERVED'";
        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, tableId);
            ps.executeUpdate();
        }
    }

    /** Reads the orders from the query, then loads the dishes of each order with a JOIN. */
    private static List<Order> readOrders(Connection con, PreparedStatement ps) throws SQLException {
        List<Order> orders = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = new Order();
                o.id = rs.getInt("id");
                o.tableId = rs.getInt("table_id");
                o.tableNumber = rs.getInt("table_number");
                o.vip = rs.getBoolean("vip");
                o.guestName = rs.getString("guest_name");
                o.status = rs.getString("status");
                o.createdAt = rs.getTimestamp("created_at").toLocalDateTime();
                o.version = rs.getInt("version");
                orders.add(o);
            }
        }
        String itemsSql = "SELECT m.name, m.prep_minutes, oi.quantity, oi.price FROM order_item oi "
                        + "JOIN menu_item m ON m.id = oi.menu_item_id WHERE oi.order_id = ? ORDER BY oi.id";
        try (PreparedStatement itemsPs = con.prepareStatement(itemsSql)) {
            for (Order o : orders) {
                itemsPs.setInt(1, o.id);
                try (ResultSet rs = itemsPs.executeQuery()) {
                    while (rs.next()) {
                        OrderItem item = new OrderItem();
                        item.name = rs.getString("name");
                        item.prepMinutes = rs.getInt("prep_minutes");
                        item.quantity = rs.getInt("quantity");
                        item.price = rs.getBigDecimal("price");
                        o.items.add(item);
                    }
                }
            }
        }
        return orders;
    }
}
