package fr.arthagame.rottweilercompanions.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Config client : config/rottweilercompanions-client.toml */
public final class ClientConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue FORCE_FRENCH_MENU;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        FORCE_FRENCH_MENU = builder
                .comment("Affiche le menu du Rottweiler en francais, quelle que soit la langue du jeu.",
                        "false = le menu suit la langue du jeu (francais ou anglais).")
                .define("forceFrenchMenu", true);
        SPEC = builder.build();
    }

    private ClientConfig() {}
}
