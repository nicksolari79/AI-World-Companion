package com.example.llmnpc.llm;

import com.example.llmnpc.config.LLMConfig;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonArray;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class GroqClient {
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private final HttpClient httpClient;
    private final LLMConfig config;

    public GroqClient() {
        this.httpClient = HttpClient.newHttpClient();
        this.config = LLMConfig.getInstance();
    }

    public CompletableFuture<String> sendMessage(String npcName, String userMessage, String conversationHistory) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Build the request body
                JsonObject requestBody = new JsonObject();
                requestBody.addProperty("model", config.model);
                requestBody.addProperty("max_tokens", config.maxTokens);
                requestBody.addProperty("temperature", config.temperature);

                // Add messages array
                JsonArray messages = new JsonArray();

                // System message to set NPC personality
                JsonObject systemMessage = new JsonObject();
                systemMessage.addProperty("role", "system");
                systemMessage.addProperty("content",
                        "You are " + npcName + ". You are helpful and conversational. " +
                                "Keep responses concise (1-3 sentences). Stay in character. You exist in the Minecraft world.");
                messages.add(systemMessage);

                // Add conversation history if exists
                if (conversationHistory != null && !conversationHistory.isEmpty()) {
                    JsonObject historyMessage = new JsonObject();
                    historyMessage.addProperty("role", "assistant");
                    historyMessage.addProperty("content", conversationHistory);
                    messages.add(historyMessage);
                }

                // User message
                JsonObject userMsg = new JsonObject();
                userMsg.addProperty("role", "user");
                userMsg.addProperty("content", userMessage);
                messages.add(userMsg);

                requestBody.add("messages", messages);

                // Create HTTP request
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(API_URL))
                        .header("Authorization", "Bearer " + config.groqApiKey)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                        .build();

                // Send request
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    // Parse response
                    JsonObject jsonResponse = JsonParser.parseString(response.body()).getAsJsonObject();
                    JsonArray choices = jsonResponse.getAsJsonArray("choices");
                    if (choices.size() > 0) {
                        JsonObject firstChoice = choices.get(0).getAsJsonObject();
                        JsonObject message = firstChoice.getAsJsonObject("message");
                        return message.get("content").getAsString();
                    }
                }

                return "Error: Failed to get response (Status: " + response.statusCode() + ")";
            } catch (Exception e) {
                e.printStackTrace();
                return "Error: " + e.getMessage();
            }
        });
    }
}