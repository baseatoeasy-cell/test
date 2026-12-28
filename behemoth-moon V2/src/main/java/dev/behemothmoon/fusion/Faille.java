package dev.behemothmoon.fusion;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.advancement.ModTriggers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** v2.45.0 - one rift ({@link Failles}): it waits to be touched, lets three waves through, then closes and pays; left alone, it falls in on itself. */
public final class Faille extends Entity {

    public static final int ATTEND = 0, OUVRE = 1, COMBAT = 2, SOUFFLE = 3, FERME = 4, TOMBE = 5;
    public static final int VAGUES = 3, TEMPS = 3600, VIE = 6000;
    private static final EntityDataAccessor<String> MONDE = SynchedEntityData.defineId(Faille.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> CLAIR = SynchedEntityData.defineId(Faille.class, EntityDataSerializers.INT), FONCE = SynchedEntityData.defineId(Faille.class, EntityDataSerializers.INT),
            ETAT = SynchedEntityData.defineId(Faille.class, EntityDataSerializers.INT), VAGUE = SynchedEntityData.defineId(Faille.class, EntityDataSerializers.INT);
    private static final UUID VIES = UUID.fromString("3f0b7c5e-5a57-4b7b-8a2e-4c0f8f2a9d01"), COUPS = UUID.fromString("3f0b7c5e-5a57-4b7b-8a2e-4c0f8f2a9d02");

    private Failles.Monde monde;
    private int t, aVenir, total, temps, seuls;
    private boolean heraut;
    private final Set<UUID> sortis = new HashSet<>(), venus = new HashSet<>();
    private ServerBossEvent barre;
    /** Client: since when it has been in this state. */
    public int depuis;
    private int vu = -1;

    public Faille(EntityType<? extends Faille> type, Level l) {
        super(type, l);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(MONDE, "");
        entityData.define(CLAIR, 0xC060FF);
        entityData.define(FONCE, 0xFFFFFF);
        entityData.define(ETAT, ATTEND);
        entityData.define(VAGUE, 0);
    }

    void monde(Failles.Monde m) {
        monde = m;
        entityData.set(MONDE, m.id().toString());
        entityData.set(CLAIR, m.clair());
        entityData.set(FONCE, m.fonce());
    }

    public int clair() {
        return entityData.get(CLAIR);
    }

    public int fonce() {
        return entityData.get(FONCE);
    }

    public int etat() {
        return entityData.get(ETAT);
    }

    public int vague() {
        return entityData.get(VAGUE);
    }

    public int sortisVivants() {
        return sortis.size() + aVenir;
    }

    private Component nom() {
        return Failles.nom(monde.id());
    }

    private void etat(int e) {
        entityData.set(ETAT, e);
        t = 0;
    }

    @Override
    public boolean isPickable() {
        return etat() == ATTEND;
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand h) {
        if (!level().isClientSide && etat() == ATTEND && !p.isSpectator() && t > 10) {
            etat(OUVRE);
            level().playSound(null, blockPosition(), SoundEvents.PORTAL_TRIGGER, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** A blow opens it as well as a hand. */
    @Override
    public boolean skipAttackInteraction(Entity e) {
        if (e instanceof Player p) {
            interact(p, InteractionHand.MAIN_HAND);
        }
        return true;
    }

    private List<ServerPlayer> la() {
        return ((ServerLevel) level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < 48 * 48);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            depuis = vu == etat() ? depuis + 1 : 0;
            vu = etat();
            return;
        }
        ServerLevel w = (ServerLevel) level();
        if (monde == null) {
            discard();
            return;
        }
        t++;
        switch (etat()) {
            case ATTEND -> {
                if (t % 60 == 1) {
                    playSound(SoundEvents.PORTAL_AMBIENT, 1.2F, 0.7F);
                }
                if (t > VIE) {
                    etat(TOMBE);
                }
            }
            case OUVRE -> {
                if (t >= 40) {
                    vague(w, 1);
                }
            }
            case COMBAT -> combat(w);
            case SOUFFLE -> {
                if (t >= 80) {
                    vague(w, vague() + 1);
                }
            }
            case FERME -> {
                if (t == 40) {
                    payer(w);
                }
                if (t >= 70) {
                    discard();
                }
            }
            default -> {
                if (t >= 40) {
                    discard();
                }
            }
        }
    }

    private void vague(ServerLevel w, int n) {
        entityData.set(VAGUE, n);
        etat(COMBAT);
        int j = Math.max(1, la().size());
        total = aVenir = Math.min(16, 3 + 2 * n + 2 * (j - 1));
        heraut = n == VAGUES;
        temps = TEMPS;
        if (barre == null) {
            barre = new ServerBossEvent(nom(), couleur(), BossEvent.BossBarOverlay.NOTCHED_6);
        }
        playSound(SoundEvents.WARDEN_ROAR, 1.2F, 1.2F + 0.1F * n);
        for (ServerPlayer p : la()) {
            venus.add(p.getUUID());
            p.connection.send(new ClientboundSetTitlesAnimationPacket(6, 40, 14));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable(heraut ? "behemothmoon.faille.derniere" : "behemothmoon.faille.vague", n, VAGUES).withStyle(ChatFormatting.WHITE)));
            p.connection.send(new ClientboundSetTitleTextPacket(nom().copy().withStyle(x -> x.withColor(monde.clair()))));
        }
    }

    private BossEvent.BossBarColor couleur() {
        int h = Failles.couleurBarre(monde.clair());
        return h < 20 || h > 345 ? BossEvent.BossBarColor.RED : h < 70 ? BossEvent.BossBarColor.YELLOW : h < 165 ? BossEvent.BossBarColor.GREEN : h < 250 ? BossEvent.BossBarColor.BLUE : h < 300 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.PINK;
    }

    private void combat(ServerLevel w) {
        List<ServerPlayer> la = la();
        if (--temps <= 0) {
            for (ServerPlayer p : la) {
                p.displayClientMessage(Component.translatable("behemothmoon.faille.tombee", nom()).withStyle(ChatFormatting.RED), false);
            }
            etat(TOMBE);
            return;
        }
        if (aVenir > 0 && t % 12 == 0) {
            aVenir--;
            Mob m = sortir(w, heraut && aVenir == 0);
            if (m != null) {
                sortis.add(m.getUUID());
            }
        }
        if (t % 5 == 0) { // (before the count: a slime that splits is not beaten)
            for (var x : w.getEntitiesOfClass(Slime.class, getBoundingBox().inflate(48), x -> x.tickCount < 30 && !x.getTags().contains(Failles.MARQUE) && monde.monstres().containsKey(x.getType()))) {
                compter(x);
            }
        }
        if (t % 10 == 0) {
            sortis.removeIf(u -> !(w.getEntity(u) instanceof LivingEntity e) || !e.isAlive() && !(e instanceof Slime)); // (a slime is only gone once its pieces are there)
            for (UUID u : sortis) {
                if (w.getEntity(u) instanceof Mob m) {
                    if (m.distanceToSqr(this) > 44 * 44 || m.getY() < getY() - 24) { // (none gets lost)
                        m.teleportTo(getX(), getY() + 0.2, getZ());
                    }
                    if (m.getTarget() == null || !m.getTarget().isAlive()) {
                        la.stream().filter(p -> !p.getAbilities().invulnerable).min(java.util.Comparator.comparingDouble(m::distanceToSqr)).ifPresent(m::setTarget);
                    }
                }
            }
        }
        la.forEach(p -> {
            barre.addPlayer(p);
            venus.add(p.getUUID());
        });
        int n = sortis.size() + aVenir;
        barre.setProgress(Math.min(1, n / (float) Math.max(1, total)));
        if (t % 20 == 0) {
            barre.setName(Component.translatable("behemothmoon.faille.barre", nom(), vague(), VAGUES, temps / 1200, String.format("%02d", temps / 20 % 60)));
        }
        if (n == 0 && t > 20) {
            if (vague() >= VAGUES) {
                etat(FERME);
                playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 0.6F);
            } else {
                etat(SOUFFLE);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 2.0F, 0.7F);
            }
        }
    }

    /** Each second, from the world itself (far from everyone, a rift no longer lives): who has left sees it no more; and left alone, it falls. */
    boolean veiller() {
        List<ServerPlayer> la = la();
        if (barre != null) {
            new ArrayList<>(barre.getPlayers()).stream().filter(p -> isRemoved() || !la.contains(p)).forEach(barre::removePlayer);
        }
        if (isRemoved()) {
            return false;
        }
        seuls = la.isEmpty() && etat() >= OUVRE && etat() <= SOUFFLE ? seuls + 1 : 0;
        if (seuls >= 15) {
            for (UUID u : venus) {
                ServerPlayer p = level().getServer().getPlayerList().getPlayer(u);
                if (p != null) {
                    p.displayClientMessage(Component.translatable("behemothmoon.faille.tombee", nom()).withStyle(ChatFormatting.RED), false);
                }
            }
            discard();
            return false;
        }
        return true;
    }

    /** One more of its own: the pieces of a slime, what a piglin becomes. */
    void compter(LivingEntity e) {
        if (sortis.add(e.getUUID())) {
            e.addTag(Failles.MARQUE);
            if (e instanceof Mob m) {
                m.setPersistenceRequired();
            }
        }
    }

    private Mob sortir(ServerLevel w, boolean chef) {
        for (int essai = 0; essai < 10; essai++) {
            EntityType<?> type = chef && essai == 0 ? plusFort(w) : tirer();
            if (type == null || !(type.create(w) instanceof Mob m)) {
                continue;
            }
            double a = random.nextDouble() * Math.PI * 2;
            m.moveTo(getX() + Math.cos(a) * 0.8, getY() + 0.3, getZ() + Math.sin(a) * 0.8, random.nextFloat() * 360, 0);
            ForgeEventFactory.onFinalizeSpawn(m, w, w.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null, null);
            m.setPersistenceRequired();
            m.addTag(Failles.MARQUE);
            if (m instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin a2) { // (they are not here for long: they do not rot)
                a2.setImmuneToZombification(true);
            } else if (m instanceof net.minecraft.world.entity.monster.hoglin.Hoglin a2) {
                a2.setImmuneToZombification(true);
            }
            plus(m, Attributes.MAX_HEALTH, VIES, chef ? 4 : 0.25 + 0.25 * vague());
            plus(m, Attributes.ATTACK_DAMAGE, COUPS, chef ? 0.75 : 0.10 * vague());
            m.setHealth(m.getMaxHealth());
            if (chef) {
                m.setCustomName(Component.translatable("behemothmoon.faille.heraut", nom()).withStyle(x -> x.withColor(monde.clair())));
                m.setGlowingTag(true);
            }
            if (!w.addFreshEntity(m)) {
                continue;
            }
            if (!Failles.touchable(m)) { // (what nothing can beat would hold the rift open for ever)
                continue;
            }
            m.setDeltaMovement(Math.cos(a) * 0.35, 0.3, Math.sin(a) * 0.35);
            m.hasImpulse = true;
            w.sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY(0.5), m.getZ(), 24, 0.3, 0.6, 0.3, 0.05);
            w.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, net.minecraft.sounds.SoundSource.HOSTILE, 0.8F, chef ? 0.4F : 0.7F);
            return m;
        }
        return null;
    }

    private static void plus(Mob m, Attribute a, UUID id, double k) {
        var i = m.getAttribute(a);
        if (i != null && i.getModifier(id) == null) {
            i.addPermanentModifier(new AttributeModifier(id, "Rift", k, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private EntityType<?> tirer() {
        var l = monde.monstres().entrySet().stream().filter(x -> !Failles.INTOUCHABLES.contains(x.getKey())).toList();
        int n = random.nextInt(Math.max(1, l.stream().mapToInt(x -> Math.max(1, x.getValue())).sum()));
        for (var e : l) {
            n -= Math.max(1, e.getValue());
            if (n < 0) {
                return e.getKey();
            }
        }
        return null;
    }

    private EntityType<?> plusFort(ServerLevel w) {
        EntityType<?> k = null;
        float v = 0;
        for (EntityType<?> t : monde.monstres().keySet()) {
            if (t == EntityType.ENDERMAN && monde.monstres().size() > 1 || Failles.INTOUCHABLES.contains(t)) { // (he is at home in every world: not this one's herald)
                continue;
            }
            if (t.create(w) instanceof Mob m && m.getMaxHealth() > v) {
                v = m.getMaxHealth();
                k = t;
            }
        }
        return k;
    }

    /** What the world on the other side hides in its chests, and shards of the rift itself. */
    private void payer(ServerLevel w) {
        List<ServerPlayer> la = new ArrayList<>();
        for (UUID u : venus) {
            if (w.getPlayerByUUID(u) instanceof ServerPlayer p && p.distanceToSqr(this) < 96 * 96) {
                la.add(p);
            }
        }
        List<ItemStack> l = new ArrayList<>();
        int fois = 3 + Math.max(0, la.size() - 1);
        for (int i = 0, essais = 0; i < fois && essais < 30 && !monde.coffres().isEmpty(); essais++) {
            var id = monde.coffres().get(random.nextInt(monde.coffres().size()));
            try {
                LootParams.Builder b = new LootParams.Builder(w).withParameter(LootContextParams.ORIGIN, position());
                if (!la.isEmpty()) {
                    b.withParameter(LootContextParams.THIS_ENTITY, la.get(0)).withLuck(la.get(0).getLuck());
                }
                List<ItemStack> n = w.getServer().getLootData().getLootTable(id).getRandomItems(b.create(LootContextParamSets.CHEST));
                if (!n.isEmpty()) {
                    l.addAll(n);
                    i++;
                }
            } catch (RuntimeException e) { // (a table that asks for what we do not have)
                BehemothMoon.LOGGER.debug("[Behemoon] rift: {} {}", id, e.toString());
            }
        }
        l.add(new ItemStack(Fusions.objet("eclat_de_faille"), 2 + random.nextInt(3) + Math.max(0, la.size() - 1)));
        for (ItemStack s : l) {
            ItemEntity e = new ItemEntity(w, getX(), getY() + 1.6, getZ(), s);
            double a = random.nextDouble() * Math.PI * 2;
            e.setDeltaMovement(Math.cos(a) * 0.16, 0.28, Math.sin(a) * 0.16);
            e.setUnlimitedLifetime();
            w.addFreshEntity(e);
        }
        ExperienceOrb.award(w, position().add(0, 1.5, 0), 1500);
        w.sendParticles(new DustParticleOptions(new Vector3f((monde.clair() >> 16 & 255) / 255F, (monde.clair() >> 8 & 255) / 255F, (monde.clair() & 255) / 255F), 2), getX(), getY() + 1.8, getZ(), 80, 0.5, 1.2, 0.5, 0.2);
        playSound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.6F);
        BehemothMoon.LOGGER.debug("[Behemoon] rift of {} closed: {}", monde.id(), l);
        for (ServerPlayer p : la) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(6, 50, 20));
            p.connection.send(new ClientboundSetSubtitleTextPacket(nom()));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("behemothmoon.faille.fermee").withStyle(x -> x.withColor(monde.clair()))));
            ModTriggers.award(p, "faille");
            int n = Failles.fermee(p, monde.id());
            if (n >= 3) {
                ModTriggers.award(p, "faille_trois");
            }
            if (n >= 5) {
                ModTriggers.award(p, "faille_cinq");
            }
        }
    }

    @Override
    public void remove(RemovalReason r) {
        if (!level().isClientSide) {
            if (barre != null) {
                barre.removeAllPlayers();
            }
            for (UUID u : sortis) {
                if (((ServerLevel) level()).getEntity(u) instanceof Mob m) {
                    if (m instanceof Slime x) { // (dying, it would still split)
                        x.setSize(1, false);
                    }
                    ((ServerLevel) level()).sendParticles(ParticleTypes.REVERSE_PORTAL, m.getX(), m.getY(0.5), m.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
                    m.discard();
                }
            }
            sortis.clear();
        }
        super.remove(r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 160 * 160;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3, 48, 3);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag c) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag c) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
