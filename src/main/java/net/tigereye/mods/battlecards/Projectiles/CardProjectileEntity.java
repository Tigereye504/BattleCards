package net.tigereye.mods.battlecards.Projectiles;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;
import net.tigereye.mods.battlecards.CardEffects.context.CardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.context.PersistentCardEffectContext;
import net.tigereye.mods.battlecards.CardEffects.interfaces.CardEffect;
import net.tigereye.mods.battlecards.Cards.Json.CardManager;
import net.tigereye.mods.battlecards.registration.BCEntities;
import net.tigereye.mods.battlecards.registration.BCItems;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class CardProjectileEntity extends PersistentProjectileEntity implements BCProjectileEntity {

    PersistentCardEffectContext pContext;
    CardEffectContext context;
    List<CardEffect> onEntityHitEffects = new ArrayList<>();
    public boolean doCollisionEffectOnEntity = true;
    public int maxCollisionCount = 1;
    private int collisionCount = 0;
    List<CardEffect> onCollisionEffects = new ArrayList<>();
    public int tickUntilCollisionCount = 1;
    List<CardEffect> onTickEffects = new ArrayList<>();
    private boolean hasDoneOnSpawnEffects = false;
    List<CardEffect> onSpawnEffects = new ArrayList<>();
    public float gravity = 0.05f;

    //TODO: custom nbt data to save effects
    //TODO: change sound effect away from arrows

    public CardProjectileEntity(EntityType<? extends PersistentProjectileEntity> entityType, World world) {
        super(entityType, world);
        this.pContext = new PersistentCardEffectContext(null,CardManager.readBattleCard(ItemStack.EMPTY),ItemStack.EMPTY);
        this.context = new CardEffectContext();
        this.init();
    }

    public CardProjectileEntity(PersistentCardEffectContext pContext, CardEffectContext context, World world, double x, double y, double z) {
        super(BCEntities.CardProjectileEntityType, x, y, z, world, createDisplayStack(pContext), null);
        this.pContext = pContext;
        this.context = context;
        setOwner(pContext.user);
        this.init();
    }

    private void init(){
        this.setDamage(0);
        this.pickupType = PickupPermission.DISALLOWED;
    }

    /**
     * Since 1.21, setting a player as owner makes arrows pickable, and deflection (e.g. bouncing off a mob with
     * i-frames) sets the owner again. Thrown cards are copies of the card, so they must never become pickable.
     */
    @Override
    public void setOwner(@Nullable Entity entity) {
        super.setOwner(entity);
        this.pickupType = PickupPermission.DISALLOWED;
    }

    /** Thrown cards can never be picked up, whatever their pickup permission says. */
    @Override
    protected boolean tryPickup(PlayerEntity player) {
        return false;
    }

    public List<CardEffect> getEffectsOnEntityHit(){return onEntityHitEffects;}
    public void addEffectOnEntityHit(CardEffect effect){
        onEntityHitEffects.add(effect);
    }
    public void addEffectsOnEntityHit(List<CardEffect> effects){
        onEntityHitEffects.addAll(effects);
    }

    public List<CardEffect> getEffectsOnCollision(){return onCollisionEffects;}
    public void addEffectOnCollision(CardEffect effect){
        onCollisionEffects.add(effect);
    }
    public void addEffectsOnCollision(List<CardEffect> effects){
        onCollisionEffects.addAll(effects);
    }

    public List<CardEffect> getEffectsOnTick(){return onTickEffects;}
    public void addEffectOnTick(CardEffect effect){
        onTickEffects.add(effect);
    }
    public void addEffectsOnTick(List<CardEffect> effects){
        onTickEffects.addAll(effects);
    }

    public List<CardEffect> getEffectsOnSpawn(){return onSpawnEffects;}
    public void addEffectOnSpawn(CardEffect effect){
        onSpawnEffects.add(effect);
    }
    public void addEffectsOnSpawn(List<CardEffect> effects){
        onSpawnEffects.addAll(effects);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) { // called on entity hit.
        super.onEntityHit(entityHitResult);
        CardEffectContext newContext = context.clone();
        newContext.target = entityHitResult.getEntity();
        newContext.trackedEntity = this;
        for(CardEffect effect : getEffectsOnEntityHit()){
            effect.apply(pContext, newContext);
        }
        if(getPierceLevel() < 0){
            this.discard();
        }
    }

    private static ItemStack createDisplayStack(PersistentCardEffectContext pContext) {
        return CardManager.generateCardItemstack(pContext != null ? pContext.card.getID() : Identifier.of(""));
    }

    /** The card stack the renderer draws for this projectile. */
    public ItemStack getDisplayStack() {
        return createDisplayStack(pContext);
    }

    @Override
    protected ItemStack getDefaultItemStack() {
        return new ItemStack(BCItems.BATTLECARD);
    }

    @Override
    protected ItemStack asItemStack() {
        return getDisplayStack();
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        super.onCollision(hitResult);
        if(hitResult.getType() == HitResult.Type.BLOCK || (doCollisionEffectOnEntity && hitResult.getType() == HitResult.Type.ENTITY)) {
            if(collisionCount < maxCollisionCount) {
                collisionCount++;
                for (CardEffect effect : getEffectsOnCollision()) {
                    CardEffectContext newContext = context.clone();
                    if (hitResult.getType() == HitResult.Type.ENTITY) {
                        newContext.blockPos = ((EntityHitResult) hitResult).getEntity().getBlockPos();
                    }
                    else if (hitResult.getType() == HitResult.Type.BLOCK) {
                        newContext.blockPos = ((BlockHitResult) hitResult).getBlockPos();
                    }
                    newContext.hitResult = hitResult;
                    newContext.trackedEntity = this; //TODO: test old cards, I suspect this could have consequences.
                    effect.apply(pContext, newContext);
                }
            }
        }

        if (!this.getWorld().isClient) {
            this.getWorld().sendEntityStatus(this, EntityStatuses.PLAY_DEATH_SOUND_OR_ADD_PROJECTILE_HIT_PARTICLES);
            //this.discard();
        }
    }

    /** Replaces the vanilla arrow gravity (0.05) with this card's own. */
    @Override
    protected double getGravity(){
        return gravity;
    }

    @Override
    public void tick(){
        if(!getEffectsOnSpawn().isEmpty() && !hasDoneOnSpawnEffects){
            CardEffectContext context = this.context.clone();
            context.target = this;
            for(CardEffect effect : getEffectsOnSpawn()){
                effect.apply(pContext,context);
            }
            hasDoneOnSpawnEffects = true;
        }
        if(!getEffectsOnTick().isEmpty()){
            CardEffectContext context = this.context.clone();
            context.target = this;
            for(CardEffect effect : getEffectsOnTick()){
                effect.apply(pContext,context);
            }
        }
        super.tick();
    }
}
