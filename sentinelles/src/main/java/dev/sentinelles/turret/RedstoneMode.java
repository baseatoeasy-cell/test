package dev.sentinelles.turret;

/** How a turret reacts to a redstone signal. */
public enum RedstoneMode {
    /** Always active. */
    IGNORE,
    /** Active only while powered. */
    ACTIVE_WITH_SIGNAL,
    /** Active only while NOT powered (a lever turns it off). */
    ACTIVE_WITHOUT_SIGNAL;

    public boolean allows(boolean powered) {
        return switch (this) {
            case IGNORE -> true;
            case ACTIVE_WITH_SIGNAL -> powered;
            case ACTIVE_WITHOUT_SIGNAL -> !powered;
        };
    }

    public RedstoneMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static RedstoneMode byIndex(int index) {
        return index >= 0 && index < values().length ? values()[index] : IGNORE;
    }
}
