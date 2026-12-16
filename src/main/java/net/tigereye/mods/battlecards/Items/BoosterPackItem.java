package net.tigereye.mods.battlecards.Items;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.BoosterPacks.Json.BoosterPackManager;

import java.util.List;

public class BoosterPackItem extends Item {


    public BoosterPackItem(Settings settings) {
        super(settings);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 10;
    }

    @Override
    public Text getName(ItemStack stack) {
        String boosterPackID = getBoosterPackID(stack);
        if(boosterPackID != null) {
            String[] splitID = boosterPackID.split(":",2);
            if(splitID.length > 1) {
                return Text.translatable("boosterpack." + splitID[0] + "." + splitID[1]);
            }
        }
        return Text.translatable("boosterpack.battlecards.blank");
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        openBoosterPack(stack, world, user);
        stack.decrement(1);
        return stack;
    }

    private void openBoosterPack(ItemStack stack, World world, LivingEntity user){
        Identifier boosterPackId = stack.get(BCComponents.BOOSTER_PACK);
        if(boosterPackId == null || !(world instanceof ServerWorld sWorld)) {
            return;
        }
        //use ID to get cards from booster pack manager
        List<ItemStack> list = BoosterPackManager.generateBoosterPackContents(boosterPackId,user);
        //if no cards are returned, instead try to use ID to lookup loot table
        if(list.isEmpty()) {
            RegistryKey<LootTable> lootTableKey = RegistryKey.of(RegistryKeys.LOOT_TABLE,
                    Identifier.of(boosterPackId.getNamespace(),"battlecard/"+boosterPackId.getPath()));
            LootTable lootTable = sWorld.getServer().getReloadableRegistries().getLootTable(lootTableKey);
            //generate loot (a missing table resolves to LootTable.EMPTY, which generates nothing)
            LootContextParameterSet LCPS = new LootContextParameterSet.Builder(sWorld)
                    .add(LootContextParameters.ORIGIN, user.getPos())
                    .build(LootContextTypes.CHEST);
            list = lootTable.generateLoot(LCPS);
        }
        //drop loot into inventory, or on ground if can't
        if(user instanceof PlayerEntity pEntity) {
            PlayerInventory playerInventory = pEntity.getInventory();
            for (ItemStack itemStack : list) {
                if (!playerInventory.insertStack(itemStack)) {
                    pEntity.dropItem(itemStack, true, true);
                }
            }
        }
        else{
            for (ItemStack itemStack : list) {
                user.dropStack(itemStack);
            }
        }
    }

    public static String getBoosterPackID(ItemStack stack){
        Identifier id = stack.get(BCComponents.BOOSTER_PACK);
        return id != null ? id.toString() : null;
    }
}
