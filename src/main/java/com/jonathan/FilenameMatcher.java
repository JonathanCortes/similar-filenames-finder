package com.jonathan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class FilenameMatcher {
    private static final Pattern TAG_PATTERN = Pattern.compile("\\[[^]]*]");
    private static final Pattern NON_ALNUM_PATTERN = Pattern.compile("[^a-z0-9 ]");
    private static final Pattern MULTI_SPACE_PATTERN = Pattern.compile("\\s+");

    private final boolean stripTags;
    private final double threshold;

    public FilenameMatcher(boolean stripTags, double threshold) {
        this.stripTags = stripTags;
        this.threshold = threshold;
    }

    public List<MatchGroup> findCommonSimilarFiles(List<Path> directories) {
        validateDirectories(directories);

        List<List<FileEntry>> allDirectoryFiles = new ArrayList<>();
        for (Path directory : directories) {
            allDirectoryFiles.add(readFiles(directory, stripTags));
        }

        List<MatchGroup> results = new ArrayList<>();
        List<FileEntry> base = allDirectoryFiles.get(0);

        for (FileEntry baseEntry : base) {
            List<FileMatch> candidateMatches = new ArrayList<>();
            candidateMatches.add(new FileMatch(baseEntry.directory, baseEntry.fileName, 1.0));

            double totalScore = 1.0;
            boolean matchedAll = true;

            for (int i = 1; i < allDirectoryFiles.size(); i++) {
                FileEntry best = null;
                double bestScore = -1.0;

                for (FileEntry candidate : allDirectoryFiles.get(i)) {
                    double score = similarity(baseEntry.comparableName, candidate.comparableName);
                    if (score > bestScore) {
                        bestScore = score;
                        best = candidate;
                    }
                }

                if (best == null || bestScore < threshold) {
                    matchedAll = false;
                    break;
                }

                candidateMatches.add(new FileMatch(best.directory, best.fileName, bestScore));
                totalScore += bestScore;
            }

            if (matchedAll) {
                double averageScore = totalScore / candidateMatches.size();
                results.add(new MatchGroup(candidateMatches, averageScore));
            }
        }

        return deduplicateGroups(results);
    }

    static String normalizeForComparison(String fileName, boolean stripTags) {
        String stem = stripExtension(fileName);
        if (stripTags) {
            stem = TAG_PATTERN.matcher(stem).replaceAll(" ");
        }

        String normalized = stem.toLowerCase(Locale.ROOT).replace('_', ' ').replace('-', ' ').replace('.', ' ');
        normalized = NON_ALNUM_PATTERN.matcher(normalized).replaceAll(" ");
        normalized = MULTI_SPACE_PATTERN.matcher(normalized).replaceAll(" ").trim();
        return normalized;
    }

    static double similarity(String left, String right) {
        if (left.equals(right)) {
            return 1.0;
        }
        if (left.isEmpty() || right.isEmpty()) {
            return 0.0;
        }

        double charSimilarity = normalizedLevenshtein(left, right);
        double tokenSimilarity = tokenJaccard(left, right);
        return (0.65 * charSimilarity) + (0.35 * tokenSimilarity);
    }

    private static List<MatchGroup> deduplicateGroups(List<MatchGroup> groups) {
        Set<String> seenSignatures = new LinkedHashSet<>();
        List<MatchGroup> deduplicated = new ArrayList<>();

        for (MatchGroup group : groups) {
            List<String> names = new ArrayList<>();
            for (FileMatch match : group.matches) {
                names.add(match.fileName.toLowerCase(Locale.ROOT));
            }
            Collections.sort(names);
            String signature = String.join("|", names);

            if (!seenSignatures.contains(signature)) {
                seenSignatures.add(signature);
                deduplicated.add(group);
            }
        }

        return deduplicated;
    }

    private static String stripExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot <= 0) {
            return fileName;
        }
        return fileName.substring(0, lastDot);
    }

    private static List<FileEntry> readFiles(Path directory, boolean stripTags) {
        List<FileEntry> entries = new ArrayList<>();
        try {
            try (Stream<Path> stream = Files.walk(directory)) {
                stream
                    .filter(Files::isRegularFile)
                    .forEach(path -> {
                        String fileName = path.getFileName().toString();
                        String comparableName = normalizeForComparison(fileName, stripTags);
                        entries.add(new FileEntry(directory, fileName, comparableName));
                    });
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to read directory: " + directory, e);
        }
        return entries;
    }

    private static void validateDirectories(List<Path> directories) {
        if (directories == null || directories.size() < 2) {
            throw new IllegalArgumentException("At least 2 directories are required.");
        }

        for (Path directory : directories) {
            if (!Files.exists(directory) || !Files.isDirectory(directory)) {
                throw new IllegalArgumentException("Not a directory: " + directory);
            }
        }
    }

    private static double normalizedLevenshtein(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];

        for (int i = 0; i <= a.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int insertion = dp[i][j - 1] + 1;
                int deletion = dp[i - 1][j] + 1;
                int substitution = dp[i - 1][j - 1] + cost;
                dp[i][j] = Math.min(Math.min(insertion, deletion), substitution);
            }
        }

        int distance = dp[a.length()][b.length()];
        int maxLength = Math.max(a.length(), b.length());
        return 1.0 - ((double) distance / maxLength);
    }

    private static double tokenJaccard(String left, String right) {
        Set<String> leftTokens = tokenSet(left);
        Set<String> rightTokens = tokenSet(right);

        if (leftTokens.isEmpty() || rightTokens.isEmpty()) {
            return 0.0;
        }

        int intersection = 0;
        for (String token : leftTokens) {
            if (rightTokens.contains(token)) {
                intersection++;
            }
        }

        int union = leftTokens.size() + rightTokens.size() - intersection;
        if (union == 0) {
            return 0.0;
        }

        return (double) intersection / union;
    }

    private static Set<String> tokenSet(String value) {
        Set<String> tokens = new LinkedHashSet<>();
        for (String token : value.split(" ")) {
            if (!token.isEmpty()) {
                tokens.add(token);
            }
        }
        return tokens;
    }

    private record FileEntry(Path directory, String fileName, String comparableName) {
    }

    public static class FileMatch {
        public final Path directory;
        public final String fileName;
        public final double score;

        FileMatch(Path directory, String fileName, double score) {
            this.directory = directory;
            this.fileName = fileName;
            this.score = score;
        }
    }

    public static class MatchGroup {
        public final List<FileMatch> matches;
        public final double averageScore;

        MatchGroup(List<FileMatch> matches, double averageScore) {
            this.matches = matches;
            this.averageScore = averageScore;
        }
    }
}



