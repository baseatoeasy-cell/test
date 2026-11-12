// Compile-time stub of an Epic Fight class (signatures copied from Epic Fight 20.14.17).
// Not packaged: build.gradle excludes yesman/** from the jar; the real class comes from Epic Fight at runtime.
package yesman.epicfight.world.capabilities.entitypatch;

import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.model.Armature;

public abstract class LivingEntityPatch<T extends LivingEntity> {
    public Armature getArmature() {
        throw new UnsupportedOperationException("stub");
    }

    public boolean isFirstPerson() {
        throw new UnsupportedOperationException("stub");
    }
}
