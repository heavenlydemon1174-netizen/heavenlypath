package com.heavenlypath.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class HudEditScreen extends Screen {
    private boolean dragging;
    private double offsetX, offsetY;

    public HudEditScreen() {
        super(Text.literal("Edit HUD"));
    }

    private int boxWidth() { return (int) (HeavenlyPathClient.WIDTH * HudConfig.scale); }
    private int boxHeight() { return (int) (HeavenlyPathClient.HEIGHT * HudConfig.scale); }

    private void clamp() {
        HudConfig.x = MathHelper.clamp(HudConfig.x, 0, Math.max(0, width - boxWidth()));
        HudConfig.y = MathHelper.clamp(HudConfig.y, 0, Math.max(0, height - boxHeight()));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        clamp();
        ctx.fill(HudConfig.x - 2, HudConfig.y - 2, HudConfig.x + boxWidth() + 2, HudConfig.y + boxHeight() + 2, 0x55FFFFFF);
        HeavenlyPathClient.drawHud(ctx);
        ctx.drawCenteredTextWithShadow(textRenderer, "Seret untuk memindahkan, scroll untuk ukuran", width / 2, height / 2 - 10, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, "R = reset, Esc = simpan", width / 2, height / 2 + 4, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= HudConfig.x && mouseX <= HudConfig.x + boxWidth()
                && mouseY >= HudConfig.y && mouseY <= HudConfig.y + boxHeight()) {
            dragging = true;
            offsetX = mouseX - HudConfig.x;
            offsetY = mouseY - HudConfig.y;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (!dragging) return false;
        HudConfig.x = (int) (mouseX - offsetX);
        HudConfig.y = (int) (mouseY - offsetY);
        clamp();
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        HudConfig.scale = MathHelper.clamp(HudConfig.scale + (float) Math.signum(amount) * 0.1f, 0.5f, 2.5f);
        clamp();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_R) {
            HudConfig.reset();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void removed() {
        HudConfig.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
