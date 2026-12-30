package com.heavenlypath.client;

import com.heavenlypath.HeavenlyPath;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Menggambar pedang besar di bawah kaki pemain yang terbang. */
public final class FlyingSwordRenderer {
    private static final Map<UUID, ItemStack> flyers = new HashMap<>();

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(HeavenlyPath.FLYERS, (client, handler, buf, sender) -> {
            Map<UUID, ItemStack> next = new HashMap<>();
            int count = buf.readInt();
            for (int i = 0; i < count; i++) next.put(buf.readUuid(), buf.readItemStack());
            client.execute(() -> { flyers.clear(); flyers.putAll(next); });
        });

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            Vec3d camera = ctx.camera().getPos();
            MatrixStack m = ctx.matrixStack();
            for (PlayerEntity p : ctx.world().getPlayers()) {
                ItemStack sword = flyers.get(p.getUuid());
                if (sword == null) continue;
                Vec3d pos = p.getLerpedPos(ctx.tickDelta()).subtract(camera);
                m.push();
                m.translate(pos.x, pos.y - 0.15, pos.z);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-p.getYaw(ctx.tickDelta())));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90));
                m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-45));
                m.scale(2.2f, 2.2f, 2.2f);
                mc.getItemRenderer().renderItem(sword, ModelTransformationMode.FIXED,
                        WorldRenderer.getLightmapCoordinates(ctx.world(), p.getBlockPos()),
                        OverlayTexture.DEFAULT_UV, m, ctx.consumers(), ctx.world(), 0);
                m.pop();
            }
        });
    }
    private FlyingSwordRenderer() {}
}
