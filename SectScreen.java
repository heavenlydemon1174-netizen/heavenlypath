package com.heavenlypath.client;

import com.heavenlypath.HeavenlyPath;
import com.heavenlypath.Sects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;

public class SectScreen extends Screen {
    private String shown = "";

    public SectScreen() {
        super(Text.literal("Sekte"));
    }

    private static String snapshot() {
        return HeavenlyPathClient.sect + ":" + HeavenlyPathClient.mission;
    }

    @Override
    protected void init() {
        shown = snapshot();
        if (HeavenlyPathClient.sect == 0) {
            for (int i = 1; i <= 3; i++) button(i - 1, Sects.NAMES[i] + " (" + Sects.BONUS[i] + ")", i);
        } else if (HeavenlyPathClient.mission == 0) {
            for (int i = 1; i <= 3; i++) button(i - 1, "Misi: " + Sects.MISSIONS[i], 10 + i);
        } else if (HeavenlyPathClient.mission == 3) {
            button(0, "Serahkan Batu Spiritual", 20);
        }
    }

    private void button(int row, String label, int action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeInt(action);
            ClientPlayNetworking.send(HeavenlyPath.SECT, buf);
        }).dimensions(width / 2 - 130, height / 2 - 20 + row * 24, 260, 20).build());
    }

    @Override
    public void tick() {
        if (!shown.equals(snapshot())) clearAndInit();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx);
        int sect = HeavenlyPathClient.sect;
        ctx.drawCenteredTextWithShadow(textRenderer, Sects.NAMES[sect], width / 2, height / 2 - 70, 0xFFD700);
        if (sect != 0) {
            int rep = HeavenlyPathClient.rep, m = HeavenlyPathClient.mission;
            ctx.drawCenteredTextWithShadow(textRenderer, Sects.RANKS[Sects.rank(rep)] + " | Reputasi " + rep,
                    width / 2, height / 2 - 56, 0xFFFFFF);
            String info = m == 0 || m == 3 ? Sects.MISSIONS[m]
                    : Sects.MISSIONS[m] + " (" + HeavenlyPathClient.progress + "/" + Sects.GOALS[m] + ")";
            ctx.drawCenteredTextWithShadow(textRenderer, info, width / 2, height / 2 - 42, 0x88FF88);
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean shouldPause() { return false; }
}
