import java.io.File;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.util.*;

public class SequenceAlignmentEfficient {

    static int gapPenalty = 30;
    static Map<Character, Map<Character, Integer>> mismatchCosts = new HashMap<>();

    static class AlignmentResult {
        int cost;
        String alignedS1;
        String alignedS2;
        public AlignmentResult(int cost, String s1, String s2) { this.cost = cost; this.alignedS1 = s1; this.alignedS2 = s2; }
    }

    public static AlignmentResult basicDP(String s1, String s2) {
        int m = s1.length(); int n = s2.length();
        int[][] dp = new int[m + 1][n + 1];
        for (int i = 1; i <= m; i++) dp[i][0] = i * gapPenalty;
        for (int j = 1; j <= n; j++) dp[0][j] = j * gapPenalty;
        for (int i = 1; i <= m; i++) for (int j = 1; j <= n; j++) {
            char a = s1.charAt(i - 1), b = s2.charAt(j - 1);
            int match = dp[i - 1][j - 1] + mismatchCosts.get(a).get(b);
            int gapA = dp[i - 1][j] + gapPenalty;
            int gapB = dp[i][j - 1] + gapPenalty;
            dp[i][j] = Math.min(match, Math.min(gapA, gapB));
        }
        StringBuilder a1 = new StringBuilder(), a2 = new StringBuilder();
        int i = m, j = n;
        while (i > 0 || j > 0) {
            char c1 = (i > 0) ? s1.charAt(i - 1) : '_', c2 = (j > 0) ? s2.charAt(j - 1) : '_';
            if (i > 0 && j > 0 && dp[i][j] == dp[i - 1][j - 1] + mismatchCosts.get(c1).get(c2)) {
                a1.insert(0, c1); a2.insert(0, c2); i--; j--;
            } else if (i > 0 && dp[i][j] == dp[i - 1][j] + gapPenalty) {
                a1.insert(0, c1); a2.insert(0, '_'); i--;
            } else {
                a1.insert(0, '_'); a2.insert(0, c2); j--;
            }
        }
        return new AlignmentResult(dp[m][n], a1.toString(), a2.toString());
    }

    private static int[] computeScore(String s1, int s1s, int s1e, String s2, int s2s, int s2e, boolean reversed) {
        int m = s1e - s1s;
        int n = s2e - s2s;
        int[] prev = new int[n + 1];
        int[] curr = new int[n + 1];
        for (int j = 0; j <= n; j++) prev[j] = j * gapPenalty;

        for (int i = 1; i <= m; i++) {
            curr[0] = i * gapPenalty;
            for (int j = 1; j <= n; j++) {
                char a = reversed ? s1.charAt(s1e - i) : s1.charAt(s1s + i - 1);
                char b = reversed ? s2.charAt(s2e - j) : s2.charAt(s2s + j - 1);
                int match = prev[j - 1] + mismatchCosts.get(a).get(b);
                int gapA = prev[j] + gapPenalty;
                int gapB = curr[j - 1] + gapPenalty;
                curr[j] = Math.min(match, Math.min(gapA, gapB));
            }
            System.arraycopy(curr, 0, prev, 0, prev.length);
        }
        return curr;
    }

    private static String repeatChar(char c, int count) {
        if (count <= 0) return "";
        char[] chars = new char[count];
        Arrays.fill(chars, c);
        return new String(chars);
    }

    private static AlignmentResult hirschberg(String s1, int s1s, int s1e, String s2, int s2s, int s2e) {
        int m = s1e - s1s;
        int n = s2e - s2s;

        // MODIFIED: Use the compatible repeatChar helper method
        if (m == 0) { return new AlignmentResult(n * gapPenalty, repeatChar('_', n), s2.substring(s2s, s2e)); }
        if (n == 0) { return new AlignmentResult(m * gapPenalty, s1.substring(s1s, s1e), repeatChar('_', m)); }
        if (m <= 2 || n <= 2) { return basicDP(s1.substring(s1s, s1e), s2.substring(s2s, s2e)); }

        int mid = s1s + m / 2;
        int[] fwd = computeScore(s1, s1s, mid, s2, s2s, s2e, false);
        int[] bwd = computeScore(s1, mid, s1e, s2, s2s, s2e, true);

        int split = 0;
        int minCost = Integer.MAX_VALUE;
        for (int j = 0; j <= n; j++) {
            int cost = fwd[j] + bwd[n - j];
            if (cost < minCost) {
                minCost = cost;
                split = s2s + j;
            }
        }

        AlignmentResult top = hirschberg(s1, s1s, mid, s2, s2s, split);
        AlignmentResult bot = hirschberg(s1, mid, s1e, s2, split, s2e);
        return new AlignmentResult(top.cost + bot.cost, top.alignedS1 + bot.alignedS1, top.alignedS2 + bot.alignedS2);
    }

    public static String generateString(String base, int[] indices) {
        StringBuilder current = new StringBuilder(base);
        for (int i : indices) if (i >= 0 && i < current.length()) current.insert(i + 1, current.toString());
        return current.toString();
    }

    private static long getAndResetPeakHeapUsage() {
        long peak = 0;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() == MemoryType.HEAP) {
                peak += pool.getPeakUsage().getUsed();
                pool.resetPeakUsage();
            }
        }
        return peak;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2) { System.err.println("Usage: java SequenceAlignmentEfficient <inputFile> <outputFile>"); return; }
        String inputFile = args[0];
        String outputFile = args[1];

        Map<Character, Integer> costsA = new HashMap<>(), costsC = new HashMap<>(), costsG = new HashMap<>(), costsT = new HashMap<>();
        costsA.put('A', 0); costsA.put('C', 110); costsA.put('G', 48); costsA.put('T', 94); mismatchCosts.put('A', costsA);
        costsC.put('A', 110); costsC.put('C', 0); costsC.put('G', 118); costsC.put('T', 48); mismatchCosts.put('C', costsC);
        costsG.put('A', 48); costsG.put('C', 118); costsG.put('G', 0); costsG.put('T', 110); mismatchCosts.put('G', costsG);
        costsT.put('A', 94); costsT.put('C', 48); costsT.put('G', 110); costsT.put('T', 0); mismatchCosts.put('T', costsT);

        String s1_base, s2_base="";
        ArrayList<Integer> s1_indices_list = new ArrayList<>(), s2_indices_list = new ArrayList<>();
        try (Scanner scanner = new Scanner(new File(inputFile))) {
            s1_base = scanner.nextLine();
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim(); if (line.isEmpty()) continue;
                try { s1_indices_list.add(Integer.parseInt(line)); } catch (NumberFormatException e) { s2_base = line; break; }
            }
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim(); if (line.isEmpty()) continue;
                try { s2_indices_list.add(Integer.parseInt(line)); } catch (NumberFormatException e) { /* ignore */ }
            }
        }
        String s1 = generateString(s1_base, s1_indices_list.stream().mapToInt(i->i).toArray());
        String s2 = generateString(s2_base, s2_indices_list.stream().mapToInt(i->i).toArray());

        getAndResetPeakHeapUsage();
        long startTime = System.nanoTime();
        AlignmentResult result = hirschberg(s1, 0, s1.length(), s2, 0, s2.length());
        long endTime = System.nanoTime();
        double durationMs = (endTime - startTime) / 1_000_000.0;
        double memoryUsedKB = getAndResetPeakHeapUsage() / 1024.0;

        try (PrintWriter writer = new PrintWriter(outputFile, "UTF-8")) {
            writer.println(result.cost);
            writer.println(result.alignedS1);
            writer.println(result.alignedS2);
            writer.println(durationMs);
            writer.println(memoryUsedKB);
        }
    }
}