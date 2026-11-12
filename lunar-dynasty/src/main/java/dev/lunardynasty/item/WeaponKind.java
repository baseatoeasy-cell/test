package dev.lunardynasty.item;

/**
 * The four weapons of each set. Damage shown in game = 1 + 5 (tier) + modifier.
 * <pre>
 *             Samurai Dynasty   Enderite (+1..+4)   Behemoth (Behemoth sword +8 over Netherite, then +1..+4)
 * wakizashi        7                 8                  16
 * katana           8                10                  18
 * naginata         8                11                  19
 * odachi           9                13                  21
 * </pre>
 * Attack speeds are the ones of Samurai Dynasty's Netherite versions.
 */
public enum WeaponKind {
    WAKIZASHI("wakizashi", 2, 10, -1.7F),
    KATANA("katana", 4, 12, -2.0F),
    NAGINATA("naginata", 5, 13, -2.7F),
    ODACHI("odachi", 7, 15, -2.4F);

    private final String id;
    private final int enderiteModifier;
    private final int behemothModifier;
    private final float attackSpeed;

    WeaponKind(String id, int enderiteModifier, int behemothModifier, float attackSpeed) {
        this.id = id;
        this.enderiteModifier = enderiteModifier;
        this.behemothModifier = behemothModifier;
        this.attackSpeed = attackSpeed;
    }

    public String id() {
        return id;
    }

    public int damageModifier(SamuraiTheme theme) {
        return theme == SamuraiTheme.ENDERITE ? enderiteModifier : behemothModifier;
    }

    public float attackSpeed() {
        return attackSpeed;
    }
}
