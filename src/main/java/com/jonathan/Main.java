package com.jonathan;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        CliConfig config = CliConfig.parse(args);
        if (!config.valid) {
            printUsage();
            System.exit(1);
            return;
        }

        FilenameMatcher matcher = new FilenameMatcher(config.stripTags, config.threshold);
        List<FilenameMatcher.MatchGroup> groups = matcher.findCommonSimilarFiles(config.directories);

        if (groups.isEmpty()) {
            System.out.println("No similar file groups were found across all directories.");
            return;
        }

        System.out.println("Found " + groups.size() + " group(s) present in all directories:\n");
        for (int i = 0; i < groups.size(); i++) {
            FilenameMatcher.MatchGroup group = groups.get(i);
            System.out.println("Group " + (i + 1) + " (score: " + String.format("%.3f", group.averageScore) + ")");
            for (FilenameMatcher.FileMatch match : group.matches) {
                System.out.println("  " + match.directory + " -> " + match.fileName);
            }
            System.out.println();
        }
    }

    private static void printUsage() {
        System.out.println("Usage:");
        System.out.println("  java -jar similar-filenames-finder.jar [--strip-tags] [--threshold <0..1>] <dir1> <dir2> ... <dirN>");
        System.out.println();
        System.out.println("Notes:");
        System.out.println("  - Provide at least 2 directories.");
        System.out.println("  - --strip-tags removes [ ... ] from filenames before comparison.");
        System.out.println("  - --threshold defaults to 0.78.");
    }

    static class CliConfig {
        final boolean valid;
        final boolean stripTags;
        final double threshold;
        final List<Path> directories;

        private CliConfig(boolean valid, boolean stripTags, double threshold, List<Path> directories) {
            this.valid = valid;
            this.stripTags = stripTags;
            this.threshold = threshold;
            this.directories = directories;
        }

        static CliConfig parse(String[] args) {
            boolean stripTags = false;
            double threshold = 0.78;
            List<Path> directories = new ArrayList<>();

            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if ("--strip-tags".equals(arg)) {
                    stripTags = true;
                } else if ("--threshold".equals(arg)) {
                    if (i + 1 >= args.length) {
                        return new CliConfig(false, false, threshold, directories);
                    }
                    i++;
                    try {
                        threshold = Double.parseDouble(args[i]);
                    } catch (NumberFormatException e) {
                        return new CliConfig(false, false, threshold, directories);
                    }
                    if (threshold < 0.0 || threshold > 1.0) {
                        return new CliConfig(false, false, threshold, directories);
                    }
                } else {
                    directories.add(Path.of(arg));
                }
            }

            if (directories.size() < 2) {
                return new CliConfig(false, stripTags, threshold, directories);
            }

            return new CliConfig(true, stripTags, threshold, directories);
        }
    }
}
