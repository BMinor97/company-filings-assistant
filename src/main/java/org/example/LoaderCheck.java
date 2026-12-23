package org.example;

import java.io.IOException;

public class LoaderCheck {
    public static void main(String[] args) throws IOException {
        DocumentLoader loader = new DocumentLoader();

        checkFiling(loader, "filings/robinhood-2025.html", "Robinhood", "2025");
        checkFiling(loader, "filings/adobe-2025.html", "Adobe", "2025");
        checkFiling(loader, "filings/tesla-2025.html", "Tesla", "2025");
        checkFiling(loader, "filings/nike-2026.html", "Nike", "2026");
    }

    // Finds the three sections in one report and shows each one
    static void checkFiling(DocumentLoader loader, String filePath, String company, String year) throws IOException {
        String text = loader.readText(filePath);

        System.out.println("########## " + company + " " + year + " ##########");
        showSection("Business", loader.findSection(text, "item 1. business", "item 1a."));
        showSection("Risk Factors", loader.findSection(text, "item 1a.", "item 1b."));
        showSection("Management's Discussion", loader.findSection(text, "item 7.", "item 7a."));
    }

    // Prints a section's size, how it starts, and how it ends
    static void showSection(String name, String section) {
        System.out.println("===== " + name + " =====");
        System.out.println("Characters: " + section.length());

        int startPreviewEnd = Math.min(150, section.length());
        System.out.println("Starts with: " + section.substring(0, startPreviewEnd));

        int endPreviewStart = Math.max(0, section.length() - 150);
        System.out.println("Ends with: " + section.substring(endPreviewStart));
        System.out.println();
    }
}