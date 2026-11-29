import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Decides which order the kitchen should cook first. */
public class Kitchen {

    /**
     * Priority score. Higher = cook sooner.
     *   2 points for every minute the order has waited  (old orders always reach the top)
     * + 15 points if the table is VIP
     * + (30 - prep minutes)                             (quick dishes are not stuck behind slow ones)
     */
    public static double score(Order order, LocalDateTime now) {
        double minutesWaiting = Duration.between(order.createdAt, now).toSeconds() / 60.0;
        double vipBonus = order.vip ? 15 : 0;
        double quickBonus = Math.max(0, 30 - order.prepMinutes());
        return 2 * minutesWaiting + vipBonus + quickBonus;
    }

    /** Sorts orders with a PriorityQueue (a heap): poll() always gives the highest score. */
    public static List<Order> inCookingOrder(List<Order> orders, LocalDateTime now) {
        PriorityQueue<Order> queue = new PriorityQueue<>(
                Comparator.comparingDouble((Order o) -> score(o, now)).reversed());
        queue.addAll(orders);
        List<Order> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            result.add(queue.poll());
        }
        return result;
    }
}
