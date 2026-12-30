package com.heavenlypath.mixin;

import net.minecraft.entity.attribute.ClampedEntityAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Membuka batas vanilla 1024 HP. */
@Mixin(ClampedEntityAttribute.class)
public interface ClampedAttributeAccessor {
    @Mutable
    @Accessor("maxValue")
    void heavenlypath$setMaxValue(double value);
}
