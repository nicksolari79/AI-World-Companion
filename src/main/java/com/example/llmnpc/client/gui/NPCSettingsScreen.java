package com.example.llmnpc.client.gui;

import com.example.llmnpc.entity.PlayerNPCEntity;
import com.example.llmnpc.network.NPCSettingsPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class NPCSettingsScreen extends Screen {
    private final PlayerNPCEntity npc;
    private TextFieldWidget nameField;
    private ButtonWidget followButton;
    private ButtonWidget doneButton;

    private boolean following;
    private String npcName;

    public NPCSettingsScreen(PlayerNPCEntity npc) {
        super(Text.literal("NPC Settings"));
        this.npc = npc;
        this.following = npc.isFollowing();
        this.npcName = npc.getNpcName();
    }

    public static void open(PlayerNPCEntity npc) {
        MinecraftClient.getInstance().setScreen(new NPCSettingsScreen(npc));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - 60;

        // Name text field
        this.nameField = new TextFieldWidget(
                this.textRenderer,
                centerX - 100,
                startY,
                200,
                20,
                Text.literal("NPC Name")
        );
        this.nameField.setMaxLength(32);
        this.nameField.setText(this.npcName);
        this.addSelectableChild(this.nameField);

        // Follow toggle button
        this.followButton = ButtonWidget.builder(
                        Text.literal("Following: " + (following ? "ON" : "OFF")),
                        button -> {
                            this.following = !this.following;
                            button.setMessage(Text.literal("Following: " + (following ? "ON" : "OFF")));
                        }
                )
                .dimensions(centerX - 100, startY + 30, 200, 20)
                .build();
        this.addDrawableChild(this.followButton);

        // Done button
        this.doneButton = ButtonWidget.builder(
                        Text.literal("Done"),
                        button -> this.save()
                )
                .dimensions(centerX - 100, startY + 60, 200, 20)
                .build();
        this.addDrawableChild(this.doneButton);
    }

    private void save() {
        String newName = this.nameField.getText();

        // Send packet to server to update NPC
        NPCSettingsPacket.send(npc.getId(), newName, following);

        this.close();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        // Draw title
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                this.title,
                this.width / 2,
                this.height / 2 - 90,
                0xFFFFFF
        );

        // Draw "Name:" label
        context.drawTextWithShadow(
                this.textRenderer,
                "Name:",
                this.width / 2 - 100,
                this.height / 2 - 72,
                0xFFFFFF
        );

        // Render name field
        this.nameField.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}