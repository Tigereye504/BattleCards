package net.tigereye.mods.battlecards.client.Mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPlayerInteractionManager.class)
public interface ClientPlayerInteractionManagerAccessor {
    @Accessor("currentBreakingPos")
    BlockPos battlecards$getCurrentBreakingPos();

    @Accessor("currentBreakingProgress")
    float battlecards$getCurrentBreakingProgress();

    @Accessor("currentBreakingProgress")
    void battlecards$setCurrentBreakingProgress(float progress);
}
