package org.example;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ChatApp {

    // The companies the app knows about
    private static final List<String> COMPANIES = List.of("Robinhood", "Adobe", "Tesla", "Nike");

    public static void main(String[] args) {
        // 1. Stop early if the key isn't set
        String key = System.getenv("ANTHROPIC_API_KEY");
        if (key == null || key.isBlank()) {
            System.out.println("ANTHROPIC_API_KEY isn't set. Add it as an environment variable and restart IntelliJ.");
            return;
        }

        // 2. Load all four reports into one list of passages
        List<Passage> passages = new ArrayList<>();
        try {
            DocumentLoader loader = new DocumentLoader();
            passages.addAll(loader.loadFiling("filings/robinhood-2025.html", "Robinhood", "2025"));
            passages.addAll(loader.loadFiling("filings/adobe-2025.html", "Adobe", "2025"));
            passages.addAll(loader.loadFiling("filings/tesla-2025.html", "Tesla", "2025"));
            passages.addAll(loader.loadFiling("filings/nike-2026.html", "Nike", "2026"));
        } catch (IOException e) {
            System.out.println("Couldn't read a report file:");
            System.out.println(e.getMessage());
            return;
        }
        PassageFinder finder = new PassageFinder(passages);
        ClaudeClient claude = new ClaudeClient();

        // 3. Keep track of the conversation
        List<Turn> history = new ArrayList<>();
        String lastQuestion = "";
        List<String> lastCompanies = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);

        System.out.println("Ask about the annual reports of Robinhood, Adobe, Tesla, or Nike. Type quit to stop.");

        // 4. Keep asking until the user types quit
        while (true) {
            System.out.println();
            System.out.print("You: ");
            String question = scanner.nextLine().trim();

            if (question.equalsIgnoreCase("quit")) {
                System.out.println("Goodbye.");
                break;
            }

            if (question.isEmpty()) {
                System.out.println("Please type a question.");
                continue;
            }

            // Which companies is this question about? If none are named, use the last question's
            List<String> companies = findCompanies(question);
            if (companies.isEmpty()) {
                companies = lastCompanies;
            }

            // Search with the last question too, so vague follow-ups still find the right passages
            String searchText = lastQuestion + " " + question;
            List<ScoredPassage> top = finder.findTop(searchText, 5, companies);

            try {
                String answer = claude.answerFromPassages(question, top, history);

                System.out.println();
                System.out.println("Claude: " + answer);
                System.out.println();
                System.out.println("Passages sent to Claude:");
                for (ScoredPassage result : top) {
                    String score = String.format("%.2f", result.score());
                    Passage passage = result.passage();
                    System.out.println("- " + passage.company() + " | " + passage.section() + " (score " + score + ")");
                }

                // Save this back-and-forth for the next question
                history.add(new Turn(question, answer));
                lastQuestion = question;
                lastCompanies = companies;
            } catch (Exception e) {
                System.out.println("Something went wrong talking to Claude:");
                System.out.println(e.getMessage());
            }
        }
    }

    // Returns the companies named in the text, for example "Adobe" in "What are Adobe's risks?"
    static List<String> findCompanies(String text) {
        String lowerText = text.toLowerCase();

        List<String> found = new ArrayList<>();
        for (String company : COMPANIES) {
            if (lowerText.contains(company.toLowerCase())) {
                found.add(company);
            }
        }
        return found;
    }
}