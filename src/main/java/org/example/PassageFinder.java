package org.example;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PassageFinder {

    // Words so common they tell us nothing about what a question is about
    private static final Set<String> COMMON_WORDS = Set.of(
            "the", "a", "an", "and", "or", "of", "to", "in", "on", "for",
            "is", "are", "was", "were", "be", "it", "its", "this", "that",
            "what", "does", "do", "how", "why", "which", "who", "about",
            "with", "by", "as", "at", "from", "say", "says", "their", "they"
    );

    // Company names are skipped too: the company filter already picks the company,
    // so the name itself shouldn't add to a passage's score
    private static final Set<String> COMPANY_WORDS = Set.of(
            "robinhood", "adobe", "tesla", "nike"
    );

    private final List<Passage> passages;

    // Each passage's words, worked out once so we don't redo it for every question
    private final List<List<String>> passageWords = new ArrayList<>();

    // For each word: how many passages contain it at least once
    private final Map<String, Integer> passagesContaining = new HashMap<>();

    public PassageFinder(List<Passage> passages) {
        this.passages = passages;

        for (Passage passage : passages) {
            List<String> words = toWords(passage.text());
            passageWords.add(words);

            // Count each word once per passage, even if it appears many times
            Set<String> uniqueWords = new HashSet<>(words);
            for (String word : uniqueWords) {
                int oldCount = passagesContaining.getOrDefault(word, 0);
                passagesContaining.put(word, oldCount + 1);
            }
        }
    }

    // Searches every company's passages
    public List<ScoredPassage> findTop(String question, int howMany) {
        List<String> allCompanies = new ArrayList<>();
        List<ScoredPassage> top = findTop(question, howMany, allCompanies);
        return top;
    }

    // Searches only the given companies' passages (an empty list means all companies)
    public List<ScoredPassage> findTop(String question, int howMany, List<String> companies) {
        List<String> questionWords = toWords(question);

        List<ScoredPassage> scored = new ArrayList<>();
        for (int i = 0; i < passages.size(); i++) {
            Passage passage = passages.get(i);

            // Skip passages from companies the question isn't about
            if (!companies.isEmpty() && !companies.contains(passage.company())) {
                continue;
            }

            double score = score(passageWords.get(i), questionWords);
            scored.add(new ScoredPassage(passage, score));
        }

        // Highest score first
        scored.sort((a, b) -> Double.compare(b.score(), a.score()));

        int count = Math.min(howMany, scored.size());
        List<ScoredPassage> top = new ArrayList<>(scored.subList(0, count));
        return top;
    }

    // For each question word: (times it appears in this passage) x (how rare it is)
    private double score(List<String> words, List<String> questionWords) {
        double score = 0;

        for (String questionWord : questionWords) {
            int timesInPassage = 0;
            for (String word : words) {
                if (word.equals(questionWord)) {
                    timesInPassage = timesInPassage + 1;
                }
            }

            double rarity = rarity(questionWord);
            score = score + (timesInPassage * rarity);
        }

        return score;
    }

    // 0 if a word is in every passage, bigger the rarer it is
    private double rarity(String word) {
        int passagesWithWord = passagesContaining.getOrDefault(word, 0);
        if (passagesWithWord == 0) {
            return 0;
        }

        double ratio = (double) passages.size() / passagesWithWord;
        double rarity = Math.log(ratio);
        return rarity;
    }

    // Turns text into a list of simplified lowercase words, skipping common words and company names
    private List<String> toWords(String text) {
        String cleaned = text.toLowerCase().replaceAll("[^a-z0-9]", " ");
        String[] pieces = cleaned.split("\\s+");

        List<String> words = new ArrayList<>();
        for (String piece : pieces) {
            if (piece.isEmpty() || COMMON_WORDS.contains(piece) || COMPANY_WORDS.contains(piece)) {
                continue;
            }

            String simple = simplify(piece);
            words.add(simple);
        }
        return words;
    }

    // Treats singular and plural as the same word: "risks" becomes "risk"
    private String simplify(String word) {
        if (word.length() > 3 && word.endsWith("s") && !word.endsWith("ss")) {
            String withoutS = word.substring(0, word.length() - 1);
            return withoutS;
        }
        return word;
    }
}