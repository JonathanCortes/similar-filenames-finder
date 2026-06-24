package com.jonathan;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilenameMatcherTest {

    @TempDir
    Path tempDir;

    @Test
    void normalizeForComparison_removesTagsWhenEnabled() {
        String withTags = FilenameMatcher.normalizeForComparison("Movie [1080p] [x264].mkv", true);
        String withoutTags = FilenameMatcher.normalizeForComparison("Movie [1080p] [x264].mkv", false);

        assertEquals("movie", withTags);
        assertTrue(withoutTags.contains("1080p"));
        assertTrue(withoutTags.contains("x264"));
    }

    @Test
    void findCommonSimilarFiles_matchesAcrossThreeDirectories() throws IOException {
        Path d1 = Files.createDirectory(tempDir.resolve("d1"));
        Path d2 = Files.createDirectory(tempDir.resolve("d2"));
        Path d3 = Files.createDirectory(tempDir.resolve("d3"));

        Files.writeString(d1.resolve("The Office S01E01 [1080p].mkv"), "a");
        Files.writeString(d2.resolve("the.office.s01e01.avi"), "a");
        Files.writeString(d3.resolve("The Office - S01E01 [x265].mp4"), "a");

        Files.writeString(d1.resolve("unrelated-one.txt"), "x");
        Files.writeString(d2.resolve("totally-different.txt"), "x");
        Files.writeString(d3.resolve("another-file.txt"), "x");

        FilenameMatcher matcher = new FilenameMatcher(true, 0.70);
        List<FilenameMatcher.MatchGroup> groups = matcher.findCommonSimilarFiles(Arrays.asList(d1, d2, d3));

        assertFalse(groups.isEmpty());
        assertTrue(groups.stream().anyMatch(group ->
                group.matches.stream().anyMatch(match -> match.fileName.contains("Office"))));
    }

    @Test
    void findCommonSimilarFiles_returnsEmptyWhenNoCommonSimilarNames() throws IOException {
        Path d1 = Files.createDirectory(tempDir.resolve("x1"));
        Path d2 = Files.createDirectory(tempDir.resolve("x2"));

        Files.writeString(d1.resolve("alpha.txt"), "a");
        Files.writeString(d2.resolve("omega.txt"), "a");

        FilenameMatcher matcher = new FilenameMatcher(false, 0.95);
        List<FilenameMatcher.MatchGroup> groups = matcher.findCommonSimilarFiles(Arrays.asList(d1, d2));

        assertTrue(groups.isEmpty());
    }
}

