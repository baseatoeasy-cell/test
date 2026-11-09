package dev.behemothmoon.advancement;

import com.google.gson.JsonObject;
import dev.behemothmoon.BehemothMoon;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;

/**
 * Advancement criterion "behemothmoon:event": {"trigger": "behemothmoon:event", "conditions": {"event": "..."}}.
 * The mod fires it with a name when something happens (moon seen, survived, seal used...).
 */
public class LunarEventTrigger extends SimpleCriterionTrigger<LunarEventTrigger.Instance> {

    static final ResourceLocation ID = BehemothMoon.id("event");

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected Instance createInstance(JsonObject json, ContextAwarePredicate player, DeserializationContext context) {
        return new Instance(player, GsonHelper.getAsString(json, "event"));
    }

    public void trigger(ServerPlayer player, String event) {
        trigger(player, instance -> instance.event.equals(event));
    }

    public static class Instance extends AbstractCriterionTriggerInstance {

        private final String event;

        public Instance(ContextAwarePredicate player, String event) {
            super(ID, player);
            this.event = event;
        }

        @Override
        public JsonObject serializeToJson(SerializationContext context) {
            JsonObject json = super.serializeToJson(context);
            json.addProperty("event", event);
            return json;
        }
    }
}
