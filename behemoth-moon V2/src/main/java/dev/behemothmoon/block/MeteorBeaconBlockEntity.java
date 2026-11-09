package dev.behemothmoon.block;

import dev.behemothmoon.advancement.ModTriggers;
import dev.behemothmoon.entity.MeteorEntity;
import dev.behemothmoon.network.BeaconInfo;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pyramid rules (like the vanilla beacon): up to 4 layers of beacon base blocks under it.
 * <ul>
 *     <li>Layers -> range (16/24/32/40 blocks) and fire rate (every 3 / 2 / 1.5 / 1.2 s).</li>
 *     <li>Materials -> power: average of the pyramid blocks (iron 1, gold 1.25, emerald 1.5, diamond 2,
 *     netherite 3, Behemoth 4, other base blocks 1.25). Power multiplies the damage; from power 3 it shoots
 *     two monsters at once.</li>
 * </ul>
 * When active it shines a violet beam into the sky, and its falling stars leave from that beam.
 */
public class MeteorBeaconBlockEntity extends BlockEntity {

    /** Beam colour: the Behemoth Moon's violet. */
    public static final float[] BEAM_COLOR = {0.86F, 0.30F, 0.95F};
    private static final DustParticleOptions BEAM_DUST = new DustParticleOptions(new Vector3f(0.86F, 0.30F, 0.95F), 1.0F);

    private int layers = 0;
    private double power = 0.0;
    private int cooldown = 40;
    private boolean enabled = true;
    /** Sound switch of the menu: when off, the beacon and its stars make no sound. */
    private boolean silent = false;
    /** Free blocks above the beacon (1024 = open sky). Synced to clients for the beam. */
    private int beamHeight = 0;
    private final Map<Block, Integer> composition = new HashMap<>();

    public MeteorBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.METEOR_BEACON_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, MeteorBeaconBlockEntity beacon) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (level.getGameTime() % 80 == 0) {
            beacon.recompute();
        }
        if (!beacon.isActive()) {
            return;
        }
        if (--beacon.cooldown > 0) {
            return;
        }
        beacon.cooldown = beacon.fireInterval();
        beacon.fire(server, pos);
    }

    /** Client: violet motes drifting up the beam. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, MeteorBeaconBlockEntity beacon) {
        if (!beacon.isActive() || level.random.nextInt(3) != 0) {
            return;
        }
        double y = pos.getY() + 1.0 + level.random.nextDouble() * Math.min(10, Math.max(1, beacon.beamHeight));
        level.addParticle(level.random.nextBoolean() ? ParticleTypes.END_ROD : BEAM_DUST,
                pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3, y, pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3,
                0.0, 0.04, 0.0);
    }

    public boolean isActive() {
        return enabled && layers > 0;
    }

    public int layers() {
        return layers;
    }

    public int beamHeight() {
        return beamHeight;
    }

    private int range() {
        return 8 + layers * 8;
    }

    private int fireInterval() {
        return switch (layers) {
            case 1 -> 60;
            case 2 -> 40;
            case 3 -> 30;
            default -> 24;
        };
    }

    private float damage() {
        return (float) ((2.0 + layers * 1.5) * power);
    }

    private int shots() {
        return power >= 3.0 ? 2 : 1;
    }

    /** The stars leave from inside the beam, a few blocks above the beacon, then curve down onto their target. */
    private void fire(ServerLevel level, BlockPos pos) {
        int range = range();
        AABB area = new AABB(pos).inflate(range, range, range);
        List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, area, e -> e instanceof Enemy && e.isAlive());
        if (candidates.isEmpty()) {
            return;
        }
        candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)));
        // Only monsters the stars can actually reach: under the open sky, or in plain view of the beacon.
        // Monsters in caves (or behind walls) are ignored, so the beacon no longer wastes its stars on them.
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity candidate : candidates) {
            if (targets.size() >= shots()) {
                break;
            }
            if (isReachable(level, pos, candidate)) {
                targets.add(candidate);
            }
        }
        if (targets.isEmpty()) {
            return;
        }
        int room = Math.max(1, Math.min(beamHeight - 1, 14));
        for (int i = 0; i < Math.min(shots(), targets.size()); i++) {
            LivingEntity target = targets.get(i);
            double lift = Math.min(room, 5 + level.random.nextInt(9));
            Vec3 start = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0 + lift, pos.getZ() + 0.5);
            Vec3 out = target.position().subtract(start).multiply(1, 0, 1);
            out = out.lengthSqr() > 1.0E-4 ? out.normalize().scale(0.45) : Vec3.ZERO;
            // Open sky: shoot up first for a big arc. Under a roof: straight out.
            Vec3 launch = new Vec3(out.x, beamHeight >= 1024 ? 0.7 : 0.1, out.z);
            MeteorEntity star = MeteorEntity.launch(level, start, launch, target, damage());
            star.setSilent(silent);
            level.addFreshEntity(star);
            level.sendParticles(ParticleTypes.FLASH, start.x, start.y, start.z, 1, 0, 0, 0, 0);
            level.sendParticles(BEAM_DUST, start.x, start.y, start.z, 12, 0.2, 0.2, 0.2, 0.0);
            if (!silent) {
                level.playSound(null, start.x, start.y, start.z, ModSounds.STAR_LAUNCH.get(), SoundSource.BLOCKS, 1.2F,
                        0.9F + level.random.nextFloat() * 0.2F);
            }
        }
        if (!silent) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6F, 1.6F);
        }
    }

    private static boolean isReachable(ServerLevel level, BlockPos beacon, LivingEntity target) {
        BlockPos head = BlockPos.containing(target.getX(), target.getEyeY(), target.getZ());
        if (level.canSeeSky(head)) {
            return true;
        }
        Vec3 from = new Vec3(beacon.getX() + 0.5, beacon.getY() + 1.5, beacon.getZ() + 0.5);
        return level.clip(new ClipContext(from, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target))
                .getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------------ pyramid

    /** Re-reads the pyramid (complete layers, average power, blocks used) and the room above for the beam. */
    public void recompute() {
        if (level == null) {
            return;
        }
        int oldLayers = layers;
        double oldPower = power;
        int oldBeam = beamHeight;

        int found = 0;
        double total = 0;
        int count = 0;
        composition.clear();
        Map<Block, Integer> layerBlocks = new HashMap<>();
        BlockPos pos = getBlockPos();
        for (int layer = 1; layer <= 4; layer++) {
            int y = pos.getY() - layer;
            if (y < level.getMinBuildHeight()) {
                break;
            }
            boolean complete = true;
            double layerTotal = 0;
            int layerCount = 0;
            layerBlocks.clear();
            for (int x = pos.getX() - layer; x <= pos.getX() + layer && complete; x++) {
                for (int z = pos.getZ() - layer; z <= pos.getZ() + layer; z++) {
                    BlockState state = level.getBlockState(new BlockPos(x, y, z));
                    if (!state.is(BlockTags.BEACON_BASE_BLOCKS)) {
                        complete = false;
                        break;
                    }
                    layerTotal += valueOf(state.getBlock());
                    layerCount++;
                    layerBlocks.merge(state.getBlock(), 1, Integer::sum);
                }
            }
            if (!complete) {
                break;
            }
            found = layer;
            total += layerTotal;
            count += layerCount;
            layerBlocks.forEach((block, n) -> composition.merge(block, n, Integer::sum));
        }
        layers = found;
        power = count == 0 ? 0 : total / count;
        beamHeight = scanBeam();

        if (layers != oldLayers || Math.abs(power - oldPower) > 1.0E-6 || beamHeight != oldBeam) {
            setChanged();
            level.sendBlockUpdated(pos, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            if (level instanceof ServerLevel server && layers > oldLayers) {
                for (ServerPlayer player : server.players()) {
                    if (player.distanceToSqr(Vec3.atCenterOf(pos)) < 32 * 32) {
                        awardFor(player);
                    }
                }
            }
        }
    }

    /** Like the vanilla beam: glass and other see-through blocks let it pass, opaque blocks stop it. */
    private int scanBeam() {
        BlockPos pos = getBlockPos();
        int top = level.getMaxBuildHeight();
        for (int y = pos.getY() + 1; y < top; y++) {
            BlockPos p = new BlockPos(pos.getX(), y, pos.getZ());
            BlockState state = level.getBlockState(p);
            if (state.getLightBlock(level, p) >= 15 && !state.is(Blocks.BEDROCK)) {
                return y - pos.getY();
            }
        }
        return 1024;
    }

    public static double valueOf(Block block) {
        if (block == ModBlocks.BEHEMOTH_BLOCK.get()) {
            return 4.0;
        }
        if (block == Blocks.NETHERITE_BLOCK) {
            return 3.0;
        }
        if (block == Blocks.DIAMOND_BLOCK) {
            return 2.0;
        }
        if (block == Blocks.EMERALD_BLOCK) {
            return 1.5;
        }
        if (block == Blocks.IRON_BLOCK) {
            return 1.0;
        }
        return 1.25; // gold and modded base blocks
    }

    public void awardFor(ServerPlayer player) {
        if (layers >= 1) {
            ModTriggers.award(player, "meteor_beacon_active");
        }
        if (layers >= 4) {
            ModTriggers.award(player, "meteor_beacon_full");
        }
    }

    public void toggleSound() {
        silent = !silent;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            if (!silent) {
                level.playSound(null, getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
        }
    }

    public void toggle() {
        enabled = !enabled;
        cooldown = 20;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.playSound(null, getBlockPos(), enabled ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.BLOCKS, 1.0F, 1.2F);
        }
    }

    /** Everything the menu shows. */
    public BeaconInfo info() {
        List<BeaconInfo.Material> materials = new ArrayList<>();
        composition.entrySet().stream()
                .sorted(Map.Entry.<Block, Integer>comparingByValue().reversed())
                .limit(6)
                .forEach(e -> {
                    ResourceLocation id = ForgeRegistries.BLOCKS.getKey(e.getKey());
                    if (id != null) {
                        materials.add(new BeaconInfo.Material(id, e.getValue(), valueOf(e.getKey())));
                    }
                });
        return new BeaconInfo(getBlockPos(), layers, power, range(), fireInterval(), damage(), shots(), enabled, silent,
                beamHeight < 1024, materials);
    }

    // ------------------------------------------------------------------ save / sync

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Enabled", enabled);
        tag.putBoolean("Silent", silent);
        // Saved too, so the beam shows at once when the chunk loads (it is re-checked every 4 s anyway).
        tag.putInt("Layers", layers);
        tag.putDouble("Power", power);
        tag.putInt("Beam", beamHeight);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("Enabled")) {
            enabled = tag.getBoolean("Enabled");
        }
        silent = tag.getBoolean("Silent");
        if (tag.contains("Layers")) {
            layers = tag.getInt("Layers");
            power = tag.getDouble("Power");
            beamHeight = tag.getInt("Beam");
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.putBoolean("Enabled", enabled);
        tag.putBoolean("Silent", silent);
        tag.putInt("Layers", layers);
        tag.putDouble("Power", power);
        tag.putInt("Beam", beamHeight);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The beam goes up to the sky: never cull it. */
    @Override
    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
