package net.tigereye.mods.battlecards.Config;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import net.tigereye.mods.battlecards.Battlecards;

@Config(name = Battlecards.MODID)
public class BCConfig implements ConfigData {
    public float BOOSTER_PACK_BASE_UPGRADE_CHANCE = 0.05f;
    public float BOOSTER_PACK_LUCK_SCALING_UPGRADE_CHANCE = 0.05f;
    //TODO: language
    public float VARIANT_ART_BASE_CHANCE = 0.05f;
    public float VARIANT_ART_BASE_CHANCE_PER_LUCK = 0.01f;
    //partial mining progress from mine_block effects
    public int MINING_PROGRESS_RETENTION_TICKS = 100;
    public float MINING_PROGRESS_DECAY_PER_HARDNESS_PER_TICK = 0.3f;
    //if true, players who stop mining a block before it breaks leave their progress behind for later hits
    public boolean RETAIN_VANILLA_MINING_PROGRESS = true;
}
