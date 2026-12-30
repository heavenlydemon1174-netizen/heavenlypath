package com.heavenlypath.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HP di atas 40 ditampilkan sebagai bar angka, bukan ratusan hati. */
@Mixin(InGameHud.class)
public class InGameHudMixin {
    @ModifyVariable(method = "renderStatusBars", at = @At("STORE"), ordinal = 0, require = 0)
    private float heavenlypath$oneRow(float maxHealth) {
        return maxHealth > 40 ? 20 : maxHealth;
    }

    @Inject(method = "renderHealthBar", at = @At("HEAD"), cancellable = true)
    private void heavenlypath$bar(DrawContext ctx, PlayerEntity player, int x, int y, int lines, int regen,
                                  float maxHealth, int lastHealth, int health, int absorption,
                                  boolean blinking, CallbackInfo ci) {
        float max = player.getMaxHealth();
        if (max <= 40) return;
        int fill = (int) (79 * Math.min(1f, player.getHealth() / max));
        ctx.fill(x, y, x + 81, y + 9, 0xFF000000);
        ctx.fill(x + 1, y + 1, x + 1 + fill, y + 8, 0xFFC0202A);
        String text = (int) Math.ceil(player.getHealth()) + " / " + (int) max;
        if (absorption > 0) text += " +" + absorption;
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, text, x + 40, y + 1, 0xFFFFFF);
        ci.cancel();
    }
}
