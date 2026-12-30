package com.heavenlypath;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ExperienceDroppingBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.math.intprovider.UniformIntProvider;
import net.minecraft.world.gen.GenerationStep;

public final class ModContent {
    public static final Block SPIRIT_ORE = new ExperienceDroppingBlock(
            FabricBlockSettings.copyOf(Blocks.IRON_ORE).luminance(s -> 6), UniformIntProvider.create(2, 5));
    public static final Item SPIRIT_STONE = new Item(new Item.Settings());
    public static final Item CULTIVATION_MANUAL =
            new CultivationItem(CultivationItem.Type.MANUAL, new Item.Settings().maxCount(1));
    public static final Item QI_PILL = new CultivationItem(CultivationItem.Type.QI_PILL, new Item.Settings());
    public static final Item BEAST_CORE = new CultivationItem(CultivationItem.Type.BEAST_CORE, new Item.Settings());
    public static final Item BREAKTHROUGH_PILL =
            new CultivationItem(CultivationItem.Type.PLAIN, new Item.Settings().maxCount(16));
    public static final Item HEAVEN_TOKEN =
            new CultivationItem(CultivationItem.Type.TOKEN, new Item.Settings().maxCount(1));

    public static final Item THUNDER_SCROLL =
            new CultivationItem(CultivationItem.Type.SCROLL, new Item.Settings().maxCount(1));

    public static final Item GUARDIAN_BELL =
            new CultivationItem(CultivationItem.Type.BELL, new Item.Settings().maxCount(1));

    private static void item(String name, Item item) {
        Registry.register(Registries.ITEM, HeavenlyPath.id(name), item);
    }

    public static void register() {
        Registry.register(Registries.BLOCK, HeavenlyPath.id("spirit_ore"), SPIRIT_ORE);
        item("spirit_ore", new BlockItem(SPIRIT_ORE, new Item.Settings()));
        item("spirit_stone", SPIRIT_STONE);
        item("cultivation_manual", CULTIVATION_MANUAL);
        item("qi_pill", QI_PILL);
        item("beast_core", BEAST_CORE);
        item("breakthrough_pill", BREAKTHROUGH_PILL);
        item("thunder_scroll", THUNDER_SCROLL);
        item("heaven_token", HEAVEN_TOKEN);
        item("guardian_bell", GUARDIAN_BELL);
        Registry.register(Registries.FEATURE, HeavenlyPath.id("ancient_ruin"), new AncientRuinFeature());
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.SURFACE_STRUCTURES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, HeavenlyPath.id("ancient_ruin")));

        Registry.register(Registries.ITEM_GROUP, HeavenlyPath.id("main"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.heavenlypath"))
                .icon(() -> new ItemStack(CULTIVATION_MANUAL))
                .entries((ctx, e) -> {
                    e.add(CULTIVATION_MANUAL); e.add(SPIRIT_ORE); e.add(SPIRIT_STONE);
                    e.add(QI_PILL); e.add(BEAST_CORE); e.add(BREAKTHROUGH_PILL); e.add(THUNDER_SCROLL); e.add(HEAVEN_TOKEN); e.add(GUARDIAN_BELL);
                }).build());

        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, HeavenlyPath.id("spirit_ore")));
    }
    private ModContent() {}
}
