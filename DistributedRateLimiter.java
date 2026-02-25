import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class DistributedRateLimiter {

    private final ConcurrentHashMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final int maxTokens;
    private final long refillIntervalMillis;

    public DistributedRateLimiter(int maxTokens, long refillIntervalMillis) {
        this.maxTokens = maxTokens;
        this.refillIntervalMillis = refillIntervalMillis;
    }

    public String checkRateLimit(String clientId) {
        TokenBucket bucket = buckets.computeIfAbsent(clientId,
                id -> new TokenBucket(maxTokens, refillIntervalMillis));
        return bucket.tryConsume();
    }

    public String getRateLimitStatus(String clientId) {
        TokenBucket bucket = buckets.get(clientId);
        if (bucket == null) {
            return "{used: 0, limit: " + maxTokens + ", reset: 0}";
        }
        return bucket.getStatus();
    }

    static class TokenBucket {

        private final int maxTokens;
        private final long refillIntervalMillis;
        private final AtomicInteger tokens;
        private final AtomicLong lastRefillTime;

        TokenBucket(int maxTokens, long refillIntervalMillis) {
            this.maxTokens = maxTokens;
            this.refillIntervalMillis = refillIntervalMillis;
            this.tokens = new AtomicInteger(maxTokens);
            this.lastRefillTime = new AtomicLong(System.currentTimeMillis());
        }

        private void refillIfNeeded() {
            long now = System.currentTimeMillis();
            long last = lastRefillTime.get();

            if (now - last >= refillIntervalMillis) {
                if (lastRefillTime.compareAndSet(last, now)) {
                    tokens.set(maxTokens);
                }
            }
        }

        public String tryConsume() {
            refillIfNeeded();

            while (true) {
                int current = tokens.get();

                if (current <= 0) {
                    long retryAfter =
                            (lastRefillTime.get() + refillIntervalMillis - System.currentTimeMillis()) / 1000;
                    if (retryAfter < 0) retryAfter = 0;
                    return "Denied (0 requests remaining, retry after " + retryAfter + "s)";
                }

                if (tokens.compareAndSet(current, current - 1)) {
                    return "Allowed (" + (current - 1) + " requests remaining)";
                }
            }
        }

        public String getStatus() {
            refillIfNeeded();
            int remaining = tokens.get();
            int used = maxTokens - remaining;
            long reset = (lastRefillTime.get() + refillIntervalMillis) / 1000;
            return "{used: " + used + ", limit: " + maxTokens + ", reset: " + reset + "}";
        }
    }

    public static void main(String[] args) {
        DistributedRateLimiter limiter = new DistributedRateLimiter(1000, 3600_000);

        System.out.println(limiter.checkRateLimit("abc123"));
        System.out.println(limiter.checkRateLimit("abc123"));
        System.out.println(limiter.getRateLimitStatus("abc123"));
    }
}