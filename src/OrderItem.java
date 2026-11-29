import java.math.BigDecimal;

/** One dish inside an order, e.g. "2 x Butter Naan". */
public class OrderItem {

    public String name;
    public int quantity;
    public BigDecimal price;
    public int prepMinutes;

    public BigDecimal lineTotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }

    public String toJson() {
        return "{\"name\":" + Http.text(name) + ",\"quantity\":" + quantity + ",\"lineTotal\":" + lineTotal() + "}";
    }
}
