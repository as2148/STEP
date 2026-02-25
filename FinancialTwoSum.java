import java.util.*;
import java.time.*;

public class FinancialTwoSum {

    static class Transaction {
        int id;
        int amount;
        String merchant;
        String account;
        LocalDateTime time;

        Transaction(int id, int amount, String merchant, String account, LocalDateTime time) {
            this.id = id;
            this.amount = amount;
            this.merchant = merchant;
            this.account = account;
            this.time = time;
        }
    }

    public static List<int[]> findTwoSum(List<Transaction> txs, int target) {
        Map<Integer, Integer> map = new HashMap<>();
        List<int[]> res = new ArrayList<>();
        for (Transaction t : txs) {
            int complement = target - t.amount;
            if (map.containsKey(complement)) {
                res.add(new int[]{map.get(complement), t.id});
            }
            map.put(t.amount, t.id);
        }
        return res;
    }

    public static List<int[]> findTwoSumWithinWindow(List<Transaction> txs, int target, long minutes) {
        txs.sort(Comparator.comparing(t -> t.time));
        List<int[]> res = new ArrayList<>();
        for (int i = 0; i < txs.size(); i++) {
            Transaction t1 = txs.get(i);
            for (int j = i + 1; j < txs.size(); j++) {
                Transaction t2 = txs.get(j);
                long diff = Duration.between(t1.time, t2.time).toMinutes();
                if (diff > minutes) break;
                if (t1.amount + t2.amount == target) {
                    res.add(new int[]{t1.id, t2.id});
                }
            }
        }
        return res;
    }

    public static List<List<Integer>> findKSum(List<Transaction> txs, int k, int target) {
        List<List<Integer>> res = new ArrayList<>();
        txs.sort(Comparator.comparingInt(t -> t.amount));
        kSumHelper(txs, 0, k, target, new ArrayList<>(), res);
        return res;
    }

    private static void kSumHelper(List<Transaction> txs, int start, int k, int target, List<Integer> path, List<List<Integer>> res) {
        if (k == 2) {
            int l = start, r = txs.size() - 1;
            while (l < r) {
                int sum = txs.get(l).amount + txs.get(r).amount;
                if (sum == target) {
                    List<Integer> combo = new ArrayList<>(path);
                    combo.add(txs.get(l).id);
                    combo.add(txs.get(r).id);
                    res.add(combo);
                    l++;
                    r--;
                } else if (sum < target) l++;
                else r--;
            }
        } else {
            for (int i = start; i < txs.size() - k + 1; i++) {
                path.add(txs.get(i).id);
                kSumHelper(txs, i + 1, k - 1, target - txs.get(i).amount, path, res);
                path.remove(path.size() - 1);
            }
        }
    }

    public static List<Map<String, Object>> detectDuplicates(List<Transaction> txs) {
        Map<String, List<String>> map = new HashMap<>();
        for (Transaction t : txs) {
            String key = t.amount + "|" + t.merchant;
            map.computeIfAbsent(key, k -> new ArrayList<>()).add(t.account);
        }
        List<Map<String, Object>> res = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : map.entrySet()) {
            if (e.getValue().size() > 1) {
                String[] parts = e.getKey().split("\\|");
                Map<String, Object> dup = new HashMap<>();
                dup.put("amount", Integer.parseInt(parts[0]));
                dup.put("merchant", parts[1]);
                dup.put("accounts", e.getValue());
                res.add(dup);
            }
        }
        return res;
    }

    public static void main(String[] args) {
        List<Transaction> txs = Arrays.asList(
                new Transaction(1, 500, "Store A", "acc1", LocalDateTime.of(2026,2,11,10,0)),
                new Transaction(2, 300, "Store B", "acc2", LocalDateTime.of(2026,2,11,10,15)),
                new Transaction(3, 200, "Store C", "acc3", LocalDateTime.of(2026,2,11,10,30)),
                new Transaction(4, 500, "Store A", "acc2", LocalDateTime.of(2026,2,11,11,0))
        );

        System.out.println("Two-Sum target 500: " + findTwoSum(txs, 500));
        System.out.println("Two-Sum within 60min target 500: " + findTwoSumWithinWindow(txs, 500, 60));
        System.out.println("K-Sum k=3 target 1000: " + findKSum(txs, 3, 1000));
        System.out.println("Duplicates: " + detectDuplicates(txs));
    }
}