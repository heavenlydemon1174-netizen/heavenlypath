package com.heavenlypath.client;

import com.heavenlypath.HeavenlyPath;
import com.heavenlypath.Realm;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class HeavenlyPathClient implements ClientModInitializer {
    static final int WIDTH = 160, HEIGHT = 34;
    private static boolean awakened;
    private static int realm, stage, qi;
    static int sect, rep, mission, progress;

    @Override
    public void onInitializeClient() {
        KeyBinding meditate = key("meditate", GLFW.GLFW_KEY_G);
        KeyBinding breakthrough = key("breakthrough", GLFW.GLFW_KEY_B);

        KeyBinding palm = key("palm", GLFW.GLFW_KEY_V);
        KeyBinding sword = key("sword", GLFW.GLFW_KEY_R);
        KeyBinding editHud = key("edit_hud", GLFW.GLFW_KEY_H);
        KeyBinding sectMenu = key("sect", GLFW.GLFW_KEY_K);
        KeyBinding thunder = key("thunder", GLFW.GLFW_KEY_N);
        KeyBinding fly = key("fly", GLFW.GLFW_KEY_J);
        FlyingSwordRenderer.register();
        HudConfig.load();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (meditate.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.MEDITATE, PacketByteBufs.empty());
            while (breakthrough.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.BREAKTHROUGH, PacketByteBufs.empty());
            while (palm.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.PALM, PacketByteBufs.empty());
            while (sword.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.SWORD, PacketByteBufs.empty());
            while (sectMenu.wasPressed()) client.setScreen(new SectScreen());
            while (thunder.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.THUNDER, PacketByteBufs.empty());
            while (fly.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.FLY, PacketByteBufs.empty());
            while (editHud.wasPressed()) client.setScreen(new HudEditScreen());
        });

        ClientPlayNetworking.registerGlobalReceiver(HeavenlyPath.SYNC, (client, handler, buf, sender) -> {
            boolean a = buf.readBoolean();
            int r = buf.readInt(), s = buf.readInt(), q = buf.readInt();
            int se = buf.readInt(), re = buf.readInt(), mi = buf.readInt(), pr = buf.readInt();
            client.execute(() -> { awakened = a; realm = r; stage = s; qi = q; sect = se; rep = re; mission = mi; progress = pr; });
        });

        HudRenderCallback.EVENT.register((ctx, delta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!awakened || mc.options.hudHidden || mc.currentScreen instanceof HudEditScreen) return;
            drawHud(ctx);
        });
    }

    static void drawHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int need = Realm.requiredQi(realm, stage);
        int bar = (int) (100 * Math.min(1.0, qi / (double) need));
        ctx.getMatrices().push();
        ctx.getMatrices().translate(HudConfig.x, HudConfig.y, 0);
        ctx.getMatrices().scale(HudConfig.scale, HudConfig.scale, 1);
        ctx.drawTextWithShadow(mc.textRenderer, Realm.NAMES[realm] + " (" + Realm.STAGES[stage] + ")", 0, 0, 0xFFD700);
        ctx.fill(0, 12, 102, 20, 0xAA000000);
        ctx.fill(1, 13, 1 + bar, 19, 0xFF33CCFF);
        ctx.drawTextWithShadow(mc.textRenderer, "Qi " + qi + " / " + need, 0, 23, 0xFFFFFF);
        ctx.getMatrices().pop();
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.heavenlypath." + name,
                InputUtil.Type.KEYSYM, code, "category.heavenlypath"));
    }
}
