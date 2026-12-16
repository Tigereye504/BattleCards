package net.tigereye.mods.battlecards.Items;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.*;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.Items.interfaces.BattleCardItem;
import net.tigereye.mods.battlecards.Items.interfaces.CardOwningItem;
import net.tigereye.mods.battlecards.StatusEffects.BCStatusEffect;
import net.tigereye.mods.battlecards.Util.HotbarLock;
import net.tigereye.mods.battlecards.registration.BCComponents;
import net.tigereye.mods.battlecards.registration.BCItems;
import net.tigereye.mods.battlecards.registration.BCStatusEffects;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class BattlecardsDeckItem extends BattlecardBundleItem implements CardOwningItem {

    public static final int HOTBAR_SIZE = 9;

    public BattlecardsDeckItem(Settings settings) {
        super(settings);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 5;
    }

    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);
        user.setCurrentHand(hand);
        return TypedActionResult.consume(itemStack);
    }

    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if(user instanceof PlayerEntity pEntity) {
            performQuickEffect(pEntity, stack);
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if(user instanceof PlayerEntity pEntity) {
            performChargeEffect(pEntity, stack);
        }
        return stack;
    }

    private void performQuickEffect(PlayerEntity user, ItemStack itemStack) {
        //there are three states a deck can be in; Active, Inactive, and Paused
        //When Inactive, a quick use will store the hotbar, draw a new hand, make the deck Active (activateDeck)
        //When Active, a quick use will store the current hand, and retrieve the hotbar, make the deck Paused (pauseDeck)
        //When Paused, a quick use will store the hotbar, retrieve the stored hand, and resume play (resumeDeck)
        if (getBundleOccupancy(itemStack) > 0) {
            //if the deck lacks an owner UUID, it is inactive
            if (!itemStack.contains(BCComponents.CARD_OWNER)) {
                activateDeck(user, itemStack);
            }
            //if it has a stored hotbar, it is active
            else if(itemStack.contains(BCComponents.HOTBAR_STORAGE)){
                pauseDeck(user, itemStack);
            }
            //if it has a UUID but not a hotbar, it is paused
            else {
                resumeDeck(user, itemStack);
            }
        }
    }

    private void performChargeEffect(PlayerEntity user, ItemStack itemStack) {
        if (getBundleOccupancy(itemStack) > 0) {
            if (!itemStack.contains(BCComponents.CARD_OWNER)) {
                activateDeck(user, itemStack);
            } else {
                deactivateDeck(user, itemStack);
            }
        }
    }

    private void activateDeck(PlayerEntity user, ItemStack deck) {
        //become active with brief cooldown (to avoid deactivating by mistake)
        user.getItemCooldownManager().set(deck.getItem(),10);
        user.getItemCooldownManager().set(BCItems.BATTLECARD,10);
        UUID deck_UUID = getOrCreateUUID(deck);
        //stash items from hotbar
        stashHotbar(user,deck);
        //swap current mana supply with deck's
        swapMana(user,deck);
        //duplicate the inventory into the draw pile
        List<ItemStack> drawPile = new ArrayList<>();
        getBundledStacks(deck).forEach((card) -> {
            ItemStack tempCard = card.copyWithCount(1);
            tempCard.set(BCComponents.CARD_OWNER, deck_UUID);
            //TODO: for each card in the draw pile, check for onOpenDeck effects (like leather card sleeves)
            for (int i = 0; i < card.getCount(); i++) {
                drawPile.add(tempCard.copy());
            }
        });
        //shuffle the draw pile
        Collections.shuffle(drawPile);
        //save the draw pile
        pushDrawPile(deck,drawPile);
        //for each empty slot in the hotbar, draw a card
        //I do not like how inobvious this line is, but to be clear:
        //until drawCardToHotbar returns false, meaning it didn't find an open spot to put a new card or the deck deactivated,
        //repeat drawCardToHotbar
        while(drawCardToHotbar(user, deck));
    }

    private void stashHotbar(PlayerEntity user, ItemStack deck) {
        List<ItemStack> hotbar = new ArrayList<>(HOTBAR_SIZE);
        PlayerInventory inventory = user.getInventory();
        int hotbarPosition = -1;
        for (int i = 0; i < HOTBAR_SIZE; i++) {
            ItemStack item = inventory.removeStack(i);
            if(item == deck) {
                hotbarPosition = i;
                item = ItemStack.EMPTY;
            }
            hotbar.add(item.copy());
        }
        deck.set(BCComponents.HOTBAR_STORAGE, List.copyOf(hotbar));
        deck.set(BCComponents.HOTBAR_POSITION, hotbarPosition);
        if(hotbarPosition != -1) {
            inventory.setStack(8, deck);
        }
        //the offhand is stashed and locked along with the hotbar, and filled with a dud, unless the deck is held there
        ItemStack offhand = user.getOffHandStack();
        if(offhand != deck) {
            if(!offhand.isEmpty()) {
                deck.set(BCComponents.OFFHAND_STORAGE, offhand.copy());
            }
            user.setStackInHand(Hand.OFF_HAND, createDud(getOrCreateUUID(deck)));
        }
    }

    private void swapMana(PlayerEntity user, ItemStack deck){
        int curMana = user.hasStatusEffect(BCStatusEffects.MANA) ?
                user.getStatusEffect(BCStatusEffects.MANA).getAmplifier()+1 : 0;
        releaseMana(user,deck);
        if(curMana > 0) {
            deck.set(BCComponents.MANA_STORAGE, curMana);
        }
    }

    private void releaseMana(PlayerEntity user, ItemStack deck){
        int storedMana = deck.getOrDefault(BCComponents.MANA_STORAGE, 0);
        user.removeStatusEffect(BCStatusEffects.MANA);
        if(storedMana > 0) {
            user.addStatusEffect(BCStatusEffect.buildGradualFalloffStatusEffectInstance(BCStatusEffects.MANA,
                    600, 200, storedMana - 1, false, false, false));
        }
        deck.remove(BCComponents.MANA_STORAGE);
    }

    /**
     * Deactivates every active deck in the player's inventory, e.g. on death, so temporary cards and duds
     * are destroyed and the stashed hotbar is restored before the inventory is dropped or kept.
     */
    public static void deactivateActiveDecks(PlayerEntity user) {
        PlayerInventory inv = user.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            //deactivating moves the deck back to its old slot, but it is no longer active if visited again
            if (stack.getItem() instanceof BattlecardsDeckItem deckItem && HotbarLock.isActiveDeck(stack)) {
                deckItem.deactivateDeck(user, stack);
            }
        }
    }

    private void deactivateDeck(PlayerEntity user, ItemStack deck) {
        //destroy all deck-owned BattleCardItems
        PlayerInventory inv = user.getInventory();
        UUID deckUUID = getOrCreateUUID(deck);
        deck.remove(BCComponents.CARD_OWNER);
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if(stack != deck && isDeckDrawnItem(stack, deckUUID)){
                inv.removeStack(i);
            }
        }
        // clear the draw pile
        deck.remove(BCComponents.DRAW_PILE);
        //go on a long cooldown
        user.getItemCooldownManager().set(deck.getItem(),200);
        user.getItemCooldownManager().set(BCItems.BATTLECARD,200);
        //release items from hotbar storage and swap mana, if active rather than paused
        if(deck.contains(BCComponents.HOTBAR_STORAGE)) {
            releaseMana(user,deck);
            releaseHotbar(user, deck);
        }
        //if paused rather than active, just forfeit the stored mana
        else{
            deck.remove(BCComponents.MANA_STORAGE);
        }
    }

    private void releaseHotbar(PlayerEntity user, ItemStack deck) {
        PlayerInventory inventory = user.getInventory();
        int oldDeckPosition = deck.getOrDefault(BCComponents.HOTBAR_POSITION, -1);
        int deckPosition = inventory.getSlotWithStack(deck);
        boolean restoreDeckPosition = oldDeckPosition >= 0 && oldDeckPosition < HOTBAR_SIZE
                && deckPosition >= 0 && deckPosition < HOTBAR_SIZE;
        if(restoreDeckPosition){
            inventory.removeStack(deckPosition);
        }
        List<ItemStack> hotbar = deck.get(BCComponents.HOTBAR_STORAGE);
        if (hotbar != null) {
            for (int i = 0; i < hotbar.size(); i++) {
                ItemStack item = hotbar.get(i).copy();
                if (!item.isEmpty()) {
                    if (!inventory.getStack(i).isEmpty()) {
                        user.dropItem(inventory.removeStack(i), true);
                    }
                    if (!inventory.insertStack(i, item)) {
                        user.dropItem(item, true);
                    }
                }
            }
            deck.remove(BCComponents.HOTBAR_STORAGE);
        }
        deck.remove(BCComponents.HOTBAR_POSITION);
        if(restoreDeckPosition) {
            if (!inventory.getStack(oldDeckPosition).isEmpty()) {
                user.dropItem(inventory.removeStack(oldDeckPosition), true);
            }
            inventory.setStack(oldDeckPosition, deck);
        }
        //the offhand dud has already been removed along with the other deck-owned items
        ItemStack storedOffhand = deck.get(BCComponents.OFFHAND_STORAGE);
        if (storedOffhand != null) {
            ItemStack item = storedOffhand.copy();
            if (user.getOffHandStack().isEmpty()) {
                user.setStackInHand(Hand.OFF_HAND, item);
            } else if (!inventory.insertStack(item)) {
                user.dropItem(item, true);
            }
            deck.remove(BCComponents.OFFHAND_STORAGE);
        }
    }

    private void pauseDeck(PlayerEntity user, ItemStack deck) {
        user.getItemCooldownManager().set(deck.getItem(),10);
        user.getItemCooldownManager().set(BCItems.BATTLECARD,10);
        //to pause a deck, we must find our owned cards and put them back on top of the deck to redraw
        PlayerInventory inv = user.getInventory();
        UUID deckUUID = getOrCreateUUID(deck);
        for (int i = inv.size()-1; i >= 0; i--) {
            ItemStack stack = inv.getStack(i);
            if(stack != deck && isDeckDrawnItem(stack, deckUUID)){
                inv.removeStack(i);
                //duds are not real cards; they are simply redrawn on resume if the pile is still empty
                if(!(stack.getItem() instanceof DudCardItem)) {
                    returnCard(deck, stack);
                }
            }
        }
        //once we have done so, we can releaseHotbar, finishing the transition to a Paused deck
        releaseHotbar(user,deck);
        //swap current mana supply with deck's
        swapMana(user,deck);
    }

    private void resumeDeck(PlayerEntity user, ItemStack deck) {
        //to resume a deck, we must stash the hotbar
        stashHotbar(user,deck);
        swapMana(user,deck);
        //once we have done so, we can redraw our hand
        while(drawCardToHotbar(user,deck));
    }

    private UUID getOrCreateUUID(ItemStack deck){
        UUID deck_UUID = deck.get(BCComponents.CARD_OWNER);
        if(deck_UUID == null){
            deck_UUID = UUID.randomUUID();
            deck.set(BCComponents.CARD_OWNER, deck_UUID);
        }
        return deck_UUID;
    }

    public boolean drawCardToHotbar(PlayerEntity user, ItemStack deck){
        //find an empty slot. return false if cant
        PlayerInventory inv = user.getInventory();
        int emptySlot = inv.getEmptySlot();
        if(emptySlot == -1 || emptySlot >= HOTBAR_SIZE){
            return false;
        }
        //drawCard
        ItemStack card = drawCard(deck);
        UUID deckUUID = getOrCreateUUID(deck);
        if(card != null){
            //place card on hotbar
            inv.insertStack(emptySlot,card);
            return true;
        }
        //the draw pile is empty, so draw a dud instead
        inv.insertStack(emptySlot, createDud(deckUUID));
        //if no playable owned cards are left on the hotbar, deactivate the deck
        if(!hasPlayableCardInHotbar(inv, deckUUID)){
            deactivateDeck(user, deck);
            return false;
        }
        return true;
    }

    private ItemStack createDud(UUID deckUUID){
        ItemStack dud = new ItemStack(BCItems.DUD_CARD);
        dud.set(BCComponents.CARD_OWNER, deckUUID);
        return dud;
    }

    private boolean hasPlayableCardInHotbar(PlayerInventory inv, UUID deckUUID){
        for (int i = 0; i < HOTBAR_SIZE; i++) {
            ItemStack item = inv.getStack(i);
            if(item.getItem() instanceof BattleCardItem && deckUUID.equals(CardOwningItem.getOwner(item))) {
                return true;
            }
        }
        return false;
    }

    /** True for cards and duds drawn from the deck with the given id. */
    private static boolean isDeckDrawnItem(ItemStack stack, UUID deckUUID){
        return (stack.getItem() instanceof BattleCardItem || stack.getItem() instanceof DudCardItem)
                && deckUUID.equals(CardOwningItem.getOwner(stack));
    }

    public ItemStack drawCard(ItemStack deck){
        return popDrawPile(deck);
    }

    public void afterOwnedCardPlayed(World world, PlayerEntity user, ItemStack deck, ItemStack card){
        //If the card has the retain flag, remove the flag.
        if(card.contains(BCComponents.RETAIN)){
            card.remove(BCComponents.RETAIN);
        }
        else{
            //else, destroy played card.
            user.getInventory().removeOne(card);
            //draw a new card to hotbar.
            drawCardToHotbar(user, deck);
        }
    }

    /** The draw pile as a mutable list of copies. The last entry is the top of the pile. */
    protected List<ItemStack> copyDrawPile(ItemStack deck){
        List<ItemStack> drawPile = new ArrayList<>();
        for (ItemStack card : deck.getOrDefault(BCComponents.DRAW_PILE, List.<ItemStack>of())) {
            drawPile.add(card.copy());
        }
        return drawPile;
    }

    protected void setDrawPile(ItemStack deck, List<ItemStack> drawPile){
        //an empty draw pile is kept (rather than removed) so a paused deck with an empty pile still reads as paused
        deck.set(BCComponents.DRAW_PILE, List.copyOf(drawPile));
    }

    /** Puts cards on the bottom of the draw pile. */
    protected void pushDrawPile(ItemStack deck, List<ItemStack> cards){
        List<ItemStack> drawPile = copyDrawPile(deck);
        for(ItemStack card : cards){
            drawPile.addFirst(card.copy());
        }
        setDrawPile(deck, drawPile);
    }

    /** Puts a card on the bottom of the draw pile. */
    protected void pushDrawPile(ItemStack deck, ItemStack card){
        pushDrawPile(deck, List.of(card));
    }

    /** Puts a card on top of the draw pile, to be drawn next. */
    protected void returnCard(ItemStack deck, ItemStack card){
        List<ItemStack> drawPile = copyDrawPile(deck);
        drawPile.add(card.copy());
        setDrawPile(deck, drawPile);
    }

    /** Removes and returns the top card of the draw pile, or null if it is empty. */
    protected ItemStack popDrawPile(ItemStack deck){
        List<ItemStack> drawPile = copyDrawPile(deck);
        if(drawPile.isEmpty()) {
            return null;
        }
        ItemStack card = drawPile.removeLast();
        setDrawPile(deck, drawPile);
        return card;
    }

    @Override
    public boolean isOwnerOfCard(ItemStack owner, ItemStack card) {
        if(!(card.getItem() instanceof BattleCardItem || card.getItem() instanceof DudCardItem)){
            return false;
        }
        UUID ownerUUID = CardOwningItem.getOwner(owner);
        return ownerUUID != null && ownerUUID.equals(CardOwningItem.getOwner(card));
    }

    //TODO: block the add/remove card functions while active
}
