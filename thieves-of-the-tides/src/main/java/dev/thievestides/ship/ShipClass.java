package dev.thievestides.ship;

/** Every kind of ship. The hull itself comes from the design file of the same id (see {@link ShipDesign}). */
public enum ShipClass {
    //                 id                   faction          len beam height   hp    speed  turn  grudge
    PIRATE_SLOOP("pirate_sloop", Faction.PIRATE, 19, 5, 7, 200.0F, 0.20, 3.0F, 3),
    PIRATE_BRIG("pirate_brig", Faction.PIRATE, 27, 7, 9, 400.0F, 0.18, 2.4F, 5),
    PIRATE_FRIGATE("pirate_frigate", Faction.PIRATE, 35, 9, 12, 700.0F, 0.17, 2.0F, 8),
    PIRATE_MAN_OF_WAR("pirate_man_of_war", Faction.PIRATE, 45, 11, 15, 1200.0F, 0.15, 1.6F, 15),
    MERCHANT_SHIP("merchant_ship", Faction.MERCHANT, 31, 9, 10, 350.0F, 0.16, 2.2F, 0),
    NAVY_FRIGATE("navy_frigate", Faction.NAVY, 35, 9, 12, 750.0F, 0.18, 2.1F, 0),
    NAVY_MAN_OF_WAR("navy_man_of_war", Faction.NAVY, 45, 11, 15, 1300.0F, 0.16, 1.7F, 0),
    /** The Lord of the Seas' own ship (Alexandre's build): never met by chance, only called up (/tides sealord ship). */
    SEA_LORD_SHIP("sea_lord_ship", Faction.PIRATE, 94, 23, 86, 3000.0F, 0.13, 1.1F, 30);

    public final String id;
    public final Faction faction;
    public final int length, beam, height;
    public final float maxHealth;
    public final double speed;
    public final float turnRate;
    /** Grudge points for sinking or capturing it (pirate ships only). */
    public final int grudgePoints;

    ShipClass(String id, Faction faction, int length, int beam, int height, float maxHealth, double speed, float turnRate, int grudgePoints) {
        this.id = id;
        this.faction = faction;
        this.length = length;
        this.beam = beam;
        this.height = height;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.turnRate = turnRate;
        this.grudgePoints = grudgePoints;
    }

    /** The Lord of the Seas' ship: the sea mans all her guns, her masts go one after the other. */
    public boolean isLords() {
        return this == SEA_LORD_SHIP;
    }

    public boolean isPirate() {
        return faction == Faction.PIRATE;
    }

    /** The pirate ship sent after a player, by grudge level (1-5). */
    public static ShipClass hunter(int level) {
        return switch (level) {
            case 1 -> PIRATE_SLOOP;
            case 2 -> PIRATE_BRIG;
            case 3, 4 -> PIRATE_FRIGATE;
            default -> PIRATE_MAN_OF_WAR;
        };
    }

    public static ShipClass byId(String id) {
        for (ShipClass c : values()) if (c.id.equals(id)) return c;
        return PIRATE_SLOOP;
    }
}
