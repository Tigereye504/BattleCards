package net.tigereye.mods.battlecards.Events;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.entity.Entity;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;

public interface BeginCardActionCallback {
    Event<BeginCardActionCallback> EVENT = EventFactory.createArrayBacked(BeginCardActionCallback.class,
            (listeners) -> (pContext,target,quickOrCharge) -> {
                for (BeginCardActionCallback listener : listeners) {
                    listener.beginCardAction(pContext,target,quickOrCharge);
                }
            });

    void beginCardAction(PersistentCardEffectContext pContext, Entity user, boolean quickElseCharge);
}
