import java.util.*;

public class PlagiarismDetector {

    private final int N; // n-gram size
    private final Map<String, Set<String>> nGramIndex; // n-gram -> documents
    private final Map<String, Integer> documentSizes; // documentId -> total n-grams

    public PlagiarismDetector(int n) {
        this.N = n;
        this.nGramIndex = new HashMap<>();
        this.documentSizes = new HashMap<>();
    }

    public void addDocument(String documentId, String content) {
        List<String> nGrams = extractNGrams(content);
        documentSizes.put(documentId, nGrams.size());

        for (String gram : nGrams) {
            nGramIndex
                    .computeIfAbsent(gram, k -> new HashSet<>())
                    .add(documentId);
        }
    }

    public void analyzeDocument(String documentId, String content) {

        List<String> nGrams = extractNGrams(content);
        System.out.println("Extracted " + nGrams.size() + " n-grams");

        Map<String, Integer> matchCount = new HashMap<>();

        for (String gram : nGrams) {
            Set<String> docs = nGramIndex.get(gram);
            if (docs != null) {
                for (String doc : docs) {
                    matchCount.put(doc, matchCount.getOrDefault(doc, 0) + 1);
                }
            }
        }

        for (Map.Entry<String, Integer> entry : matchCount.entrySet()) {
            String comparedDoc = entry.getKey();
            int matches = entry.getValue();

            double similarity = (matches * 100.0) / nGrams.size();

            System.out.println("→ Found " + matches +
                    " matching n-grams with \"" + comparedDoc + "\"");
            System.out.printf("→ Similarity: %.1f%% %s\n",
                    similarity,
                    similarity > 60 ? "(PLAGIARISM DETECTED)"
                            : similarity > 15 ? "(Suspicious)" : "");
        }
    }

    private List<String> extractNGrams(String content) {
        String[] words = content
                .toLowerCase()
                .replaceAll("[^a-z0-9 ]", "")
                .split("\\s+");

        List<String> nGrams = new ArrayList<>();

        for (int i = 0; i <= words.length - N; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < N; j++) {
                sb.append(words[i + j]).append(" ");
            }
            nGrams.add(sb.toString().trim());
        }

        return nGrams;
    }

    public static void main(String[] args) {

        PlagiarismDetector detector = new PlagiarismDetector(5);

        detector.addDocument("essay_089.txt",
                "Artificial intelligence is transforming the world of technology and innovation.");

        detector.addDocument("essay_092.txt",
                "Artificial intelligence is transforming the world of technology and innovation in modern society.");

        detector.analyzeDocument("essay_123.txt",
                "Artificial intelligence is transforming the world of technology and innovation rapidly.");
    }
}