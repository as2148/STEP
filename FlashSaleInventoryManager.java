import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class FlashSaleInventoryManager {

    private ConcurrentHashMap<String, AtomicInteger> productStock;

    private ConcurrentHashMap<String, ConcurrentLinkedQueue<Integer>> waitingList;

    public FlashSaleInventoryManager() {
        productStock = new ConcurrentHashMap<>();
        waitingList = new ConcurrentHashMap<>();
    }

    public void addProduct(String productId, int stock) {
        productStock.put(productId, new AtomicInteger(stock));
        waitingList.put(productId, new ConcurrentLinkedQueue<>());
    }

    public String checkStock(String productId) {
        AtomicInteger stock = productStock.get(productId);
        if (stock == null) {
            return "Product not found";
        }
        return stock.get() + " units available";
    }

    public String purchaseItem(String productId, int userId) {

        AtomicInteger stock = productStock.get(productId);

        if (stock == null) {
            return "Product not found";
        }

        while (true) {
            int currentStock = stock.get();

            if (currentStock <= 0) {
                waitingList.get(productId).add(userId);
                int position = waitingList.get(productId).size();
                return "Added to waiting list, position #" + position;
            }

            if (stock.compareAndSet(currentStock, currentStock - 1)) {
                return "Success, " + (currentStock - 1) + " units remaining";
            }
        }
    }

    public void restock(String productId, int quantity) {

        AtomicInteger stock = productStock.get(productId);
        if (stock == null) return;

        stock.addAndGet(quantity);

        ConcurrentLinkedQueue<Integer> queue = waitingList.get(productId);

        while (stock.get() > 0 && !queue.isEmpty()) {
            queue.poll();
            stock.decrementAndGet();
        }
    }

    public static void main(String[] args) {

        FlashSaleInventoryManager manager = new FlashSaleInventoryManager();

        manager.addProduct("IPHONE15_256GB", 100);

        System.out.println(manager.checkStock("IPHONE15_256GB"));

        System.out.println(manager.purchaseItem("IPHONE15_256GB", 12345));
        System.out.println(manager.purchaseItem("IPHONE15_256GB", 67890));

        for (int i = 0; i < 100; i++) {
            manager.purchaseItem("IPHONE15_256GB", i);
        }

        System.out.println(manager.purchaseItem("IPHONE15_256GB", 99999));
    }
}