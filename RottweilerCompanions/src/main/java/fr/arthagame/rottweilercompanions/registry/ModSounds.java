package fr.arthagame.rottweilercompanions.registry;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, RottweilerCompanions.MOD_ID);

    /** Aboiement d'alerte / d'attaque, grave et puissant. */
    public static final RegistryObject<SoundEvent> BARK = register("entity.rottweiler.bark");
    /** Grognement sourd de menace. */
    public static final RegistryObject<SoundEvent> GROWL = register("entity.rottweiler.growl");
    /** Jappement de douleur. */
    public static final RegistryObject<SoundEvent> YELP = register("entity.rottweiler.yelp");
    /** Gémissement (blessé, mort). */
    public static final RegistryObject<SoundEvent> WHINE = register("entity.rottweiler.whine");
    /** « Bouf » grave et court, contenu (caresse, ordre reçu). */
    public static final RegistryObject<SoundEvent> WOOF = register("entity.rottweiler.woof");
    /** Halètement. */
    public static final RegistryObject<SoundEvent> PANT = register("entity.rottweiler.pant");
    /** Reniflement. */
    public static final RegistryObject<SoundEvent> SNIFF = register("entity.rottweiler.sniff");
    /** Gros soupir (couché, caresse). */
    public static final RegistryObject<SoundEvent> HUFF = register("entity.rottweiler.huff");

    /** Mastication / croquettes croquées. */
    public static final RegistryObject<SoundEvent> EAT = register("entity.rottweiler.eat");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(RottweilerCompanions.MOD_ID, name)));
    }

    private ModSounds() {}
}
