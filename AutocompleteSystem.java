import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class AutocompleteSystem {

    private final TrieNode root = new TrieNode();
    private final ConcurrentHashMap<String, LongAdder> frequencyMap = new ConcurrentHashMap<>();
    private final int TOP_K = 10;

    static class TrieNode {
        Map<Character, TrieNode> children = new HashMap<>();
        Set<String> queries = new HashSet<>();
        boolean isEnd;
    }

    public void addQuery(String query, long freq) {
        frequencyMap.computeIfAbsent(query, k -> new LongAdder()).add(freq);
        TrieNode node = root;
        for (char c : query.toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
            node.queries.add(query);
        }
        node.isEnd = true;
    }

    public void updateFrequency(String query) {
        frequencyMap.computeIfAbsent(query, k -> new LongAdder()).increment();
        addQueryIfAbsent(query);
    }

    private void addQueryIfAbsent(String query) {
        TrieNode node = root;
        for (char c : query.toCharArray()) {
            node = node.children.computeIfAbsent(c, k -> new TrieNode());
            node.queries.add(query);
        }
        node.isEnd = true;
    }

    public List<String> search(String prefix) {
        TrieNode node = root;
        for (char c : prefix.toCharArray()) {
            node = node.children.get(c);
            if (node == null) return Collections.emptyList();
        }

        PriorityQueue<String> minHeap = new PriorityQueue<>(
                Comparator.comparingLong(q -> frequencyMap.get(q).sum())
        );

        for (String q : node.queries) {
            minHeap.offer(q);
            if (minHeap.size() > TOP_K) {
                minHeap.poll();
            }
        }

        List<String> result = new ArrayList<>();
        while (!minHeap.isEmpty()) {
            result.add(minHeap.poll());
        }

        Collections.reverse(result);
        return result;
    }

    public List<String> suggestWithTypo(String input) {
        List<String> exact = search(input);
        if (!exact.isEmpty()) return exact;

        List<String> suggestions = new ArrayList<>();
        for (String query : frequencyMap.keySet()) {
            if (editDistance(query, input) <= 2) {
                suggestions.add(query);
            }
        }

        suggestions.sort((a, b) ->
                Long.compare(frequencyMap.get(b).sum(), frequencyMap.get(a).sum())
        );

        return suggestions.size() > TOP_K
                ? suggestions.subList(0, TOP_K)
                : suggestions;
    }

    private int editDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= b.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1))
                    dp[i][j] = dp[i - 1][j - 1];
                else
                    dp[i][j] = 1 + Math.min(
                            dp[i - 1][j - 1],
                            Math.min(dp[i - 1][j], dp[i][j - 1])
                    );
            }
        }

        return dp[a.length()][b.length()];
    }

    public static void main(String[] args) {
        AutocompleteSystem system = new AutocompleteSystem();

        system.addQuery("java tutorial", 1234567);
        system.addQuery("javascript", 987654);
        system.addQuery("java download", 456789);
        system.addQuery("java 21 features", 1);

        System.out.println(system.search("jav"));

        system.updateFrequency("java 21 features");
        system.updateFrequency("java 21 features");

        System.out.println(system.search("java 21"));
    }
}