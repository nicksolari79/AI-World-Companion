package com.example.llmnpc.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class LLMConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = new File("config/llmnpc.json");

    public String groqApiKey = "YOUR_API_KEY_HERE";
    public String model = "llama-3.1-8b-instant";
    public int maxTokens = 150;
    public double temperature = 0.7;

    private static LLMConfig instance;

    public static LLMConfig getInstance() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static LLMConfig load() {
        if (CONFIG_FILE.exists()) {
            try (FileReader reader = new FileReader(CONFIG_FILE)) {
                return GSON.fromJson(reader, LLMConfig.class);
            } catch (IOException e) {
                System.err.println("Failed to load LLM config, using defaults: " + e.getMessage());
            }
        }

        // Create default config
        LLMConfig config = new LLMConfig();
        config.save();
        return config;
    }

    public void save() {
        try {
            CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            System.err.println("Failed to save LLM config: " + e.getMessage());
        }
    }
}