package dev.behemothmoon.vesh;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.behemothmoon.world.BehemothSavedData;
import dev.behemothmoon.world.MoonScheduler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** To try it: /behemothmoon vesh ce_soir | avancer | poing | coeur | coeurs (0 to 10) | etat. */
public final class VeshCommandes {

    private VeshCommandes() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> noeud() {
        return Commands.literal("vesh")
                .then(Commands.literal("ce_soir").executes(c -> ceSoir(c.getSource())))
                .then(Commands.literal("avancer").executes(c -> avancer(c.getSource())))
                .then(Commands.literal("poing").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    PoingDeVesh.tomber(p.serverLevel(), p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(9)), null, 80);
                    return 1;
                }))
                .then(Commands.literal("coeur").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    CoeurTombe t = new CoeurTombe(VeshRegistre.COEUR_TOMBE.get(), p.serverLevel());
                    Vec3 v = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(4));
                    t.moveTo(v.x, v.y, v.z, 0, 0);
                    t.pour(java.util.List.of(p.getUUID()), false);
                    p.serverLevel().addFreshEntity(t);
                    return 1;
                }))
                .then(Commands.literal("coeurs").then(Commands.argument("nombre", IntegerArgumentType.integer(0, CoeurDeVesh.MAX)).executes(c -> {
                    CoeurDeVesh.mettre(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "nombre"));
                    return 1;
                })))
                .then(Commands.literal("etat").executes(c -> etat(c.getSource())));
    }

    /** Whoever asks counts as having beaten him; the moon takes the next night, and that night falls now. */
    public static int ceSoir(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        ServerLevel w = p.server.overworld();
        VeshDonnees d = VeshDonnees.de(w);
        d.ouverte = true;
        d.vainqueurs.add(p.getUUID());
        d.avancee.clear();
        d.jour = Long.MIN_VALUE;
        d.setDirty();
        long jour = Math.floorDiv(w.getDayTime(), 24000L);
        if (Math.floorMod(w.getDayTime(), 24000L) >= 11900) {
            jour++;
        }
        w.setDayTime(jour * 24000L + 11900);
        BehemothSavedData.get(w).summonedNights.remove(MoonScheduler.targetNight(w));
        if (!MoonScheduler.imposer(w, LuneVesh.ID)) {
            s.sendFailure(Component.translatable("behemothmoon.seal.fail.unavailable"));
            return 0;
        }
        s.sendSuccess(() -> Component.translatable("behemothmoon.vesh.commande.ce_soir").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        return 1;
    }

    public static int avancer(CommandSourceStack s) throws CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Siege g = LuneVesh.siege(p);
        int n = g == null ? 0 : g.avancer(p.serverLevel());
        if (n == 0) {
            s.sendFailure(Component.translatable("behemothmoon.vesh.commande.rien"));
        }
        return n;
    }

    private static int etat(CommandSourceStack s) {
        ServerLevel w = s.getServer().overworld();
        VeshDonnees d = VeshDonnees.de(w);
        s.sendSuccess(() -> Component.literal("Vesh: open " + d.ouverte + ", up " + LuneVesh.levee(w) + ", moons seen " + d.numero + ", dawn in " + LuneVesh.reste(w) / 20 + " s"), false);
        for (Siege g : LuneVesh.sieges()) {
            s.sendSuccess(g::resume, false);
        }
        return 1;
    }
}
