package com.example.llmnpc.client.gui;

import com.example.llmnpc.entity.PlayerNPCEntity;
import com.example.llmnpc.llm.ConversationManager;
import com.example.llmnpc.network.NPCSettingsPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class NPCSettingsScreen extends Screen {
    private final PlayerNPCEntity npc;
    private TextFieldWidget nameField;
    private TextFieldWidget personalityField;
    private TextFieldWidget structureRadiusField;
    private ButtonWidget followButton;
    private ButtonWidget vulgarButton;
    private ButtonWidget alwaysRespondButton;
    private ButtonWidget structureAwarenessButton;
    private ButtonWidget clearHistoryButton;
    private ButtonWidget settingsButton;
    private ButtonWidget doneButton;

    private boolean following;
    private boolean vulgarAllowed;
    private boolean alwaysRespond;
    private boolean structureAware;
    private int structureRadius;
    private String npcName;
    private String personality;
    private boolean showSettings = false;

    public NPCSettingsScreen(PlayerNPCEntity npc) {
        super(Text.literal("NPC Settings"));
        this.npc = npc;
        this.following = npc.isFollowing();
        this.vulgarAllowed = npc.isVulgarAllowed();
        this.alwaysRespond = npc.isAlwaysRespond();
        this.structureAware = npc.isStructureAware();
        this.npcName = npc.getNpcName();
        this.personality = npc.getPersonality();
        this.structureRadius = npc.getStructureSearchRadius();
    }

    public static void open(PlayerNPCEntity npc) {
        MinecraftClient.getInstance().setScreen(new NPCSettingsScreen(npc));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = 20;
        int buttonWidth = 180;
        int smallButtonWidth = 87;
        int spacing = 22;

        // Name field
        this.nameField = new TextFieldWidget(
                this.textRenderer,
                centerX - 90,
                startY + 15,
                buttonWidth,
                18,
                Text.literal("NPC Name")
        );
        this.nameField.setMaxLength(32);
        this.nameField.setText(this.npcName);
        this.addSelectableChild(this.nameField);

        int yPos = startY + 38;

        // Follow toggle
        this.followButton = ButtonWidget.builder(
                        Text.literal("Follow: " + (following ? "ON" : "OFF")),
                        button -> {
                            this.following = !this.following;
                            button.setMessage(Text.literal("Follow: " + (following ? "ON" : "OFF")));
                        }
                )
                .dimensions(centerX - 90, yPos, buttonWidth, 18)
                .build();
        this.addDrawableChild(this.followButton);
        yPos += spacing;

        // Settings toggle
        this.settingsButton = ButtonWidget.builder(
                        Text.literal(showSettings ? "« Basic" : "Advanced »"),
                        button -> {
                            // Save current text field values before reinitializing
                            if (this.nameField != null) {
                                this.npcName = this.nameField.getText();
                            }
                            if (this.personalityField != null) {
                                this.personality = this.personalityField.getText();
                            }
                            if (this.structureRadiusField != null) {
                                try {
                                    this.structureRadius = Integer.parseInt(this.structureRadiusField.getText());
                                } catch (NumberFormatException e) {
                                    // Keep existing value
                                }
                            }
                            this.showSettings = !this.showSettings;
                            this.clearAndInit();
                        }
                )
                .dimensions(centerX - 90, yPos, buttonWidth, 18)
                .build();
        this.addDrawableChild(this.settingsButton);
        yPos += spacing;

        if (showSettings) {
            // Personality field
            this.personalityField = new TextFieldWidget(
                    this.textRenderer,
                    centerX - 90,
                    yPos + 10,
                    buttonWidth,
                    18,
                    Text.literal("Personality")
            );
            this.personalityField.setMaxLength(200);
            this.personalityField.setText(this.personality);
            this.addSelectableChild(this.personalityField);
            yPos += 30;

            // Two toggles side by side
            this.vulgarButton = ButtonWidget.builder(
                            Text.literal("Vulgar: " + (vulgarAllowed ? "Y" : "N")),
                            button -> {
                                this.vulgarAllowed = !this.vulgarAllowed;
                                button.setMessage(Text.literal("Vulgar: " + (vulgarAllowed ? "Y" : "N")));
                            }
                    )
                    .dimensions(centerX - 90, yPos, smallButtonWidth, 18)
                    .build();
            this.addDrawableChild(this.vulgarButton);

            this.alwaysRespondButton = ButtonWidget.builder(
                            Text.literal("Auto: " + (alwaysRespond ? "Y" : "N")),
                            button -> {
                                this.alwaysRespond = !this.alwaysRespond;
                                button.setMessage(Text.literal("Auto: " + (alwaysRespond ? "Y" : "N")));
                            }
                    )
                    .dimensions(centerX + 3, yPos, smallButtonWidth, 18)
                    .build();
            this.addDrawableChild(this.alwaysRespondButton);
            yPos += spacing;

            // Structure toggle and radius on same row
            this.structureAwarenessButton = ButtonWidget.builder(
                            Text.literal("Struct: " + (structureAware ? "Y" : "N")),
                            button -> {
                                this.structureAware = !this.structureAware;
                                button.setMessage(Text.literal("Struct: " + (structureAware ? "Y" : "N")));
                            }
                    )
                    .dimensions(centerX - 90, yPos, smallButtonWidth, 18)
                    .build();
            this.addDrawableChild(this.structureAwarenessButton);

            this.structureRadiusField = new TextFieldWidget(
                    this.textRenderer,
                    centerX + 3,
                    yPos,
                    smallButtonWidth,
                    18,
                    Text.literal("Radius")
            );
            this.structureRadiusField.setMaxLength(5);
            this.structureRadiusField.setText(String.valueOf(this.structureRadius));
            this.addSelectableChild(this.structureRadiusField);
            yPos += spacing;

            // Clear history button
            this.clearHistoryButton = ButtonWidget.builder(
                            Text.literal("Clear Memory").formatted(Formatting.RED),
                            button -> {
                                ConversationManager.clearAllHistory(npc.getUuid());
                                if (this.client != null && this.client.player != null) {
                                    this.client.player.sendMessage(
                                            Text.literal("Cleared memory")
                                                    .formatted(Formatting.GREEN),
                                            false
                                    );
                                }
                            }
                    )
                    .dimensions(centerX - 90, yPos, buttonWidth, 18)
                    .build();
            this.addDrawableChild(this.clearHistoryButton);
            yPos += spacing;
        }

        // Done button
        this.doneButton = ButtonWidget.builder(
                        Text.literal("Save & Close"),
                        button -> this.save()
                )
                .dimensions(centerX - 90, yPos, buttonWidth, 18)
                .build();
        this.addDrawableChild(this.doneButton);
    }

    private void save() {
        // Get current values from text fields
        String newName = this.nameField != null ? this.nameField.getText() : this.npcName;
        String newPersonality = this.personality;
        if (this.personalityField != null) {
            newPersonality = this.personalityField.getText();
        }

        int newRadius = this.structureRadius;
        if (this.structureRadiusField != null) {
            try {
                newRadius = Integer.parseInt(this.structureRadiusField.getText());
                newRadius = Math.max(100, Math.min(10000, newRadius));
            } catch (NumberFormatException e) {
                newRadius = 1000;
            }
        }

        // Send packet with all current settings
        NPCSettingsPacket.send(
                npc.getId(),
                newName,
                following,
                newPersonality,
                vulgarAllowed,
                alwaysRespond,
                structureAware,
                newRadius
        );

        this.close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int startY = 20;

        // Title
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("NPC: " + npc.getNpcName()).formatted(Formatting.GOLD),
                centerX,
                8,
                0xFFFFFF
        );

        // Name label
        context.drawTextWithShadow(
                this.textRenderer,
                "Name:",
                centerX - 90,
                startY + 5,
                0xAAAAAA
        );

        this.nameField.render(context, mouseX, mouseY, delta);

        if (showSettings) {
            int yPos = startY + 82; // Position for personality label

            // Personality label
            context.drawTextWithShadow(
                    this.textRenderer,
                    "Personality:",
                    centerX - 90,
                    yPos,
                    0xAAAAAA
            );

            if (this.personalityField != null) {
                this.personalityField.render(context, mouseX, mouseY, delta);
            }

            // Radius label (next to the radius field)
            yPos = startY + 126; // Position for radius label
            context.drawTextWithShadow(
                    this.textRenderer,
                    "Radius:",
                    centerX + 3,
                    yPos,
                    0xAAAAAA
            );

            if (this.structureRadiusField != null) {
                this.structureRadiusField.render(context, mouseX, mouseY, delta);
            }
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.nameField.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.personalityField != null && this.personalityField.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.structureRadiusField != null && this.structureRadiusField.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (this.nameField.charTyped(chr, modifiers)) {
            return true;
        }
        if (this.personalityField != null && this.personalityField.charTyped(chr, modifiers)) {
            return true;
        }
        if (this.structureRadiusField != null && this.structureRadiusField.charTyped(chr, modifiers)) {
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Check text fields first
        boolean nameFieldClicked = this.nameField.mouseClicked(mouseX, mouseY, button);
        boolean personalityFieldClicked = this.personalityField != null && this.personalityField.mouseClicked(mouseX, mouseY, button);
        boolean radiusFieldClicked = this.structureRadiusField != null && this.structureRadiusField.mouseClicked(mouseX, mouseY, button);

        // Set focus
        this.nameField.setFocused(nameFieldClicked);
        if (this.personalityField != null) {
            this.personalityField.setFocused(personalityFieldClicked);
        }
        if (this.structureRadiusField != null) {
            this.structureRadiusField.setFocused(radiusFieldClicked);
        }

        if (nameFieldClicked || personalityFieldClicked || radiusFieldClicked) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}