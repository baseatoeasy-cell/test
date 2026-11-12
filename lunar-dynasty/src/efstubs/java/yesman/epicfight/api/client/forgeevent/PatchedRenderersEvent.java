// Compile-time stub of an Epic Fight class (signatures copied from Epic Fight 20.14.17).
// Not packaged: build.gradle excludes yesman/** from the jar; the real class comes from Epic Fight at runtime.
package yesman.epicfight.api.client.forgeevent;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import yesman.epicfight.client.renderer.patched.entity.PatchedEntityRenderer;

public abstract class PatchedRenderersEvent extends Event implements IModBusEvent {
    public static class Modify extends PatchedRenderersEvent {
        @SuppressWarnings("rawtypes")
        public PatchedEntityRenderer get(EntityType<?> type) {
            throw new UnsupportedOperationException("stub");
        }
    }
}
