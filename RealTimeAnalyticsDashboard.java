import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.stream.Collectors;

public class RealTimeAnalyticsDashboard {

    private final ConcurrentHashMap<String, LongAdder> pageViews = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Set<String>> uniqueVisitors = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, LongAdder> trafficSources = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private volatile String cachedDashboard = "";
    private final AtomicLong totalEvents = new AtomicLong(0);

    public RealTimeAnalyticsDashboard() {
        scheduler.scheduleAtFixedRate(this::updateDashboard, 5, 5, TimeUnit.SECONDS);
    }

    public void processEvent(String url, String userId, String source) {
        pageViews.computeIfAbsent(url, k -> new LongAdder()).increment();
        uniqueVisitors.computeIfAbsent(url, k -> ConcurrentHashMap.newKeySet()).add(userId);
        trafficSources.computeIfAbsent(source, k -> new LongAdder()).increment();
        totalEvents.incrementAndGet();
    }

    private void updateDashboard() {
        List<Map.Entry<String, LongAdder>> topPages =
                pageViews.entrySet()
                        .stream()
                        .sorted((a, b) -> Long.compare(b.getValue().sum(), a.getValue().sum()))
                        .limit(10)
                        .collect(Collectors.toList());

        StringBuilder sb = new StringBuilder();
        sb.append("Top Pages:\n");

        int rank = 1;
        for (Map.Entry<String, LongAdder> entry : topPages) {
            String url = entry.getKey();
            long views = entry.getValue().sum();
            int unique = uniqueVisitors.getOrDefault(url, Collections.emptySet()).size();
            sb.append(rank++)
                    .append(". ")
                    .append(url)
                    .append(" - ")
                    .append(views)
                    .append(" views (")
                    .append(unique)
                    .append(" unique)\n");
        }

        sb.append("\nTraffic Sources:\n");

        long total = totalEvents.get();
        for (Map.Entry<String, LongAdder> entry : trafficSources.entrySet()) {
            long count = entry.getValue().sum();
            double percent = total == 0 ? 0 : (count * 100.0 / total);
            sb.append(entry.getKey())
                    .append(": ")
                    .append(String.format("%.1f%%", percent))
                    .append("\n");
        }

        cachedDashboard = sb.toString();
    }

    public String getDashboard() {
        return cachedDashboard;
    }

    public static void main(String[] args) throws InterruptedException {
        RealTimeAnalyticsDashboard dashboard = new RealTimeAnalyticsDashboard();

        dashboard.processEvent("/article/breaking-news", "user_123", "google");
        dashboard.processEvent("/article/breaking-news", "user_456", "facebook");
        dashboard.processEvent("/sports/championship", "user_789", "direct");
        dashboard.processEvent("/article/breaking-news", "user_123", "google");

        Thread.sleep(6000);

        System.out.println(dashboard.getDashboard());
    }
}