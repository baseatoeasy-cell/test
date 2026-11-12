package dev.lunardynasty.item;

import net.minecraft.ChatFormatting;

/** The two armor sets of the add-on. */
public enum SamuraiTheme {
    ENDERITE("enderite", ChatFormatting.DARK_AQUA, ChatFormatting.AQUA),
    BEHEMOTH("behemoth", ChatFormatting.DARK_PURPLE, ChatFormatting.LIGHT_PURPLE);

    private final String id;
    private final ChatFormatting color;
    private final ChatFormatting highlight;

    SamuraiTheme(String id, ChatFormatting color, ChatFormatting highlight) {
        this.id = id;
        this.color = color;
        this.highlight = highlight;
    }

    public String id() {
        return id;
    }

    public ChatFormatting color() {
        return color;
    }

    public ChatFormatting highlight() {
        return highlight;
    }

    public SamuraiArmorMaterial armorMaterial() {
        return this == ENDERITE ? SamuraiArmorMaterial.ENDERITE : SamuraiArmorMaterial.BEHEMOTH;
    }

    public SamuraiTier tier() {
        return this == ENDERITE ? SamuraiTier.ENDERITE : SamuraiTier.BEHEMOTH;
    }
}
