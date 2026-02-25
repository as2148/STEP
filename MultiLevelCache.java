import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class MultiLevelCache {

    static class VideoData {
        String videoId;
        String content;
        public VideoData(String videoId, String content) {
            this.videoId = videoId;
            this.content = content;
        }
    }

    private final int L1_CAPACITY = 10_000;
    private final LinkedHashMap<String, VideoData> L1Cache = new LinkedHashMap<>(L1_CAPACITY, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, VideoData> eldest) {
            return size() > L1_CAPACITY;
        }
    };

    private final int L2_CAPACITY = 100_000;
    private final LinkedHashMap<String, String> L2Cache = new LinkedHashMap<>(L2_CAPACITY, 0.75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
            return size() > L2_CAPACITY;
        }
    };

    private final Map<String, VideoData> L3Database = new HashMap<>();
    private final Map<String, Integer> accessCountMap = new HashMap<>();
    private final int PROMOTION_THRESHOLD = 3;

    private final AtomicLong L1Hits = new AtomicLong();
    private final AtomicLong L2Hits = new AtomicLong();
    private final AtomicLong L3Hits = new AtomicLong();
    private final AtomicLong totalRequests = new AtomicLong();

    public MultiLevelCache(List<VideoData> allVideos) {
        for (VideoData v : allVideos) {
            L3Database.put(v.videoId, v);
        }
    }

    public VideoData getVideo(String videoId) {

        totalRequests.incrementAndGet();

        if (L1Cache.containsKey(videoId)) {
            L1Hits.incrementAndGet();
            return L1Cache.get(videoId);
        }

        if (L2Cache.containsKey(videoId)) {
            L2Hits.incrementAndGet();
            int count = accessCountMap.getOrDefault(videoId, 0) + 1;
            accessCountMap.put(videoId, count);

            VideoData video = readFromSSD(L2Cache.get(videoId));
            if (count >= PROMOTION_THRESHOLD) {
                L1Cache.put(videoId, video);
            }
            return video;
        }

        if (L3Database.containsKey(videoId)) {
            L3Hits.incrementAndGet();

            VideoData video = L3Database.get(videoId);
            addToL2(videoId, video);
            return video;
        }

        return null;
    }

    private VideoData readFromSSD(String filePath) {
        return new VideoData(filePath, "VideoContent:" + filePath);
    }

    private void addToL2(String videoId, VideoData video) {
        if (!L2Cache.containsKey(videoId)) {
            L2Cache.put(videoId, video.videoId);
            accessCountMap.put(videoId, 1);
        }
    }

    public void invalidateVideo(String videoId) {
        L1Cache.remove(videoId);
        L2Cache.remove(videoId);
        accessCountMap.remove(videoId);
    }

    public void getStatistics() {
        long total = totalRequests.get();
        System.out.println("L1 Hit Rate: " + (total == 0 ? 0 : (L1Hits.get() * 100.0 / total)) + "%");
        System.out.println("L2 Hit Rate: " + (total == 0 ? 0 : (L2Hits.get() * 100.0 / total)) + "%");
        System.out.println("L3 Hit Rate: " + (total == 0 ? 0 : (L3Hits.get() * 100.0 / total)) + "%");
    }

    public static void main(String[] args) {

        List<VideoData> allVideos = new ArrayList<>();
        for (int i = 1; i <= 100_000; i++) {
            allVideos.add(new VideoData("video_" + i, "Content_" + i));
        }

        MultiLevelCache cache = new MultiLevelCache(allVideos);

        System.out.println(cache.getVideo("video_123"));
        System.out.println(cache.getVideo("video_123"));
        System.out.println(cache.getVideo("video_123"));

        System.out.println(cache.getVideo("video_999"));

        cache.getStatistics();
    }
}