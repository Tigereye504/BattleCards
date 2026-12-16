package net.tigereye.mods.battlecards.Items;

import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.item.tooltip.BundleTooltipData;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.StackReference;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.item.*;
import net.minecraft.screen.slot.Slot;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Items.interfaces.BattleCardItem;
import net.tigereye.mods.battlecards.Items.interfaces.CardOwningItem;
import net.tigereye.mods.battlecards.registration.BCComponents;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class BattlecardBundleItem extends Item {
    
    public BattlecardBundleItem(Settings settings) {
        super(settings);
    }

    /*********Deckbuilding Functions**********/

    @Override
    public boolean onStackClicked(ItemStack bundleItemStack, Slot slot, ClickType clickType, PlayerEntity player) {
        if (clickType != ClickType.RIGHT) {
            return false;
        } else {
            ItemStack cardStack = slot.getStack();
            if (cardStack.isEmpty()) {
                this.playRemoveOneSound(player);
                removeFirstCard(bundleItemStack).ifPresent(removedStack -> addToBundle(bundleItemStack, slot.insertStack(removedStack)));
            } else if (cardStack.getItem() instanceof BattleCardItem) {
                int roomLeftForCard = 64 - getBundleOccupancy(bundleItemStack);
                int j = addToBundle(bundleItemStack, slot.takeStackRange(cardStack.getCount(), roomLeftForCard, player));
                if (j > 0) {
                    this.playInsertSound(player);
                }
            }

            return true;
        }
    }

    @Override
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType, PlayerEntity player, StackReference cursorStackReference) {
        if (clickType == ClickType.RIGHT && slot.canTakePartial(player)) {
            if (otherStack.isEmpty()) {
                removeFirstCard(stack).ifPresent(itemStack -> {
                    this.playRemoveOneSound(player);
                    cursorStackReference.set(itemStack);
                });
            } else {
                int i = addToBundle(stack, otherStack);
                if (i > 0) {
                    this.playInsertSound(player);
                    otherStack.decrement(i);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    /** The stored contents. Do not mutate the list or the stacks in it. */
    protected static List<ItemStack> getContents(ItemStack bundle) {
        return bundle.getOrDefault(BCComponents.DECK_CONTENTS, List.of());
    }

    /** Returns a mutable list of copies of the stored contents, for editing and then passing to setContents. */
    protected static List<ItemStack> copyContents(ItemStack bundle) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : getContents(bundle)) {
            copy.add(stack.copy());
        }
        return copy;
    }

    protected static void setContents(ItemStack bundle, List<ItemStack> contents) {
        if (contents.isEmpty()) {
            bundle.remove(BCComponents.DECK_CONTENTS);
        } else {
            bundle.set(BCComponents.DECK_CONTENTS, List.copyOf(contents));
        }
    }

    protected static int addToBundle(ItemStack bundle, ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof BattleCardItem) {
            if(CardOwningItem.isCardOwned(stack)){
                //this prevents adding owned (and thus temporary) cards to decks.
                return 0;
            }
            int k = Math.min(stack.getCount(), (64 - getBundleOccupancy(bundle)));
            if (k == 0) {
                return 0;
            }
            List<ItemStack> contents = copyContents(bundle);
            int mergeIndex = findMergeableStack(stack, contents);
            if (mergeIndex >= 0) {
                ItemStack merged = contents.remove(mergeIndex);
                merged.increment(k);
                contents.add(0, merged);
            } else {
                contents.add(0, stack.copyWithCount(k));
            }
            setContents(bundle, contents);
            return k;
        } else {
            return 0;
        }
    }

    protected static int findMergeableStack(ItemStack stack, List<ItemStack> items) {
        for (int i = 0; i < items.size(); i++) {
            if (ItemStack.areItemsAndComponentsEqual(items.get(i), stack)) {
                return i;
            }
        }
        return -1;
    }

    protected static int getBundleOccupancy(ItemStack stack) {
        return getContents(stack).stream().mapToInt(ItemStack::getCount).sum();
    }

    protected static Optional<ItemStack> removeFirstCard(ItemStack stack) {
        List<ItemStack> contents = copyContents(stack);
        if (contents.isEmpty()) {
            return Optional.empty();
        }
        ItemStack cardStack = contents.remove(0);
        setContents(stack, contents);
        return Optional.of(cardStack);
    }

    /** Returns copies of the stored stacks, which are safe to modify. */
    protected static Stream<ItemStack> getBundledStacks(ItemStack stack) {
        return getContents(stack).stream().map(ItemStack::copy);
    }

    @Override
    public Optional<TooltipData> getTooltipData(ItemStack stack) {
        return Optional.of(new BundleTooltipData(new BundleContentsComponent(getBundledStacks(stack).toList())));
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType tooltipType) {
        tooltip.add(Text.translatable("item.battlecards.deck.decksize", getBundleOccupancy(stack)).formatted(Formatting.GRAY));
    }

    @Override
    public void onItemEntityDestroyed(ItemEntity entity) {
        ItemUsage.spawnItemContents(entity, getBundledStacks(entity.getStack()).toList());
    }

    protected void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.ITEM_BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.getWorld().getRandom().nextFloat() * 0.4F);
    }

    protected void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.ITEM_BUNDLE_INSERT, 0.8F, 0.8F + entity.getWorld().getRandom().nextFloat() * 0.4F);
    }
}
