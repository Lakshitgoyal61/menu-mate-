/** One row of the dining_table table. */
public class DiningTable {

    public int id;
    public int number;
    public boolean vip;
    public String qrToken;

    public String toJson() {
        return "{\"number\":" + number + ",\"vip\":" + vip + ",\"token\":" + Http.text(qrToken) + "}";
    }
}
