package dev.behemothmoon.sorts;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.heritage.Heritages.Tenue;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** v2.46.0 - the five spells are entered in Iron's Spells' own register. Only touched when that mod is there. */
public final class Parchemins {

    private static final DeferredRegister<AbstractSpell> SORTS = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, BehemothMoon.MOD_ID);
    private static final Map<Tenue, RegistryObject<AbstractSpell>> PAR_BOSS = new EnumMap<>(Tenue.class);

    private Parchemins() {
    }

    public static void register(IEventBus bus) {
        un(Tenue.THALVEN, "thalven_moon", SortDeBoss.Lune::new);
        un(Tenue.KORVATH, "korvath_verdict", SortDeBoss.Verdict::new);
        un(Tenue.YSMERA, "ysmera_ray", SortDeBoss.Rayon::new);
        un(Tenue.LEGION, "legion_crescents", SortDeBoss.Croissants::new);
        un(Tenue.KHAR_ZUUL, "khar_zuul_black_sun", SortDeBoss.SoleilNoir::new);
        SORTS.register(bus);
    }

    private static void un(Tenue t, String id, Supplier<AbstractSpell> s) {
        PAR_BOSS.put(t, SORTS.register(id, s));
    }

    /** The scroll of this boss's spell, at this level. */
    public static ItemStack de(Tenue t, int niveau) {
        Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation("irons_spellbooks", "scroll"));
        ItemStack s = new ItemStack(i);
        ISpellContainer.createScrollContainer(PAR_BOSS.get(t).get(), niveau, s);
        return s;
    }

    public static AbstractSpell sort(Tenue t) {
        return PAR_BOSS.get(t).get();
    }

    public static List<ItemStack> tous() {
        List<ItemStack> l = new ArrayList<>();
        for (Tenue t : Tenue.values()) {
            for (int n = 1; n <= 3; n++) {
                l.add(de(t, n));
            }
        }
        return l;
    }
}
