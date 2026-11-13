package dev.behemoon.renforceur;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.advancements.critereon.SerializationContext;

/**
 * Advancement trigger "renforceur:reinforce".
 * Conditions: "result" = success | already | behemoth, "min_total" = number of items reinforced so far (success only).
 */
public class ReinforceTrigger extends SimpleCriterionTrigger<ReinforceTrigger.Instance> {
    static final ResourceLocation ID = new ResourceLocation(Renforceur.MODID, "reinforce");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Instance(player, GsonHelper.getAsString(json, "result", "success"), GsonHelper.getAsInt(json, "min_total", 0));
    }

    public void trigger(ServerPlayer player, String result, int total) {
        trigger(player, instance -> instance.matches(result, total));
    }

    public static class Instance extends AbstractCriterionTriggerInstance {
        private final String result;
        private final int minTotal;

        public Instance(ContextAwarePredicate player, String result, int minTotal) {
            super(ID, player);
            this.result = result;
            this.minTotal = minTotal;
        }

        boolean matches(String result, int total) {
            return this.result.equals(result) && total >= minTotal;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            json.addProperty("result", result);
            json.addProperty("min_total", minTotal);
            return json;
        }
    }
}
