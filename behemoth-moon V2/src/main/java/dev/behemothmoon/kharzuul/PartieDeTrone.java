package dev.behemothmoon.kharzuul;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

/** One solid piece of the throne (a step, the seat, an armrest, the back): it is walked on, and touching it is speaking to him. */
public final class PartieDeTrone extends PartEntity<KharZuul> {

    /** Blocks, from the middle of the throne on the ground, +Z in front of him. */
    static final double[][] PIECES = {
            {-3.38, 0.0, -5.55, 3.38, 0.5, 4.80}, {-3.38, 0.0, -5.55, 3.38, 1.0, 3.78}, {-3.38, 0.0, -5.55, 3.38, 1.5, 2.80},
            {-1.70, 1.5, -2.90, 1.70, 3.2, 0.12}, {1.65, 1.5, -2.90, 2.76, 4.7, 0.22}, {-2.76, 1.5, -2.90, -1.65, 4.7, 0.22}, {-2.72, 1.5, -4.00, 2.72, 8.6, -2.90}};

    private final double[] piece;
    private boolean la;
    private AABB boite;

    PartieDeTrone(KharZuul roi, double[] piece) {
        super(roi);
        this.piece = piece;
    }

    /** At its place around the seat, or away with him when there is no throne. */
    void placer(Vec3 siege, float cap, boolean presente) {
        la = presente;
        if (!presente) {
            boite = null;
            setPos(getParent().position());
            return;
        }
        double r = Math.toRadians(cap), c = Math.cos(r), s = Math.sin(r);
        double x0 = 1.0E9, z0 = 1.0E9, x1 = -1.0E9, z1 = -1.0E9;
        for (int i = 0; i < 4; i++) {
            double x = piece[(i & 1) == 0 ? 0 : 3], z = piece[(i & 2) == 0 ? 2 : 5], u = x * c - z * s, v = x * s + z * c;
            x0 = Math.min(x0, u);
            x1 = Math.max(x1, u);
            z0 = Math.min(z0, v);
            z1 = Math.max(z1, v);
        }
        boite = new AABB(siege.x + x0, siege.y + piece[1], siege.z + z0, siege.x + x1, siege.y + piece[4], siege.z + z1);
        setPos((boite.minX + boite.maxX) / 2, boite.minY, (boite.minZ + boite.maxZ) / 2);
    }

    @Override
    protected AABB makeBoundingBox() {
        return boite != null ? boite : super.makeBoundingBox();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(0.1F, 0.1F);
    }

    @Override
    public boolean isPickable() {
        return la;
    }

    @Override
    public boolean canBeCollidedWith() {
        return la;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand) {
        if (la && hand == InteractionHand.MAIN_HAND) {
            // (the server does not know this piece by its number: the client says it himself)
            if (level().isClientSide) {
                Audience.demander(getParent());
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean is(Entity e) {
        return this == e || getParent() == e;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }
}
