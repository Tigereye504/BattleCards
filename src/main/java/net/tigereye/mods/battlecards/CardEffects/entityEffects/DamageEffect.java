package net.tigereye.mods.battlecards.CardEffects.entityEffects;

import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import com.google.gson.JsonElement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardTooltipNester;
import net.tigereye.mods.battlecards.CardEffects.scalar.CardScalar;
import net.tigereye.mods.battlecards.CardEffects.scalar.ConstantScalarEffect;
import net.tigereye.mods.battlecards.CardEffects.json.CardEffectSerializer;
import net.tigereye.mods.battlecards.Cards.Json.CardSerializer;
import net.tigereye.mods.battlecards.Events.DamageCardEffectCallback;

import java.util.ArrayList;
import java.util.List;

public class DamageEffect implements CardEffect, CardTooltipNester {

    CardScalar scalingDamage = new ConstantScalarEffect(0);
    CardScalar damage;
    RegistryKey<DamageType> damageType;
    List<CardEffect> afterDamageEffects = new ArrayList<>();

    @Override
    public void apply(PersistentCardEffectContext pContext, CardEffectContext context) {
        if(context.target != null){
            apply(pContext,context.target, context);
        }
        else {
            apply(pContext, pContext.user, context);
        }
    }

    private void apply(PersistentCardEffectContext pContext, Entity target, CardEffectContext context) {
        if(target != null) {
            if(damageType == null){
                Battlecards.LOGGER.warn("Missing damage type on {} damage effect. Replacing null with 'generic' damage type.",pContext.cardItem.getName().getString());
                damageType = DamageTypes.GENERIC;
            }
            if(target instanceof LivingEntity lEntity) {
                DamageSource source;
                try{
                    source = target.getDamageSources().create(damageType, pContext.user);
                }
                catch (Exception e){
                    Battlecards.LOGGER.warn("Failed to create damage source for {} damage effect. Using generic damage type.",pContext.cardItem.getName().getString());
                    source = target.getDamageSources().create(DamageTypes.GENERIC, pContext.user);
                }
                float targetHealth = lEntity.getHealth() + lEntity.getAbsorptionAmount();
                float modifiedDamage = DamageCardEffectCallback.EVENT.invoker()
                        .modifyDamage(pContext,target,context,damage.getValue(pContext,context)+(scalingDamage.getValue(pContext, context)*context.scalar));
                target.damage(source, modifiedDamage);
                float damageDealt = targetHealth - (lEntity.getHealth() + lEntity.getAbsorptionAmount());
                CardEffectContext postDamageContext = context.clone();
                postDamageContext.scalar = damageDealt;
                for(CardEffect effect : afterDamageEffects){
                    effect.apply(pContext,postDamageContext);
                }
            }
        }
    }

    public void appendNestedTooltip(Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType, int depth) {
        tooltip.add(Text.literal(" ".repeat(depth)).append(
                Text.translatable("card.battlecards.tooltip.damage",damage.appendInlineTooltip(context, tooltip, tooltipType).getString(),
                        (scalingDamage.equals(ConstantScalarEffect.ZERO)  ? "" : (" + "+scalingDamage+"X")))));
        if(!afterDamageEffects.isEmpty()){
            tooltip.add(Text.literal(" ".repeat(depth)).append(
                    Text.translatable("card.battlecards.tooltip.after_damage")));
            for(CardEffect effect : afterDamageEffects){
                if(effect instanceof CardTooltipNester nester){
                    nester.appendNestedTooltip(context, tooltip, tooltipType, depth+1);
                }
            }
        }
    }

    public List<CardEffect> getAfterDamageEffects() {
        return afterDamageEffects;
    }

    public void addAfterDamageEffect(CardEffect afterDamageEffect) {
        afterDamageEffects.add(afterDamageEffect);
    }
    public void setAfterDamageEffects(List<CardEffect> afterDamageEffects) {
        this.afterDamageEffects = afterDamageEffects;
    }

    public static class Serializer implements CardEffectSerializer {
        @Override
        public CardEffect readFromJson(Identifier id, JsonElement entry) {

            DamageEffect output = new DamageEffect();
            output.scalingDamage = CardSerializer.readOrDefaultScalar(id,"scalingAmount",entry,0);
            output.damage = CardSerializer.readOrDefaultScalar(id,"amount",entry,0);
            output.damageType = RegistryKey.of(RegistryKeys.DAMAGE_TYPE,Identifier.of(
                    CardSerializer.readOrDefaultString(id,"damageType",entry,"")));
            output.afterDamageEffects = CardSerializer.readCardEffects(id, "afterDamage",entry);

            return output;
        }
    }
}
