package org.example;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DocumentLoader {

    // The main job: turn one report file into a list of labeled chunks
    public List<Passage> loadFiling(String filePath, String company, String year) throws IOException {
        String text = readText(filePath);

        String business = findSection(text, "item 1. business", "item 1a.");
        String risks = findSection(text, "item 1a.", "item 1b.");
        String discussion = findSection(text, "item 7.", "item 7a.");

        List<Passage> passages = new ArrayList<>();
        passages.addAll(splitIntoPassages(business, company, year, "Item 1. Business"));
        passages.addAll(splitIntoPassages(risks, company, year, "Item 1A. Risk Factors"));
        passages.addAll(splitIntoPassages(discussion, company, year, "Item 7. Management's Discussion"));

        return passages;
    }

    // Reads the file and returns just the visible words
    public String readText(String filePath) throws IOException {
        File file = new File(filePath);
        Document page = Jsoup.parse(file, "UTF-8");
        page.select("[style*=display:none]").remove();
        String text = page.text();
        text = text.replace('\u00a0', ' ');
        text = text.replace("Table of Contents", " ");
        return text;
    }

    // Finds a section by its heading, preferring headings written in ALL CAPS
    public String findSection(String text, String startPhrase, String endPhrase) {
        // First try: real headings are usually in ALL CAPS, references in sentences aren't
        String upperStart = startPhrase.toUpperCase();
        String upperEnd = endPhrase.toUpperCase();
        String section = findBetween(text, text, upperStart, upperEnd);

        // Backup: ignore capitals, in case this report doesn't use ALL CAPS headings
        if (section.length() < 1000) {
            String lowerText = text.toLowerCase();
            section = findBetween(text, lowerText, startPhrase, endPhrase);
        }

        return section;
    }

    // Cuts out the text between the last "start" match and the last "end" match
    private String findBetween(String originalText, String searchText, String startPhrase, String endPhrase) {
        int start = searchText.lastIndexOf(startPhrase);
        int end = searchText.lastIndexOf(endPhrase);

        if (start == -1 || end == -1 || end <= start) {
            return "";
        }

        String section = originalText.substring(start, end);
        return section;
    }

    // Cuts one section into chunks of about 200 words, ending at sentence breaks
    public List<Passage> splitIntoPassages(String sectionText, String company, String year, String sectionName) {
        List<Passage> passages = new ArrayList<>();

        if (sectionText.isBlank()) {
            return passages;
        }

        // Split wherever a sentence ends: after . ! or ? followed by a space
        String[] sentences = sectionText.split("(?<=[.!?])\\s+");
        int targetWords = 200;

        List<String> currentSentences = new ArrayList<>();
        int currentWordCount = 0;
        int newSentences = 0;

        for (String sentence : sentences) {
            currentSentences.add(sentence);
            currentWordCount = currentWordCount + countWords(sentence);
            newSentences = newSentences + 1;

            if (currentWordCount >= targetWords) {
                // Save this chunk
                String chunkText = String.join(" ", currentSentences);
                passages.add(new Passage(company, year, sectionName, chunkText));

                // Start the next chunk fresh
                currentSentences = new ArrayList<>();
                currentWordCount = 0;
                newSentences = 0;

                // Carry the last sentence over, unless it's very long
                if (countWords(sentence) <= 50) {
                    currentSentences.add(sentence);
                    currentWordCount = countWords(sentence);
                }
            }
        }

        // Save whatever is left, if it has anything new in it
        if (newSentences > 0) {
            String chunkText = String.join(" ", currentSentences);
            passages.add(new Passage(company, year, sectionName, chunkText));
        }

        return passages;
    }

    // Counts the words in a piece of text
    private int countWords(String text) {
        String[] words = text.trim().split("\\s+");
        int count = words.length;
        return count;
    }
}