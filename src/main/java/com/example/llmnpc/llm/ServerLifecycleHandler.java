package com.example.llmnpc.llm;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public class ServerLifecycleHandler {

    public static void register() {
        // Save conversations when server is stopping
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            System.out.println("Saving all NPC conversations...");
            ConversationManager.saveAllConversations();
            System.out.println("NPC conversations saved successfully!");
        });

        // Also save periodically while server is running
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Schedule periodic saves every 5 minutes
            new Thread(() -> {
                while (!server.isStopped()) {
                    try {
                        Thread.sleep(300000); // 5 minutes
                        ConversationManager.saveAllConversations();
                        System.out.println("Auto-saved NPC conversations");
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }).start();
        });
    }
}