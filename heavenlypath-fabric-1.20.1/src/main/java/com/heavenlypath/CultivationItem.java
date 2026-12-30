package com.heavenlypath;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class CultivationItem extends Item {
    public enum Type { MANUAL, QI_PILL, BEAST_CORE }
    private final Type type;

    public CultivationItem(Type type, Settings settings) {
        super(settings);
        this.type = type;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity p)) return TypedActionResult.success(stack);
        CultivationState.Data d = CultivationState.get(p);
        if (type == Type.MANUAL) {
            if (d.awakened) return TypedActionResult.pass(stack);
            d.awakened = true;
            CultivationState.of(p).markDirty();
            Cultivation.sync(p);
            p.sendMessage(Text.literal("Teknik dasar dipelajari. Tekan G untuk meditasi, B untuk breakthrough."), false);
        } else {
            if (!d.awakened) return TypedActionResult.fail(stack);
            int need = Realm.requiredQi(d.realm, d.stage);
            Cultivation.addQi(p, type == Type.QI_PILL ? Math.max(50, need / 4) : Math.max(25, need / 10));
        }
        if (!p.isCreative()) stack.decrement(1);
        return TypedActionResult.success(stack);
    }
}
