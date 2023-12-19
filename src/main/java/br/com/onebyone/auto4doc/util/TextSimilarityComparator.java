package br.com.onebyone.auto4doc.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.similarity.LevenshteinDistance;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
public class TextSimilarityComparator {
    static final LevenshteinDistance LEVENSHTEIN_DISTANCE = new LevenshteinDistance();
    static final List<String> words = Arrays.asList("a", "o", "da", "do", "de", "das", "dos");

    public static double findSimilarity(String subject, String label) {
        double result = 1.0;
        if (!subject.equals(label)) {
            String cleaned = clean(label);
            double maxLength = Double.max(subject.length(), cleaned.length());
            if (maxLength > 0) {
                result = (maxLength - LEVENSHTEIN_DISTANCE.apply(subject, cleaned)) / maxLength;
            }
            if (result > 0.80) {
                log.info(String.format("Comparison between %s and %s was %,.2f", subject, cleaned, result));
            }
        }
        return result;
    }

    static String clean(String input) {
        List<String> strings = Arrays.stream(input.split(" ")).filter(it -> !words.contains(it)).collect(Collectors.toList());
        return String.join(" ", strings);
    }
}
