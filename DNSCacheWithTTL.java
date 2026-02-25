import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class DNSCacheWithTTL {

    private final int capacity;
    private final Map<String, DNSEntry> cache;

    private final AtomicLong hits = new AtomicLong(0);
    private final AtomicLong misses = new AtomicLong(0);
    private final AtomicLong totalLookupTime = new AtomicLong(0);

    static class DNSEntry {
        String domain;
        String ipAddress;
        long expiryTime;

        DNSEntry(String domain, String ipAddress, long ttlSeconds) {
            this.domain = domain;
            this.ipAddress = ipAddress;
            this.expiryTime = System.currentTimeMillis() + (ttlSeconds * 1000);
        }

        boolean isExpired() {
            return System.currentTimeMillis() > expiryTime;
        }
    }

    public DNSCacheWithTTL(int capacity) {
        this.capacity = capacity;

        this.cache = Collections.synchronizedMap(
                new LinkedHashMap<String, DNSEntry>(capacity, 0.75f, true) {
                    protected boolean removeEldestEntry(Map.Entry<String, DNSEntry> eldest) {
                        return size() > DNSCacheWithTTL.this.capacity;
                    }
                });

        startCleanupTask();
    }
    public String resolve(String domain) {

        long startTime = System.nanoTime();

        DNSEntry entry = cache.get(domain);

        if (entry != null && !entry.isExpired()) {
            hits.incrementAndGet();
            totalLookupTime.addAndGet(System.nanoTime() - startTime);
            return "Cache HIT → " + entry.ipAddress;
        }

        if (entry != null && entry.isExpired()) {
            cache.remove(domain);
        }

        misses.incrementAndGet();

        String ip = queryUpstreamDNS(domain);

        cache.put(domain, new DNSEntry(domain, ip, 300));

        totalLookupTime.addAndGet(System.nanoTime() - startTime);

        return "Cache MISS → " + ip;
    }

    private String queryUpstreamDNS(String domain) {
        try {
            Thread.sleep(100); // simulate 100ms network call
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return "172.217." + new Random().nextInt(255) + "." + new Random().nextInt(255);
    }

    private void startCleanupTask() {
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

        scheduler.scheduleAtFixedRate(() -> {
            synchronized (cache) {
                Iterator<Map.Entry<String, DNSEntry>> iterator = cache.entrySet().iterator();
                while (iterator.hasNext()) {
                    if (iterator.next().getValue().isExpired()) {
                        iterator.remove();
                    }
                }
            }
        }, 10, 10, TimeUnit.SECONDS);
    }

    public String getCacheStats() {
        long totalRequests = hits.get() + misses.get();
        double hitRate = totalRequests == 0 ? 0 :
                (hits.get() * 100.0) / totalRequests;

        double avgLookupMs = totalRequests == 0 ? 0 :
                (totalLookupTime.get() / 1_000_000.0) / totalRequests;

        return String.format("Hit Rate: %.2f%%, Avg Lookup Time: %.2f ms",
                hitRate, avgLookupMs);
    }

    public static void main(String[] args) throws InterruptedException {

        DNSCacheWithTTL dnsCache = new DNSCacheWithTTL(3);

        System.out.println(dnsCache.resolve("google.com"));
        System.out.println(dnsCache.resolve("google.com"));
        System.out.println(dnsCache.resolve("openai.com"));

        Thread.sleep(2000);

        System.out.println(dnsCache.getCacheStats());
    }
}