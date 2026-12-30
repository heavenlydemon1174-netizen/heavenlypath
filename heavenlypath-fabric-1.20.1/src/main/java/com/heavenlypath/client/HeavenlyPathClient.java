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
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class HeavenlyPathClient implements ClientModInitializer {
    private boolean awakened;
    private int realm, stage, qi;

    @Override
    public void onInitializeClient() {
        KeyBinding meditate = key("meditate", GLFW.GLFW_KEY_G);
        KeyBinding breakthrough = key("breakthrough", GLFW.GLFW_KEY_B);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (meditate.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.MEDITATE, PacketByteBufs.empty());
            while (breakthrough.wasPressed()) ClientPlayNetworking.send(HeavenlyPath.BREAKTHROUGH, PacketByteBufs.empty());
        });

        ClientPlayNetworking.registerGlobalReceiver(HeavenlyPath.SYNC, (client, handler, buf, sender) -> {
            boolean a = buf.readBoolean();
            int r = buf.readInt(), s = buf.readInt(), q = buf.readInt();
            client.execute(() -> { awakened = a; realm = r; stage = s; qi = q; });
        });

        HudRenderCallback.EVENT.register((ctx, delta) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!awakened || mc.options.hudHidden) return;
            int need = Realm.requiredQi(realm, stage);
            int width = (int) (100 * Math.min(1.0, qi / (double) need));
            ctx.drawTextWithShadow(mc.textRenderer, Realm.NAMES[realm] + " (" + Realm.STAGES[stage] + ")", 8, 8, 0xFFD700);
            ctx.fill(8, 20, 110, 28, 0xAA000000);
            ctx.fill(9, 21, 9 + width, 27, 0xFF33CCFF);
            ctx.drawTextWithShadow(mc.textRenderer, "Qi " + qi + " / " + need, 8, 31, 0xFFFFFF);
        });
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.heavenlypath." + name,
                InputUtil.Type.KEYSYM, code, "category.heavenlypath"));
    }
}
