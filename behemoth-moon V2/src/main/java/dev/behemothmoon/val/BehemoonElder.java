package dev.behemothmoon.val;

import dev.behemothmoon.creature.BehemoonCreature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * v2.35.0 - what the Val's two elders share: nothing hurts them, nothing pushes them, they keep to their place, and they
 * talk (Causerie) - the server knows who talks to them and where each one is in the conversation.
 */
public abstract class BehemoonElder extends BehemoonCreature {

    /** Who is talking to him: the page each one is on, until when he counts as present. */
    protected final Map<UUID, String> guests = new HashMap<>();

    protected BehemoonElder(EntityType<? extends BehemoonCreature> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static BehemoonElder near(Level level, BlockPos pos, double r) {
        for (BehemoonElder e : level.getEntitiesOfClass(BehemoonElder.class, new AABB(pos).inflate(r))) {
            return e;
        }
        return null;
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
    }

    @Override
    public boolean canBeLeashed(Player p) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? talk(player) : InteractionResult.PASS;
    }

    InteractionResult talk(Player player) {
        if (player instanceof ServerPlayer sp && !sp.isSpectator()) {
            welcome(sp);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    protected boolean near(Player p) {
        return p.level() == level() && p.distanceToSqr(this) < 64.0;
    }

    /** Someone comes to him: the first page. */
    protected abstract void welcome(ServerPlayer p);

    /** An answer chosen on the page he was shown; anything not offered there is ignored. */
    protected abstract void answer(ServerPlayer p, String choice);

    /** The conversation is closed (Escape, distance, disconnection). */
    protected void farewell(UUID who) {
        guests.remove(who);
    }

    protected void loop(String clip) {
        if (!clip().equals(clip) || !clipLoops()) {
            play(clip, true);
        }
    }

    protected boolean done() {
        return clipLoops() || clipTime() >= species().duration(clip());
    }

    /** Walks to a point at his own pace; true once there. */
    protected boolean go(Vec3 to, double near) {
        if (position().distanceToSqr(to) <= near * near) {
            getNavigation().stop();
            return true;
        }
        if (tickCount % 10 == 0 || getNavigation().isDone()) {
            getNavigation().moveTo(to.x, to.y, to.z, walkModifier());
        }
        return false;
    }

    protected void hold(float yaw) {
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }
}
