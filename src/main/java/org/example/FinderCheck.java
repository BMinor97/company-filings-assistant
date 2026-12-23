package org.example;

import java.io.IOException;
import java.util.List;

public class FinderCheck {
    public static void main(String[] args) throws IOException {
        DocumentLoader loader = new DocumentLoader();
        List<Passage> passages = loader.loadFiling("filings/robinhood-2025.html", "Robinhood", "2025");

        PassageFinder finder = new PassageFinder(passages);
        String question = "What risks does Robinhood face from cryptocurrency?";
        List<ScoredPassage> top = finder.findTop(question, 5);

        System.out.println("Question: " + question);
        System.out.println();

        for (ScoredPassage result : top) {
            String score = String.format("%.2f", result.score());
            System.out.println("Score: " + score + " | " + result.passage().section());

            String text = result.passage().text();
            int previewEnd = Math.min(200, text.length());
            System.out.println(text.substring(0, previewEnd));
            System.out.println("---");
        }
    }
}