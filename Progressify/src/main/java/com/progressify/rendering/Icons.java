package com.progressify.rendering;

import java.util.Map;

public final class Icons {
    private static final Map<String, String> GLYPHS = Map.ofEntries(
        Map.entry("COMPASS", "\uD83E\uDDED"),
        Map.entry("NETHERITE_PICKAXE", "\u26CF"),
        Map.entry("IRON_PICKAXE", "\u26CF"),
        Map.entry("DIAMOND_PICKAXE", "\u26CF"),
        Map.entry("STONE_PICKAXE", "\u26CF"),
        Map.entry("WOODEN_PICKAXE", "\u26CF"),
        Map.entry("GOLDEN_PICKAXE", "\u26CF"),
        Map.entry("GOLDEN_CARROT", "\uD83E\uDD55"),
        Map.entry("CARROT", "\uD83E\uDD55"),
        Map.entry("POTATO", "\uD83E\uDD54"),
        Map.entry("NETHERITE_SWORD", "\uD83D\uDDE1"),
        Map.entry("IRON_SWORD", "\uD83D\uDDE1"),
        Map.entry("DIAMOND_SWORD", "\uD83D\uDDE1"),
        Map.entry("CRAFTING_TABLE", "\uD83D\uDEE0"),
        Map.entry("EMERALD", "\uD83D\uDCB0"),
        Map.entry("BEACON", "\uD83D\uDD06"),
        Map.entry("LEATHER_BOOTS", "\uD83E\uDD7E"),
        Map.entry("DIAMOND_BOOTS", "\uD83E\uDD7E"),
        Map.entry("IRON_BOOTS", "\uD83E\uDD7E"),
        Map.entry("GOLDEN_BOOTS", "\uD83E\uDD7E"),
        Map.entry("NETHERITE_BOOTS", "\uD83E\uDD7E"),
        Map.entry("OAK_LOG", "\uD83E\uDEB5"),
        Map.entry("SPRUCE_LOG", "\uD83E\uDEB5"),
        Map.entry("BIRCH_LOG", "\uD83E\uDEB5"),
        Map.entry("JUNGLE_LOG", "\uD83E\uDEB5"),
        Map.entry("IRON_CHESTPLATE", "\uD83D\uDEE1"),
        Map.entry("DIAMOND_CHESTPLATE", "\uD83D\uDEE1"),
        Map.entry("STONE", "\uD83E\uDEA8"),
        Map.entry("COAL_ORE", "\uD83E\uDEA8"),
        Map.entry("COPPER_ORE", "\uD83E\uDEA8"),
        Map.entry("IRON_ORE", "\uD83E\uDEA8"),
        Map.entry("GOLD_ORE", "\uD83E\uDEA8"),
        Map.entry("REDSTONE_ORE", "\uD83E\uDEA8"),
        Map.entry("LAPIS_ORE", "\uD83E\uDEA8"),
        Map.entry("GRANITE", "\uD83E\uDEA8"),
        Map.entry("DIORITE", "\uD83E\uDEA8"),
        Map.entry("GRAVEL", "\uD83E\uDEA8"),
        Map.entry("ANDESITE", "\uD83E\uDEA8"),
        Map.entry("OBSIDIAN", "\uD83E\uDEA8"),
        Map.entry("DIAMOND_ORE", "\uD83D\uDC8E"),
        Map.entry("DIAMOND", "\uD83D\uDC8E"),
        Map.entry("OAK_SAPLING", "\uD83C\uDF31"),
        Map.entry("WHEAT_SEEDS", "\uD83C\uDF3E"),
        Map.entry("WHEAT", "\uD83C\uDF3E"),
        Map.entry("MELON_SEEDS", "\uD83C\uDF49"),
        Map.entry("PUMPKIN_SEEDS", "\uD83C\uDF83"),
        Map.entry("PUMPKIN", "\uD83C\uDF83"),
        Map.entry("FISHING_ROD", "\uD83C\uDFA3"),
        Map.entry("ZOMBIE_HEAD", "\uD83E\uDDDF"),
        Map.entry("SKELETON_SKULL", "\uD83D\uDC80"),
        Map.entry("SPIDER_EYE", "\uD83D\uDD77"),
        Map.entry("CREEPER_HEAD", "\uD83D\uDC7E"),
        Map.entry("BLAZE_ROD", "\uD83D\uDD25"),
        Map.entry("STICK", "\uD83E\uDEB5"),
        Map.entry("CHEST", "\uD83D\uDCE6"),
        Map.entry("BUCKET", "\uD83E\uDEA3"),
        Map.entry("TORCH", "\uD83D\uDD25"),
        Map.entry("SHIELD", "\uD83D\uDEE1"),
        Map.entry("RED_BED", "\uD83D\uDECF"),
        Map.entry("WHITE_BED", "\uD83D\uDECF"),
        Map.entry("GOLD_INGOT", "\uD83E\uDE99"),
        Map.entry("IRON_INGOT", "\uD83E\uDE99"),
        Map.entry("EXPERIENCE_BOTTLE", "\u2697"),
        Map.entry("FURNACE", "\uD83D\uDD25"),
        Map.entry("CLOCK", "\uD83D\uDD70"),
        Map.entry("OAK_BOAT", "\u26F5"),
        Map.entry("TOTEM_OF_UNDYING", "\uD83E\uDDFF"),
        Map.entry("APPLE", "\uD83C\uDF4E"),
        Map.entry("GOLDEN_APPLE", "\uD83C\uDF4E"),
        Map.entry("BOW", "\uD83C\uDFF9"),
        Map.entry("ARROW", "\uD83C\uDFF9"),
        Map.entry("TRIDENT", "\uD83D\uDD31"),
        Map.entry("EGG", "\uD83E\uDD5A"),
        Map.entry("BONE", "\uD83E\uDEB4"),
        Map.entry("COOKED_BEEF", "\uD83E\uDD69"),
        Map.entry("GOLD_INGOT_COIN", "\uD83E\uDE99")
    );

    private Icons() {}

    public static String glyph(String material) {
        if (material == null) return null;
        return GLYPHS.get(material.toUpperCase());
    }

    public static boolean hasGlyph(String material) {
        return material != null && GLYPHS.containsKey(material.toUpperCase());
    }
}
