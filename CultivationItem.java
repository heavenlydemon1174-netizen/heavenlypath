package com.heavenlypath;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Formatting;
import java.util.List;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class CultivationItem extends Item {
    public enum Type { MANUAL, QI_PILL, BEAST_CORE, SCROLL, TOKEN, PLAIN, BELL }
    private final Type type;

    public CultivationItem(Type type, Settings settings) {
        super(settings);
        this.type = type;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        String path = Registries.ITEM.getId(this).getPath();
        tooltip.add(Text.translatable("tooltip.heavenlypath." + path).formatted(Formatting.GRAY));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (type == Type.PLAIN) return TypedActionResult.pass(stack);
        if (!(user instanceof ServerPlayerEntity p)) return TypedActionResult.success(stack);
        if (type == Type.TOKEN) { // tidak habis dipakai
            if (p.getItemCooldownManager().isCoolingDown(this) || !ImmortalRealm.travel(p)) {
                return TypedActionResult.fail(stack);
            }
            p.getItemCooldownManager().set(this, 100);
            return TypedActionResult.success(stack);
        }
        if (type == Type.BELL) {
            if (!GateGuardian.summon(p)) return TypedActionResult.fail(stack);
            if (!p.isCreative()) stack.decrement(1);
            return TypedActionResult.success(stack);
        }
        CultivationState.Data d = CultivationState.get(p);
        if (type == Type.MANUAL) {
            if (d.awakened) return TypedActionResult.pass(stack);
            d.awakened = true;
            CultivationState.of(p).markDirty();
            Cultivation.sync(p);
            p.sendMessage(Text.literal("Teknik dasar dipelajari. Tekan G untuk meditasi, B untuk breakthrough."), false);
        } else if (type == Type.SCROLL) {
            if (!d.awakened || d.thunder) return TypedActionResult.fail(stack);
            d.thunder = true;
            CultivationState.of(p).markDirty();
            p.sendMessage(Text.literal("Teknik Petir Surgawi dipelajari! Tekan N."), false);
        } else {
            if (!d.awakened) return TypedActionResult.fail(stack);
            int need = Realm.requiredQi(d.realm, d.stage);
            int gain = type == Type.QI_PILL ? Math.max(50, need / 4) : Math.max(25, need / 10);
            if (type == Type.QI_PILL && d.sect == 3) gain = gain * 3 / 2;
            Cultivation.addQi(p, gain);
        }
        if (!p.isCreative()) stack.decrement(1);
        return TypedActionResult.success(stack);
    }
}
