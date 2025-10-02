package com.example.llmnpc.llm;

import com.example.llmnpc.config.LLMConfig;
import com.example.llmnpc.entity.PlayerNPCEntity;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonArray;
import net.minecraft.server.network.ServerPlayerEntity;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class GroqClient {
    private static final String API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private final HttpClient httpClient;
    private final LLMConfig config;

    // Calculate how many messages to include based on model context window
    private static final int MAX_HISTORY_MESSAGES = 100; // Can be increased if needed

    public GroqClient() {
        this.httpClient = HttpClient.newHttpClient();
        this.config = LLMConfig.getInstance();
    }

    public CompletableFuture<String> sendMessage(PlayerNPCEntity npc, ServerPlayerEntity player, String userMessage) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                UUID npcId = npc.getUuid();
                UUID playerId = player.getUuid();
                String npcName = npc.getNpcName();

                // Build the request body
                JsonObject requestBody = new JsonObject();
                requestBody.addProperty("model", config.model);
                requestBody.addProperty("max_tokens", config.maxTokens);
                requestBody.addProperty("temperature", config.temperature);

                // Add messages array
                JsonArray messages = new JsonArray();

                // System message with personality and context
                JsonObject systemMessage = new JsonObject();
                systemMessage.addProperty("role", "system");

                StringBuilder systemContent = new StringBuilder();
                systemContent.append("You are ").append(npcName).append(". ");

                // Add custom personality if set
                String customPersonality = npc.getPersonality();
                if (customPersonality != null && !customPersonality.isEmpty()) {
                    systemContent.append(customPersonality).append(" ");
                } else {
                    systemContent.append("You are helpful and conversational. ");
                }

                // Add content filter based on settings
                if (!npc.isVulgarAllowed()) {
                    systemContent.append("Keep your language appropriate and family-friendly. ");
                }

                systemContent.append("Keep responses concise (1-3 sentences unless asked for more detail). ");
                systemContent.append("Stay in character. You exist in the Minecraft world.\n\n");

                // Add world context
                systemContent.append("=== CURRENT WORLD STATE ===\n");
                systemContent.append(WorldContextProvider.getPlayerContext(player, npc));
                systemContent.append("\n\n");

                // Check if this is a recipe query and add recipe info
                String recipeContext = RecipeManager.getRecipeContext(userMessage);
                if (recipeContext != null) {
                    systemContent.append(recipeContext);
                    systemContent.append("\n\n");
                }

                // Add Minecraft knowledge
                systemContent.append("=== YOUR MINECRAFT KNOWLEDGE ===\n");
                systemContent.append(MinecraftKnowledge.getMinecraftContext());

                // Add action commands knowledge
                systemContent.append(com.example.llmnpc.baritone.NPCActionParser.getActionSystemPrompt());

                systemMessage.addProperty("content", systemContent.toString());
                messages.add(systemMessage);

                // Add conversation history (as many as possible while staying under token limit)
                JsonArray history = ConversationManager.getHistoryAsJson(npcId, playerId, MAX_HISTORY_MESSAGES);
                for (int i = 0; i < history.size(); i++) {
                    messages.add(history.get(i));
                }

                // Add current user message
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
                        String assistantResponse = message.get("content").getAsString();

                        // Save to conversation history
                        ConversationManager.addMessage(npcId, playerId, "user", userMessage);
                        ConversationManager.addMessage(npcId, playerId, "assistant", assistantResponse);

                        return assistantResponse;
                    }
                } else if (response.statusCode() == 401) {
                    return "Error: Invalid API key. Check your config file.";
                } else if (response.statusCode() == 429) {
                    return "The Groq API rate limit was hit. This is NOT a limit from this mod - it's from Groq's servers. Wait a few minutes and try again, or upgrade your Groq plan for higher limits.";
                }

                return "Error: Failed to get response (Status: " + response.statusCode() + ")";
            } catch (Exception e) {
                e.printStackTrace();
                return "Error: " + e.getMessage();
            }
        });
    }
}