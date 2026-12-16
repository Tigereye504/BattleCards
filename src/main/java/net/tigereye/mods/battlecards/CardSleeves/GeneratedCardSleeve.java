package net.tigereye.mods.battlecards.CardSleeves;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class GeneratedCardSleeve implements CardSleeve{
    private float damageMultiplier = 1;
    private float statusEffectDurationMultiplier = 1;
    private int statusEffectMagnitudeAdder = 0;
    private int manaGainAdder = 0;
    private float manaCostMultiplier = 1;
    private String description = "";

    private List<CardEffect> quickEffects = new ArrayList<>();
    private List<CardEffect> chargeEffects = new ArrayList<>();
    private List<CardEffect> afterDamageEffects = new ArrayList<>();

    public GeneratedCardSleeve DamageMultiplier(float damageMultiplier){
        this.damageMultiplier = damageMultiplier;
        return this;
    }
    public GeneratedCardSleeve StatusEffectModifiers(float statusEffectDurationMultiplier, int statusEffectMagnitudeAdder){
        this.statusEffectDurationMultiplier = statusEffectDurationMultiplier;
        this.statusEffectMagnitudeAdder = statusEffectMagnitudeAdder;
        return this;
    }
    public GeneratedCardSleeve ManaGainAdder(int manaGainAdder){
        this.manaGainAdder = manaGainAdder;
        return this;
    }
    public GeneratedCardSleeve ManaCostMultiplier(float manaCostMultiplier){
        this.manaCostMultiplier = manaCostMultiplier;
        return this;
    }

    public GeneratedCardSleeve QuickEffects(List<CardEffect> quickEffects){
        this.quickEffects = quickEffects;
        return this;
    }
    public GeneratedCardSleeve ChargeEffects(List<CardEffect> chargeEffects){
        this.chargeEffects = chargeEffects;
        return this;
    }
    public GeneratedCardSleeve Description(String description){
        this.description = description;
        return this;
    }

    public float getDamageMultiplier() {return this.damageMultiplier;}

    @Override
    public float modifyDamage(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, float amount, ItemStack sleeve){
        return amount*damageMultiplier;
    }

    @Override
    public StatusEffectInstance modifyStatusEffect(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, StatusEffectInstance instance, ItemStack sleeve){
        int newDuration = Math.max(0,(int) (instance.getDuration() * statusEffectDurationMultiplier));
        int newMagnitude = Math.max(0,instance.getAmplifier() + statusEffectMagnitudeAdder);
        return new StatusEffectInstance(instance.getEffectType(),newDuration,newMagnitude);
    }

    @Override
    public int modifyManaGain(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, int amount, ItemStack sleeve){
        return amount+manaGainAdder;
    }

    @Override
    public int modifyManaCost(Entity user, ItemStack item, int cost, boolean forDisplay){
        return (int) Math.ceil(cost*manaCostMultiplier);
    }

    @Override
    public void onQuickAction(PersistentCardEffectContext pContext, ItemStack sleeve){
        quickEffects.forEach((cardEffect -> cardEffect.apply(pContext)));
    }

    @Override
    public void onChargeAction(PersistentCardEffectContext pContext, ItemStack sleeve){
        chargeEffects.forEach((cardEffect -> cardEffect.apply(pContext)));
    }

    @Override
    public void preparePersistentContext(PersistentCardEffectContext pContext, Entity user, ItemStack sleeve, boolean quickElseCharge) {
        if(damageMultiplier != 1) {
            pContext.modifyDamageCallbacks.add((pContext2, target, context, amount)
                    -> modifyDamage(pContext, target, context, amount, sleeve));
        }
        if(statusEffectDurationMultiplier != 1 || statusEffectMagnitudeAdder != 0) {
            pContext.modifyStatusEffectCallbacks.add((pContext2, target, context, instance)
                    -> modifyStatusEffect(pContext, target, context, instance, sleeve));
        }
        if(manaGainAdder != 0){
            pContext.manaGainCallbacks.add((pContext2, target, context, amount)
                    -> modifyManaGain(pContext, target, context, amount, sleeve));
        }
    }

    public void appendTooltip(ItemStack stack, @Nullable Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        if(damageMultiplier != 1) {
            tooltip.add(Text.translatable("sleeve.battlecards.desc.damage",
                    damageMultiplier > 1 ? "+" : "", (int) ((damageMultiplier - 1) * 100)));
        }
        if(statusEffectDurationMultiplier != 1) {
            tooltip.add(Text.translatable("sleeve.battlecards.desc.statusDuration",
                    statusEffectDurationMultiplier > 1 ? "+" : "", (int) ((statusEffectDurationMultiplier - 1) * 100)));
        }
        if(statusEffectMagnitudeAdder != 0) {
            tooltip.add(Text.translatable("sleeve.battlecards.desc.statusMagnitude",
                    statusEffectMagnitudeAdder > 0 ? "+" : "", statusEffectMagnitudeAdder));
        }
        if(manaGainAdder != 0){
            tooltip.add(Text.translatable("sleeve.battlecards.desc.manaGain",
                    manaGainAdder > 0 ? "+" : "", manaGainAdder));
        }
        if(manaCostMultiplier != 1){
            tooltip.add(Text.translatable("sleeve.battlecards.desc.manaCost",
                    manaCostMultiplier > 1 ? "+" : "", (int) ((manaCostMultiplier - 1) * 100)));
        }
        if(tooltipType.isAdvanced()) {
            if(!this.quickEffects.isEmpty()) {
                tooltip.add(Text.translatable("sleeve.battlecards.desc.quick_header"));
                for (CardEffect effect : quickEffects) {
                    if (effect instanceof CardTooltipNester tooltipNester) {
                        tooltipNester.appendNestedTooltip(context, tooltip, tooltipType, 1);
                    }
                }
            }
            if(!this.chargeEffects.isEmpty()) {
                tooltip.add(Text.translatable("sleeve.battlecards.desc.charge_header"));
                for (CardEffect effect : chargeEffects) {
                    if (effect instanceof CardTooltipNester tooltipNester) {
                        tooltipNester.appendNestedTooltip(context, tooltip, tooltipType, 1);
                    }
                }
            }
        }
        else if(!Objects.equals(description, "")) {
            tooltip.add(Text.translatable(description));
        }
    }
}
