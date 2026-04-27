package net.tigereye.mods.battlecards.Items.sleeves;

import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardSleeves.CardSleeve;
import net.tigereye.mods.battlecards.CardSleeves.Json.SleeveManager;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GeneratedCardSleeveItem extends CardSleeveItem{

    public GeneratedCardSleeveItem(Settings settings){
        super(settings);
    }

    @Override
    public float modifyDamage(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, float amount, ItemStack stack){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            return sleeve.modifyDamage(pContext, target, context, amount, stack);
        }
        return amount;
    }

    @Override
    public StatusEffectInstance modifyStatusEffect(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, StatusEffectInstance instance, ItemStack stack){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            return sleeve.modifyStatusEffect(pContext, target, context, instance, stack);
        }
        return instance;
    }

    @Override
    public int modifyManaGain(PersistentCardEffectContext pContext, Entity target, CardEffectContext context, int amount, ItemStack stack){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            return sleeve.modifyManaGain(pContext, target, context, amount, stack);
        }
        return amount;
    }

    @Override
    public int modifyManaCost(Entity user, ItemStack stack, int cost, boolean forDisplay){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            return sleeve.modifyManaCost(user,stack,cost,forDisplay);
        }
        return cost;
    }

    @Override
    public void onQuickAction(PersistentCardEffectContext pContext, ItemStack stack){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            sleeve.onQuickAction(pContext, stack);
        }
    }

    @Override
    public void onChargeAction(PersistentCardEffectContext pContext, ItemStack stack){
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            sleeve.onQuickAction(pContext, stack);
        }
    }

    @Override
    public void preparePersistentContext(PersistentCardEffectContext pContext, Entity user, ItemStack stack, boolean quickElseCharge) {
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            sleeve.preparePersistentContext(pContext, user, stack, quickElseCharge);
        }
    }

    @Override
    public Text getName(ItemStack stack) {
        if(stack.hasNbt()) {
            String sleeveID = stack.getNbt().getString(SleeveManager.ID_KEY);
            if(sleeveID != null) {
                String[] splitID = sleeveID.split(":",2);
                if(splitID.length > 1) {
                    return Text.translatable("sleeve." + splitID[0] + "." + splitID[1]);
                }
            }
        }
        return Text.translatable("card.battlecards.blank");
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        CardSleeve sleeve = getCardSleeve(stack);
        if(sleeve != null){
            sleeve.appendTooltip(stack, world, tooltip, context);
        }
        super.appendTooltip(stack, world, tooltip, context);
    }

    private CardSleeve getCardSleeve(ItemStack stack){
        if(stack.hasNbt()) {
            Identifier sleeveID = new Identifier(stack.getNbt().getString(SleeveManager.ID_KEY));
            return SleeveManager.getEntry(sleeveID);
        }
        return null;
    }
}
