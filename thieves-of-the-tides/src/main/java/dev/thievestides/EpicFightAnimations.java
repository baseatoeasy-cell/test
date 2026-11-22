package dev.thievestides;

import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Our own Epic Fight animations, registered by reflection (Epic Fight stays optional):
 * {@code thieves_tides:biped/pistol_aim} (assets/thieves_tides/animmodels/animations/biped/pistol_aim.json), the
 * resting pose with the right arm raised straight ahead, used while a player aims the flintlock pistol.
 * Registered on both sides so the animation ids match between a server and its players.
 */
public final class EpicFightAnimations {
    /** AnimationAccessor of the pistol aim, or null without Epic Fight. */
    public static volatile Object pistolAim;

    private EpicFightAnimations() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded("epicfight")) return;
        try {
            Class<? extends Event> event = (Class<? extends Event>) Class.forName("yesman.epicfight.api.animation.AnimationManager$AnimationRegistryEvent");
            Method newBuilder = event.getMethod("newBuilder", String.class, Consumer.class);
            Method nextAccessor = Class.forName("yesman.epicfight.api.animation.AnimationManager$AnimationBuilder").getMethod("nextAccessor", String.class, Function.class);
            Class<?> accessor = Class.forName("yesman.epicfight.api.animation.AnimationManager$AnimationAccessor");
            Class<?> asset = Class.forName("yesman.epicfight.api.asset.AssetAccessor");
            Constructor<?> staticAnimation = Class.forName("yesman.epicfight.api.animation.types.StaticAnimation").getConstructor(boolean.class, accessor, asset);
            modBus.addListener(EventPriority.NORMAL, false, (Class) event, (Consumer<Event>) e -> {
                try {
                    newBuilder.invoke(e, ThievesTides.MODID, (Consumer<Object>) builder -> {
                        try {
                            pistolAim = nextAccessor.invoke(builder, "biped/pistol_aim", (Function<Object, Object>) acc -> {
                                try {
                                    Object biped = Class.forName("yesman.epicfight.gameasset.Armatures").getField("BIPED").get(null);
                                    return staticAnimation.newInstance(true, acc, biped);
                                } catch (ReflectiveOperationException x) {
                                    throw new IllegalStateException(x);
                                }
                            });
                        } catch (ReflectiveOperationException x) {
                            LogUtils.getLogger().warn("Thieves of the Tides: could not add the Epic Fight pistol aim", x);
                        }
                    });
                } catch (ReflectiveOperationException x) {
                    LogUtils.getLogger().warn("Thieves of the Tides: could not add the Epic Fight pistol aim", x);
                }
            });
        } catch (ReflectiveOperationException | LinkageError x) {
            LogUtils.getLogger().warn("Thieves of the Tides: Epic Fight animation API not found, the pistol uses the crossbow aim", x);
        }
    }
}
