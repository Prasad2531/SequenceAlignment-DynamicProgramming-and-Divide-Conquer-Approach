import java.io.File;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.util.*;

public class SequenceAlignmentBasic {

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

        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                char a = s1.charAt(i - 1), b = s2.charAt(j - 1);
                int match = dp[i - 1][j - 1] + mismatchCosts.get(a).get(b);
                int gapA = dp[i - 1][j] + gapPenalty;
                int gapB = dp[i][j - 1] + gapPenalty;
                dp[i][j] = Math.min(match, Math.min(gapA, gapB));
            }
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
        if (args.length < 2) { System.err.println("Usage: java SequenceAlignmentBasic <inputFile> <outputFile>"); return; }

        Map<Character, Integer> costsA = new HashMap<>(), costsC = new HashMap<>(), costsG = new HashMap<>(), costsT = new HashMap<>();
        costsA.put('A', 0); costsA.put('C', 110); costsA.put('G', 48); costsA.put('T', 94); mismatchCosts.put('A', costsA);
        costsC.put('A', 110); costsC.put('C', 0); costsC.put('G', 118); costsC.put('T', 48); mismatchCosts.put('C', costsC);
        costsG.put('A', 48); costsG.put('C', 118); costsG.put('G', 0); costsG.put('T', 110); mismatchCosts.put('G', costsG);
        costsT.put('A', 94); costsT.put('C', 48); costsT.put('G', 110); costsT.put('T', 0); mismatchCosts.put('T', costsT);

        String s1_base, s2_base = "";
        ArrayList<Integer> s1_indices = new ArrayList<>(), s2_indices = new ArrayList<>();
        try (Scanner scanner = new Scanner(new File(args[0]))) {
            s1_base = scanner.nextLine();
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim(); if (line.isEmpty()) continue;
                try { s1_indices.add(Integer.parseInt(line)); } catch (NumberFormatException e) { s2_base = line; break; }
            }
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim(); if (line.isEmpty()) continue;
                try { s2_indices.add(Integer.parseInt(line)); } catch (NumberFormatException e) { /* ignore */ }
            }
        }

        String s1 = generateString(s1_base, s1_indices.stream().mapToInt(i->i).toArray());
        String s2 = generateString(s2_base, s2_indices.stream().mapToInt(i->i).toArray());

        getAndResetPeakHeapUsage();

        long startTime = System.nanoTime();
        AlignmentResult result = basicDP(s1, s2);
        long endTime = System.nanoTime();

        double durationMs = (endTime - startTime) / 1_000_000.0;
        double memoryUsedKB = getAndResetPeakHeapUsage() / 1024.0;

        try (PrintWriter writer = new PrintWriter(args[1], "UTF-8")) {
            writer.println(result.cost);
            writer.println(result.alignedS1);
            writer.println(result.alignedS2);
            writer.println(durationMs);
            writer.println(memoryUsedKB);
        }
    }
}