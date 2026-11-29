import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** One row of the orders table, plus its dishes. */
public class Order {

    public int id;
    public int tableId;
    public int tableNumber;
    public boolean vip;
    public String guestName;
    public String status;          // PLACED, PREPARING, READY, SERVED, PAID
    public LocalDateTime createdAt;
    public int version;            // for optimistic locking
    public List<OrderItem> items = new ArrayList<>();

    public BigDecimal total() {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            total = total.add(item.lineTotal());
        }
        return total;
    }

    /** The slowest dish decides how long the whole order takes. */
    public int prepMinutes() {
        int longest = 0;
        for (OrderItem item : items) {
            longest = Math.max(longest, item.prepMinutes);
        }
        return longest;
    }

    public String toJson() {
        StringBuilder itemsJson = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) itemsJson.append(',');
            itemsJson.append(items.get(i).toJson());
        }
        itemsJson.append(']');
        return "{\"id\":" + id + ",\"tableNumber\":" + tableNumber + ",\"vip\":" + vip
                + ",\"guestName\":" + Http.text(guestName) + ",\"status\":" + Http.text(status)
                + ",\"version\":" + version + ",\"total\":" + total() + ",\"items\":" + itemsJson + "}";
    }
}
