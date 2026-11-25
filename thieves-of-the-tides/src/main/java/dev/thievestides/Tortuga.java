package dev.thievestides;

import dev.thievestides.entity.CopixEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Tortuga, the den of the Brethren of the Coast: its maps, and Copix L'exterminateur who comes back to every Tortuga
 * some days after he has been killed (every player of a server gets his fight).
 */
@Mod.EventBusSubscriber(modid = ThievesTides.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Tortuga {
    /** Tag of everyone who lives in Tortuga (residents, traders, Copix). */
    public static final String RESIDENT = "thieves_tides_tortuga";
    /** The gunners of the watchtowers, whom the Navy's ships fire at. */
    public static final String WATCH = "thieves_tides_watch";
    /** Copix's guard (two swords, two pistols): they never leave his hall. */
    public static final String GUARD = "thieves_tides_guard";
    public static final TagKey<Structure> STRUCTURE = TagKey.create(Registries.STRUCTURE, ThievesTides.id("tortuga"));
    /** Days (of 20 minutes) before Copix is back in a Tortuga where he was killed. */
    public static final int RESPAWN_DAYS = 5;

    private Tortuga() {}

    /** A map to the nearest Tortuga (empty if none could be found). */
    public static ItemStack map(ServerLevel level, BlockPos from) {
        BlockPos at = level.findNearestMapStructure(STRUCTURE, from, 100, false);
        if (at == null) return ItemStack.EMPTY;
        ItemStack map = MapItem.create(level, at.getX(), at.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, at, "+", MapDecoration.Type.RED_X);
        map.setHoverName(Component.translatable("item.thieves_tides.tortuga_map").withStyle(ChatFormatting.GOLD));
        return map;
    }

    // ------------------------------------------------------------------ Copix comes back

    /** Copix has fallen: he will be back at home after a few days, with the island's resident spots. */
    public static void copixDied(ServerLevel level, BlockPos home, long[] spots) {
        Data d = Data.get(level);
        d.deaths.add(new Death(home, level.getGameTime(), spots));
        d.setDirty();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        if (level.getGameTime() % 200 != 71) return;
        Data d = Data.get(level);
        if (d.deaths.isEmpty()) return;
        long now = level.getGameTime();
        for (Death death : new ArrayList<>(d.deaths)) {
            if (now - death.at < RESPAWN_DAYS * 24000L || !level.isLoaded(death.home)) continue;
            ServerPlayer near = null;
            for (ServerPlayer p : level.players()) {
                if (!p.isSpectator() && p.distanceToSqr(death.home.getCenter()) < 96 * 96) near = p;
            }
            if (near == null) continue;
            CopixEntity copix = ThievesTides.COPIX.get().create(level);
            if (copix == null) continue;
            copix.moveTo(death.home.getX() + 0.5, death.home.getY(), death.home.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            copix.finalizeSpawn(level, level.getCurrentDifficultyAt(death.home), MobSpawnType.EVENT, null, null);
            copix.settle(death.home, death.spots);
            level.addFreshEntity(copix);
            d.deaths.remove(death);
            d.setDirty();
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(death.home.getCenter()) < 160 * 160) {
                    p.sendSystemMessage(Component.translatable("message.thieves_tides.copix.back").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
                }
            }
        }
    }

    record Death(BlockPos home, long at, long[] spots) {}

    static final class Data extends SavedData {
        final List<Death> deaths = new ArrayList<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::load, Data::new, "thieves_tides_tortuga");
        }

        static Data load(CompoundTag tag) {
            Data d = new Data();
            ListTag list = tag.getList("Deaths", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag t = list.getCompound(i);
                d.deaths.add(new Death(BlockPos.of(t.getLong("Home")), t.getLong("At"), t.getLongArray("Spots")));
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            for (Death death : deaths) {
                CompoundTag t = new CompoundTag();
                t.putLong("Home", death.home.asLong());
                t.putLong("At", death.at);
                t.put("Spots", new LongArrayTag(death.spots));
                list.add(t);
            }
            tag.put("Deaths", list);
            return tag;
        }
    }
}
