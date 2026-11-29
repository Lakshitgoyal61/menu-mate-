import java.math.BigDecimal;

/** One row of the menu_item table. */
public class MenuItem {

    public int id;
    public String name;
    public String category;
    public BigDecimal price;
    public int prepMinutes;
    public boolean available;

    public String toJson() {
        return "{\"id\":" + id + ",\"name\":" + Http.text(name) + ",\"category\":" + Http.text(category)
                + ",\"price\":" + price + ",\"prepMinutes\":" + prepMinutes + ",\"available\":" + available + "}";
    }
}
