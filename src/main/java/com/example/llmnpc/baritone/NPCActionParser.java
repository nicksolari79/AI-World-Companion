package com.example.llmnpc.baritone;

import com.example.llmnpc.entity.PlayerNPCEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses natural language responses from the AI and extracts actionable commands
 * that can be executed by Baritone or native NPC AI.
 */
public class NPCActionParser {

    // Patterns to detect action commands in AI responses
    private static final Pattern GOTO_PATTERN = Pattern.compile("\\[GOTO:([-\\d]+),([-\\d]+),([-\\d]+)\\]");
    private static final Pattern MINE_PATTERN = Pattern.compile("\\[MINE:([a-z_]+)\\]");
    private static final Pattern BUILD_PATTERN = Pattern.compile("\\[BUILD:([a-z_]+) at ([-\\d]+),([-\\d]+),([-\\d]+)\\]");
    private static final Pattern FOLLOW_PATTERN = Pattern.compile("\\[FOLLOW\\]");
    private static final Pattern STOP_PATTERN = Pattern.compile("\\[STOP\\]");

    /**
     * Parses AI response and executes any embedded action commands
     * Returns the response with action tags removed for display
     */
    public static String parseAndExecute(String aiResponse, PlayerNPCEntity npc, ServerPlayerEntity player) {
        String displayResponse = aiResponse;

        // Check for GOTO command
        Matcher gotoMatcher = GOTO_PATTERN.matcher(aiResponse);
        if (gotoMatcher.find()) {
            int x = Integer.parseInt(gotoMatcher.group(1));
            int y = Integer.parseInt(gotoMatcher.group(2));
            int z = Integer.parseInt(gotoMatcher.group(3));
            BlockPos target = new BlockPos(x, y, z);

            BaritoneController.navigateTo(npc, target);
            displayResponse = gotoMatcher.replaceAll(""); // Remove tag from display
        }

        // Check for MINE command
        Matcher mineMatcher = MINE_PATTERN.matcher(aiResponse);
        if (mineMatcher.find()) {
            String blockType = mineMatcher.group(1);
            BaritoneController.mineBlock(npc, blockType);
            displayResponse = mineMatcher.replaceAll("");
        }

        // Check for BUILD command
        Matcher buildMatcher = BUILD_PATTERN.matcher(aiResponse);
        if (buildMatcher.find()) {
            String blockType = buildMatcher.group(1);
            int x = Integer.parseInt(buildMatcher.group(2));
            int y = Integer.parseInt(buildMatcher.group(3));
            int z = Integer.parseInt(buildMatcher.group(4));
            BlockPos target = new BlockPos(x, y, z);

            BaritoneController.placeBlock(npc, blockType, target);
            displayResponse = buildMatcher.replaceAll("");
        }

        // Check for FOLLOW command
        Matcher followMatcher = FOLLOW_PATTERN.matcher(aiResponse);
        if (followMatcher.find()) {
            npc.setFollowing(true);
            displayResponse = followMatcher.replaceAll("");
        }

        // Check for STOP command
        Matcher stopMatcher = STOP_PATTERN.matcher(aiResponse);
        if (stopMatcher.find()) {
            BaritoneController.stopAllActions(npc);
            npc.setFollowing(false);
            displayResponse = stopMatcher.replaceAll("");
        }

        return displayResponse.trim();
    }

    /**
     * Generates the system prompt that teaches the AI how to use action commands
     */
    public static String getActionSystemPrompt() {
        return """
            
            === NPC ACTION COMMANDS ===
            You can perform physical actions by including special tags in your responses:
            
            Movement:
            - [GOTO:X,Y,Z] - Navigate to specific coordinates
            - [FOLLOW] - Start following the player
            - [STOP] - Stop all current actions
            
            Mining:
            - [MINE:block_type] - Mine the nearest block of that type (e.g., [MINE:iron_ore])
            
            Building:
            - [BUILD:block_type at X,Y,Z] - Place a block at coordinates (e.g., [BUILD:stone at 100,64,200])
            
            IMPORTANT RULES:
            1. Only use these commands when explicitly asked to perform an action
            2. Include the tag anywhere in your response - it will be hidden from the player
            3. You can combine speech with actions: "Sure, I'll go there! [GOTO:100,64,-50]"
            4. Always explain what you're doing in natural language too
            5. Use actual coordinates from the world context when available
            
            Examples:
            - Player: "Can you go to the village?" 
              You: "Of course! I'll head to the village now. [GOTO:245,64,-892]"
            
            - Player: "Follow me"
              You: "Sure thing, I'll follow you! [FOLLOW]"
            
            - Player: "Mine some iron"
              You: "I'll start mining iron ore for you. [MINE:iron_ore]"
            
            - Player: "Stop what you're doing"
              You: "Alright, stopping now. [STOP]"
            """;
    }
}