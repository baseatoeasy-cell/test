package dev.thievestides.ship;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Every kind of ship: size, sails, armament, toughness and how much it angers the pirates when sunk. */
public enum ShipClass {
    //            id                    faction           len beam depth masts mastH sails  hp   speed  turn cannons decks quarter grudge
    PIRATE_SLOOP("pirate_sloop", Faction.PIRATE, 11, 5, 3, 1, 9, 2, 60, 0.20, 3.0F, 1, 1, 0, 3, 1),
    PIRATE_BRIG("pirate_brig", Faction.PIRATE, 16, 7, 4, 2, 12, 2, 140, 0.18, 2.4F, 3, 1, 2, 5, 2),
    PIRATE_FRIGATE("pirate_frigate", Faction.PIRATE, 22, 9, 5, 3, 15, 3, 260, 0.17, 2.0F, 4, 2, 3, 8, 3),
    PIRATE_MAN_OF_WAR("pirate_man_of_war", Faction.PIRATE, 28, 11, 6, 3, 18, 3, 420, 0.15, 1.6F, 5, 2, 3, 12, 4),
    MERCHANT_SHIP("merchant_ship", Faction.MERCHANT, 16, 7, 4, 2, 12, 2, 120, 0.16, 2.2F, 1, 1, 2, 0, 0),
    NAVY_FRIGATE("navy_frigate", Faction.NAVY, 22, 9, 5, 3, 15, 3, 280, 0.18, 2.1F, 4, 2, 3, 0, 0);

    public final String id;
    public final Faction faction;
    public final int length, beam, depth, masts, mastHeight, sailRows;
    public final float maxHealth;
    public final double speed;
    public final float turnRate;
    public final int cannonsPerSide, gunDecks, quarterDeck;
    /** Grudge points for sinking it (pirate ships only). */
    public final int grudgePoints;
    /** Minimum grudge level for pirates to send this ship hunting a player (0 = not a hunter). */
    public final int huntLevel;

    ShipClass(String id, Faction faction, int length, int beam, int depth, int masts, int mastHeight, int sailRows, float maxHealth,
              double speed, float turnRate, int cannonsPerSide, int gunDecks, int quarterDeck, int grudgePoints, int huntLevel) {
        this.id = id;
        this.faction = faction;
        this.length = length;
        this.beam = beam;
        this.depth = depth;
        this.masts = masts;
        this.mastHeight = mastHeight;
        this.sailRows = sailRows;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.turnRate = turnRate;
        this.cannonsPerSide = cannonsPerSide;
        this.gunDecks = gunDecks;
        this.quarterDeck = quarterDeck;
        this.grudgePoints = grudgePoints;
        this.huntLevel = huntLevel;
    }

    public Block hull() {
        return switch (this) {
            case PIRATE_SLOOP, PIRATE_BRIG -> Blocks.DARK_OAK_PLANKS;
            case PIRATE_FRIGATE, PIRATE_MAN_OF_WAR -> Blocks.DARK_OAK_PLANKS;
            case MERCHANT_SHIP -> Blocks.SPRUCE_PLANKS;
            case NAVY_FRIGATE -> Blocks.OAK_PLANKS;
        };
    }

    public Block trim() {
        return switch (this) {
            case PIRATE_SLOOP, PIRATE_BRIG -> Blocks.BLACK_TERRACOTTA;
            case PIRATE_FRIGATE -> Blocks.RED_TERRACOTTA;
            case PIRATE_MAN_OF_WAR -> Blocks.RED_NETHER_BRICKS;
            case MERCHANT_SHIP -> Blocks.YELLOW_TERRACOTTA;
            case NAVY_FRIGATE -> Blocks.BLUE_TERRACOTTA;
        };
    }

    public Block sail() {
        return switch (this) {
            case PIRATE_SLOOP, PIRATE_BRIG, PIRATE_MAN_OF_WAR -> Blocks.BLACK_WOOL;
            case PIRATE_FRIGATE -> Blocks.RED_WOOL;
            case MERCHANT_SHIP -> Blocks.WHITE_WOOL;
            case NAVY_FRIGATE -> Blocks.WHITE_WOOL;
        };
    }

    public Block flag() {
        return switch (faction) {
            case PIRATE -> Blocks.BLACK_WOOL;
            case MERCHANT -> Blocks.LIME_WOOL;
            case NAVY -> Blocks.BLUE_WOOL;
        };
    }

    public Block flagMark() {
        return switch (faction) {
            case PIRATE -> Blocks.WHITE_WOOL;
            case MERCHANT -> Blocks.YELLOW_WOOL;
            case NAVY -> Blocks.WHITE_WOOL;
        };
    }

    public boolean isPirate() {
        return faction == Faction.PIRATE;
    }

    public static ShipClass byId(String id) {
        for (ShipClass c : values()) if (c.id.equals(id)) return c;
        return PIRATE_SLOOP;
    }
}
