package com.heavenlypath;

import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.UUID;

/** 8% monster muncul sebagai Spirit Beast yang jauh lebih kuat. */
public final class SpiritBeasts {
    public static void onLoad(Entity entity) {
        if (!(entity instanceof HostileEntity mob) || !mob.getCommandTags().add("hp_checked")) return;
        if (mob.getMaxHealth() > 100 || mob.getRandom().nextFloat() >= 0.08f) return;
        mob.addCommandTag("spirit_beast");
        boost(mob.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH), 3.0);
        boost(mob.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE), 0.6);
        boost(mob.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED), 0.15);
        mob.setHealth(mob.getMaxHealth());
        mob.setCustomName(Text.literal("Spirit ").append(mob.getType().getName()).formatted(Formatting.AQUA));
        mob.setCustomNameVisible(true);
    }

    private static void boost(EntityAttributeInstance inst, double amount) {
        if (inst == null) return;
        inst.addPersistentModifier(new EntityAttributeModifier(UUID.randomUUID(), "spirit_beast", amount,
                EntityAttributeModifier.Operation.MULTIPLY_BASE));
    }

    public static void onKilled(HostileEntity mob, ServerPlayerEntity killer) {
        mob.dropItem(ModContent.BEAST_CORE);
        mob.dropStack(new ItemStack(ModContent.SPIRIT_STONE, 2 + mob.getRandom().nextInt(4)));
        CultivationState.Data d = CultivationState.get(killer);
        if (d.awakened) Cultivation.addQi(killer, Realm.requiredQi(d.realm, d.stage) / 5);
    }
    private SpiritBeasts() {}
}
