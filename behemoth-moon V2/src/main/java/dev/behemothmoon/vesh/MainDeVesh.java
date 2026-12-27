package dev.behemothmoon.vesh;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** The Hand of Vesh: what one points at, his fist strikes from the sky. It breaks no block. */
public final class MainDeVesh extends Item {

    static final int REPOS = 900;
    private static final double PORTEE = 48;

    MainDeVesh() {
        super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
    }

    @Override
    public boolean isFoil(ItemStack s) {
        return true;
    }

    /** Fifteen of his bearer's blows, 480 at least (three times what it was: Alexandre, 27/12). */
    static float degats(Player p) {
        var a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        return Math.max(480, 15 * (float) (a == null ? 1 : a.getValue()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        Vec3 o = p.getEyePosition(), d = p.getLookAngle();
        HitResult b = l.clip(new ClipContext(o, o.add(d.scale(PORTEE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 fin = b.getType() == HitResult.Type.MISS ? o.add(d.scale(PORTEE)) : b.getLocation();
        var e = ProjectileUtil.getEntityHitResult(l, p, o, fin, new AABB(o, fin).inflate(1.5), x -> x instanceof LivingEntity y && y.isAlive() && !x.isSpectator() && x != p, 0.6F);
        Vec3 c = e != null ? e.getEntity().position() : b.getType() == HitResult.Type.MISS ? null : fin;
        if (c == null) {
            if (!l.isClientSide) {
                p.displayClientMessage(Component.translatable("behemothmoon.vesh.main.loin", (int) PORTEE).withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.pass(s);
        }
        if (l instanceof ServerLevel w) {
            // (at the foot of what is pointed at, not in the air where it flies)
            HitResult sol = l.clip(new ClipContext(c.add(0, 0.6, 0), c.add(0, -5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Entity vise = e == null ? null : e.getEntity();
            Vec3 but = sol.getType() == HitResult.Type.MISS ? c : new Vec3(c.x, sol.getLocation().y, c.z);
            PoingDeVesh.tomber(w, but, p, degats(p));
            Siege.trace("main de Vesh sur " + (vise == null ? "le sol" : vise.getType().toShortString()));
            if (!p.getAbilities().instabuild) {
                p.getCooldowns().addCooldown(this, REPOS);
            }
        }
        p.swing(hand);
        return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("behemothmoon.vesh.main.a").withStyle(ChatFormatting.LIGHT_PURPLE));
        t.add(Component.translatable("behemothmoon.vesh.main.b").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("behemothmoon.vesh.main.c", REPOS / 20).withStyle(ChatFormatting.GRAY));
    }
}
