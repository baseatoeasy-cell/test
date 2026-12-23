package dev.behemothmoon.thalven;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.val.Eclaireuse;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * v2.36.0 - the Astrolabe of Lost Paths, "that always led me home": it remembers one place (sneak and right-click), and leads
 * back to it; right-click also gives ChatGPT's own effects, night vision and a slow fall.
 */
public final class Astrolabe extends Item implements dev.behemothmoon.heritage.Heritages.Relief {
    private static final DeferredRegister<Item> OBJETS = DeferredRegister.create(ForgeRegistries.ITEMS, BehemothMoon.MOD_ID);
    public static final RegistryObject<Item> OBJET = OBJETS.register("astrolabe_des_routes_perdues", () -> new Astrolabe(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)));

    private Astrolabe(Properties p) {
        super(p);
    }

    public static void register(IEventBus bus) {
        OBJETS.register(bus);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level l, Player who, InteractionHand hand) {
        ItemStack s = who.getItemInHand(hand);
        if (!(who instanceof ServerPlayer p)) {
            return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
        }
        String world = l.dimension().location().toString();
        if (p.isSecondaryUseActive()) {
            CompoundTag t = s.getOrCreateTag();
            t.putLong("Foyer", p.blockPosition().asLong());
            t.putString("Monde", world);
            l.playSound(null, p.blockPosition(), dev.behemothmoon.croissant.Escales.son("plume"), SoundSource.PLAYERS, 0.9F, 1.1F);
            p.displayClientMessage(Component.translatable("behemothmoon.astrolabe.garde", p.getBlockX(), p.getBlockY(), p.getBlockZ()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
            p.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.consume(s);
        }
        // v2.37.0 - each reading also raises a crescent before its bearer (Pouvoirs.projectile); the road and the light keep their own minute
        dev.behemothmoon.heritage.Pouvoirs.parade(p, hand);
        p.getCooldowns().addCooldown(this, dev.behemothmoon.heritage.Pouvoirs.Geste.PARADE.recharge);
        CompoundTag own = p.getPersistentData();
        long now = p.server.overworld().getGameTime(), next = own.getLong("bm_astrolabe");
        if (next > now && next - now <= 1200) {
            l.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.3F);
            return InteractionResultHolder.consume(s);
        }
        own.putLong("bm_astrolabe", now + 1200);
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false, true));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300, 0, false, false, true));
        CompoundTag t = s.getTag();
        if (t != null && t.contains("Foyer") && world.equals(t.getString("Monde"))) {
            Eclaireuse.route(p, 9, BlockPos.of(t.getLong("Foyer")));
            p.displayClientMessage(Component.translatable("behemothmoon.astrolabe.route").withStyle(ChatFormatting.LIGHT_PURPLE), true);
        } else {
            p.displayClientMessage(Component.translatable(t != null && t.contains("Foyer") ? "behemothmoon.astrolabe.ailleurs" : "behemothmoon.astrolabe.vide", p.getBlockX(), p.getBlockY(), p.getBlockZ()).withStyle(ChatFormatting.GRAY), true);
        }
        l.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8F);
        return InteractionResultHolder.consume(s);
    }

    @Override
    public String modele() {
        return "butin_thalven_astrolabe";
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> c) {
        c.accept(dev.behemothmoon.client.HeritageRenderer.extension());
    }

    @Override
    public void appendHoverText(ItemStack s, Level l, List<Component> info, TooltipFlag f) {
        info.add(Component.translatable("item.behemothmoon.astrolabe_des_routes_perdues.hint").withStyle(ChatFormatting.GRAY));
        info.add(Component.translatable("item.behemothmoon.astrolabe_des_routes_perdues.hint2").withStyle(ChatFormatting.DARK_PURPLE));
        info.add(Component.translatable("item.behemothmoon.astrolabe_des_routes_perdues.hint3").withStyle(ChatFormatting.GRAY));
        if (s.getTag() != null && s.getTag().contains("Foyer")) {
            BlockPos p = BlockPos.of(s.getTag().getLong("Foyer"));
            info.add(Component.literal(p.getX() + "  " + p.getY() + "  " + p.getZ()).withStyle(ChatFormatting.GOLD));
        }
    }
}
