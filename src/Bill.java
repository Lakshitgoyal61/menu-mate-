import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/** The bill of a table: subtotal + GST 5% + service charge 10%, split exactly between guests. */
public class Bill {

    public static final BigDecimal GST_RATE = new BigDecimal("0.05");
    public static final BigDecimal SERVICE_RATE = new BigDecimal("0.10");

    public BigDecimal subtotal = BigDecimal.ZERO;
    public BigDecimal gst;
    public BigDecimal service;
    public BigDecimal total;
    public List<BigDecimal> shares;

    public static Bill make(List<Order> orders, int guests) {
        Bill bill = new Bill();
        for (Order order : orders) {
            bill.subtotal = bill.subtotal.add(order.total());
        }
        bill.subtotal = bill.subtotal.setScale(2, RoundingMode.HALF_UP);
        bill.gst = bill.subtotal.multiply(GST_RATE).setScale(2, RoundingMode.HALF_UP);
        bill.service = bill.subtotal.multiply(SERVICE_RATE).setScale(2, RoundingMode.HALF_UP);
        bill.total = bill.subtotal.add(bill.gst).add(bill.service);
        bill.shares = splitEvenly(bill.total, guests);
        return bill;
    }

    /**
     * Splits money so the shares ALWAYS add up to the total.
     * We count in paise (whole numbers): 287.50 / 3 -> 28750 paise / 3 = 9583 each, 1 paisa left over.
     * Left-over paise go one by one to the first guests: 95.84 + 95.83 + 95.83 = 287.50
     */
    public static List<BigDecimal> splitEvenly(BigDecimal total, int people) {
        long paise = total.movePointRight(2).longValueExact();
        long each = paise / people;
        long leftOver = paise % people;
        List<BigDecimal> shares = new ArrayList<>();
        for (int i = 0; i < people; i++) {
            long share = (i < leftOver) ? each + 1 : each;
            shares.add(BigDecimal.valueOf(share, 2));   // back to rupees, 2 decimals
        }
        return shares;
    }

    public String toJson() {
        return "{\"subtotal\":" + subtotal + ",\"gst\":" + gst + ",\"service\":" + service
                + ",\"total\":" + total + ",\"shares\":" + shares + "}";
    }
}
