package com.example.llmnpc.llm;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ConversationManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONVERSATIONS_DIR = new File("config/llmnpc/conversations");

    // In-memory cache: NPC UUID -> Player UUID -> Conversation History
    private static final Map<UUID, Map<UUID, List<Message>>> conversations = new ConcurrentHashMap<>();

    // Track when conversations were last saved
    private static final Map<String, Long> lastSaveTime = new ConcurrentHashMap<>();
    private static final long SAVE_INTERVAL = 30000; // Save every 30 seconds if modified

    static {
        CONVERSATIONS_DIR.mkdirs();
    }

    public static class Message {
        public final String role; // "user" or "assistant"
        public final String content;
        public final long timestamp;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static void addMessage(UUID npcId, UUID playerId, String role, String content) {
        conversations
                .computeIfAbsent(npcId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(playerId, k -> loadConversation(npcId, playerId))
                .add(new Message(role, content));

        // Schedule auto-save
        scheduleAutoSave(npcId, playerId);
    }

    public static List<Message> getHistory(UUID npcId, UUID playerId) {
        return conversations
                .computeIfAbsent(npcId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(playerId, k -> loadConversation(npcId, playerId));
    }

    public static JsonArray getHistoryAsJson(UUID npcId, UUID playerId, int maxMessages) {
        List<Message> history = getHistory(npcId, playerId);
        JsonArray array = new JsonArray();

        // Get the most recent messages up to maxMessages
        int startIndex = Math.max(0, history.size() - maxMessages);
        List<Message> recentHistory = history.subList(startIndex, history.size());

        for (Message msg : recentHistory) {
            JsonObject obj = new JsonObject();
            obj.addProperty("role", msg.role);
            obj.addProperty("content", msg.content);
            array.add(obj);
        }

        return array;
    }

    public static void clearHistory(UUID npcId, UUID playerId) {
        Map<UUID, List<Message>> npcConversations = conversations.get(npcId);
        if (npcConversations != null) {
            npcConversations.remove(playerId);
        }

        // Delete the file
        File file = getConversationFile(npcId, playerId);
        if (file.exists()) {
            file.delete();
        }
    }

    public static void clearAllHistory(UUID npcId) {
        conversations.remove(npcId);

        // Delete all files for this NPC
        File[] files = CONVERSATIONS_DIR.listFiles((dir, name) ->
                name.startsWith(npcId.toString()));
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
    }

    private static File getConversationFile(UUID npcId, UUID playerId) {
        return new File(CONVERSATIONS_DIR, npcId.toString() + "_" + playerId.toString() + ".json");
    }

    private static List<Message> loadConversation(UUID npcId, UUID playerId) {
        File file = getConversationFile(npcId, playerId);

        if (file.exists()) {
            try (FileReader reader = new FileReader(file)) {
                Type listType = new TypeToken<ArrayList<MessageData>>(){}.getType();
                List<MessageData> data = GSON.fromJson(reader, listType);

                if (data != null) {
                    List<Message> messages = new ArrayList<>();
                    for (MessageData md : data) {
                        messages.add(new Message(md.role, md.content));
                    }
                    return messages;
                }
            } catch (IOException e) {
                System.err.println("Failed to load conversation: " + e.getMessage());
            }
        }

        return new ArrayList<>();
    }

    private static void scheduleAutoSave(UUID npcId, UUID playerId) {
        String key = npcId.toString() + "_" + playerId.toString();
        long now = System.currentTimeMillis();
        Long lastSave = lastSaveTime.get(key);

        if (lastSave == null || (now - lastSave) > SAVE_INTERVAL) {
            saveConversation(npcId, playerId);
            lastSaveTime.put(key, now);
        }
    }

    public static void saveConversation(UUID npcId, UUID playerId) {
        List<Message> history = conversations
                .getOrDefault(npcId, Collections.emptyMap())
                .getOrDefault(playerId, Collections.emptyList());

        if (history.isEmpty()) {
            return;
        }

        File file = getConversationFile(npcId, playerId);

        try {
            file.getParentFile().mkdirs();

            // Convert to serializable format
            List<MessageData> data = new ArrayList<>();
            for (Message msg : history) {
                data.add(new MessageData(msg.role, msg.content, msg.timestamp));
            }

            try (FileWriter writer = new FileWriter(file)) {
                GSON.toJson(data, writer);
            }
        } catch (IOException e) {
            System.err.println("Failed to save conversation: " + e.getMessage());
        }
    }

    public static void saveAllConversations() {
        for (Map.Entry<UUID, Map<UUID, List<Message>>> npcEntry : conversations.entrySet()) {
            UUID npcId = npcEntry.getKey();
            for (UUID playerId : npcEntry.getValue().keySet()) {
                saveConversation(npcId, playerId);
            }
        }
    }

    // Data class for JSON serialization
    private static class MessageData {
        String role;
        String content;
        long timestamp;

        MessageData(String role, String content, long timestamp) {
            this.role = role;
            this.content = content;
            this.timestamp = timestamp;
        }
    }
}