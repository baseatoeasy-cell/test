package dev.thievestides.entity;

/** Client-side animation clock of a crew member. */
public final class CrewState {
    public int anim;
    public int start;

    /** @return true if the entity event was one of ours. */
    public boolean handle(byte event, int tickCount) {
        int id = event - Seafarer.EVENT_BASE;
        if (id < 1 || id > 15) return false;
        anim = id;
        start = tickCount;
        return true;
    }

    /** 0..1 while an animation plays, -1 otherwise. */
    public float progress(int tickCount, float partial) {
        if (anim == 0) return -1.0F;
        float p = (tickCount - start + partial) / Seafarer.duration(anim);
        if (p >= 1.0F || p < 0.0F) {
            anim = 0;
            return -1.0F;
        }
        return p;
    }
}
