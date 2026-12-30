package dev.behemothmoon.alliances.goety;

import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.items.magic.MagicFocus;
import com.Polarice3.Goety.common.magic.Spell;
import com.Polarice3.Goety.common.magic.SpellStat;
import dev.behemothmoon.alliances.Alliances;
import dev.behemothmoon.alliances.Serviteurs;
import dev.behemothmoon.creature.BehemoonCreature;
import dev.behemothmoon.ronde.Soldats;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * v2.49.0 - the Scarlet Focus (Goety): while he carries it, the soul of each Legionnaire or Breaker he kills is kept, eight at most; cast from any wand,
 * the last one stands up again and fights for him five minutes, three at once. Sneaking, it calls them back to him.
 */
public final class FocusEcarlate extends MagicFocus {

    private FocusEcarlate() {
        super(new Releve());
    }

    public static void enregistrer() {
        Alliances.ITEMS.register("focus_ecarlate", FocusEcarlate::new);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        Alliances.lignes("focus_ecarlate", t, ChatFormatting.RED);
        super.appendHoverText(s, l, t, f);
    }

    public static final class Releve extends Spell {
        @Override
        public int defaultSoulCost() {
            return 60;
        }

        @Override
        public int defaultCastDuration() {
            return 40;
        }

        @Override
        public int defaultSpellCooldown() {
            return 200;
        }

        @Override
        public SoundEvent CastingSound() {
            return SoundEvents.EVOKER_PREPARE_SUMMON;
        }

        @Override
        public SpellType getSpellType() {
            return SpellType.NECROMANCY;
        }

        @Override
        public List<Enchantment> acceptedEnchantments() {
            return List.of();
        }

        @Override
        public boolean conditionsMet(ServerLevel w, LivingEntity who) {
            if (!(who instanceof ServerPlayer p) || p.isCrouching()) {
                return who instanceof ServerPlayer;
            }
            String non = Serviteurs.ames(p).isEmpty() ? "aucune" : Serviteurs.combien(p, true) >= Serviteurs.RELEVES ? "assez" : null;
            if (non != null) {
                p.displayClientMessage(Component.translatable("behemothmoon.alliances.focus." + non, Serviteurs.RELEVES).withStyle(ChatFormatting.RED), true);
            }
            return non == null;
        }

        @Override
        public void SpellResult(ServerLevel w, LivingEntity who, ItemStack baton, SpellStat st) {
            if (!(who instanceof ServerPlayer p)) {
                return;
            }
            if (p.isCrouching()) {
                for (Entity e : w.getAllEntities()) {
                    Vec3 v = Serviteurs.est(e) && p.getUUID().equals(((BehemoonCreature) e).owner) ? Soldats.place(w, e.getType(), p.position(), 4) : null;
                    if (v != null) {
                        e.moveTo(v.x, v.y, v.z, e.getYRot(), 0);
                        ((BehemoonCreature) e).setTarget(null);
                    }
                }
                return;
            }
            Serviteurs.relever(p, 1);
        }
    }
}
