package dev.behemothmoon.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * The Selenian Emissary: sent by the Great Guardian to the 25th Behemoth Moon a player fought since becoming a Master.
 * He came down in a turquoise meteorite with two Crescent explorers, and stays at its crater: he tells the story of
 * Behemoon, gives the Chronicles of Behemoon, and teaches how to craft the Star of Passage and build the altar that leads there.
 */
public class SelenianEmissary extends SelenianNpc {

    private static final DustParticleOptions TURQUOISE = new DustParticleOptions(new Vector3f(0.25F, 0.92F, 0.85F), 1.0F);

    public SelenianEmissary(EntityType<? extends SelenianEmissary> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void ambientParticles() {
        Level level = level();
        if (random.nextInt(3) == 0) {
            // the crystal of his staff and the light around him
            level.addParticle(TURQUOISE, getX() + (random.nextDouble() - 0.5) * 1.2, getY() + 0.2 + random.nextDouble() * 2.4,
                    getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.02, 0);
        }
        if (random.nextInt(14) == 0) {
            level.addParticle(ParticleTypes.END_ROD, getX() + (random.nextDouble() - 0.5), getY() + 2.6 + random.nextDouble() * 0.6,
                    getZ() + (random.nextDouble() - 0.5), 0, 0.01, 0);
        }
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        enforceMaxHealth(300.0); // the saved attribute of an older version must not win
    }
}
