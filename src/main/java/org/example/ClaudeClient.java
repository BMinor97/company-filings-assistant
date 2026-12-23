package org.example;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.Model;

import java.util.List;

public class ClaudeClient {

    // The rules Claude must follow when answering from the report
    private static final String RULES = """
            You answer questions about public companies using only the report excerpts you are given.
            Rules:
            1. Use only the excerpts. Do not use outside knowledge.
            2. After each fact, cite where it came from, like this: (Robinhood, 2025, Item 1A. Risk Factors).
            3. If the excerpts do not answer the question, say: "I don't know based on these filings."
            4. Explain what the filings say. Do not give investment advice.
            5. The user may ask follow-up questions. Use the earlier conversation to understand what they mean.
            6. Never mix up companies. Only say a company said something if it appears in that company's excerpt.
            """;

    // How many earlier back-and-forths to send with each question
    private static final int MAX_TURNS = 4;

    private final AnthropicClient client;

    public ClaudeClient() {
        client = AnthropicOkHttpClient.fromEnv();
    }

    // Asks Claude a question using only the given passages, plus the earlier conversation
    public String answerFromPassages(String question, List<ScoredPassage> passages, List<Turn> history) {
        // Build the excerpts and the new question
        StringBuilder prompt = new StringBuilder();
        prompt.append("Excerpts:\n\n");

        int number = 1;
        for (ScoredPassage result : passages) {
            Passage passage = result.passage();
            prompt.append("[" + number + "] " + passage.company() + ", " + passage.year() + ", " + passage.section() + "\n");
            prompt.append(passage.text() + "\n\n");
            number = number + 1;
        }

        prompt.append("Question: " + question);

        // Start the request with the model, length limit, and rules
        MessageCreateParams.Builder builder = MessageCreateParams.builder()
                .model(Model.CLAUDE_HAIKU_5_5)
                .maxTokens(2048L)
                .system(RULES);

        // Add only the most recent turns of the conversation
        int firstTurn = Math.max(0, history.size() - MAX_TURNS);
        List<Turn> recentTurns = history.subList(firstTurn, history.size());

        for (Turn turn : recentTurns) {
            builder.addUserMessage(turn.question());
            builder.addAssistantMessage(turn.answer());
        }

        // Add the new question with its excerpts last
        builder.addUserMessage(prompt.toString());

        MessageCreateParams request = builder.build();
        Message response = client.messages().create(request);
        String answer = extractText(response);
        return answer;
    }

    // Pulls the text out of Claude's reply
    private String extractText(Message response) {
        StringBuilder answer = new StringBuilder();
        for (ContentBlock block : response.content()) {
            if (block.isText()) {
                answer.append(block.asText().text());
            }
        }

        String answerText = answer.toString();
        return answerText;
    }
}