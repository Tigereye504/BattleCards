package net.tigereye.mods.battlecards.registration;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Projectiles.CardProjectileEntity;

public class BCEntities {
    public static final EntityType<CardProjectileEntity> CardProjectileEntityType = Registry.register(
            Registries.ENTITY_TYPE,
            Identifier.of(Battlecards.MODID, "card_projectile"),
            EntityType.Builder.<CardProjectileEntity>create(CardProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25F, 0.25F) // dimensions in Minecraft units of the projectile
                    .maxTrackingRange(2) // in chunks; matches the old trackRangeBlocks(20)
                    .trackingTickInterval(10) // necessary for all thrown projectiles (as it prevents it from breaking, lol)
                    .build(Battlecards.MODID + ":card_projectile")
    );

    public static void register(){}
}
