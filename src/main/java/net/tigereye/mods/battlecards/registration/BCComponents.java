package net.tigereye.mods.battlecards.registration;

import com.mojang.serialization.Codec;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.util.Uuids;
import net.tigereye.mods.battlecards.Battlecards;
import net.tigereye.mods.battlecards.Components.CardData;

import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Item stack data components. These replace the NBT tags used before 1.20.5.
 * <p>
 * Component values must be treated as immutable: never mutate a value (or an ItemStack inside a list value)
 * obtained from {@code stack.get(...)}. Build a new value and {@code stack.set(...)} it instead.
 */
public class BCComponents {

    /** Which card a battlecard is (and its art variant). */
    public static final ComponentType<CardData> CARD = register("card", builder -> builder
            .codec(CardData.CODEC).packetCodec(CardData.PACKET_CODEC).cache());

    /** The sleeve item applied to a battlecard. */
    public static final ComponentType<ItemStack> CARD_SLEEVE = register("card_sleeve", builder -> builder
            .codec(ItemStack.CODEC).packetCodec(ItemStack.PACKET_CODEC));

    /** Which data-driven sleeve a generated sleeve item is. */
    public static final ComponentType<Identifier> SLEEVE_ID = register("sleeve_id", builder -> builder
            .codec(Identifier.CODEC).packetCodec(Identifier.PACKET_CODEC).cache());

    /** Which booster pack a booster pack item is. */
    public static final ComponentType<Identifier> BOOSTER_PACK = register("booster_pack", builder -> builder
            .codec(Identifier.CODEC).packetCodec(Identifier.PACKET_CODEC).cache());

    /** On a deck: its identity while active or paused. On a card: the deck that owns it. */
    public static final ComponentType<UUID> CARD_OWNER = register("card_owner", builder -> builder
            .codec(Uuids.INT_STREAM_CODEC).packetCodec(Uuids.PACKET_CODEC));

    /** Marks a card that should stay in hand after being played once. */
    public static final ComponentType<Unit> RETAIN = register("retain", builder -> builder
            .codec(Unit.CODEC).packetCodec(PacketCodec.unit(Unit.INSTANCE)));

    /** The cards a deck (or other card bundle) holds. */
    public static final ComponentType<List<ItemStack>> DECK_CONTENTS = register("deck_contents", builder -> builder
            .codec(ItemStack.CODEC.listOf())
            .packetCodec(ItemStack.PACKET_CODEC.collect(PacketCodecs.toList())));

    /** An active or paused deck's remaining draw pile. The last entry is the top of the pile. */
    public static final ComponentType<List<ItemStack>> DRAW_PILE = register("draw_pile", builder -> builder
            .codec(ItemStack.CODEC.listOf())
            .packetCodec(ItemStack.PACKET_CODEC.collect(PacketCodecs.toList())));

    /** The player's hotbar, stashed while a deck is active. Always 9 entries; empty slots are empty stacks. */
    public static final ComponentType<List<ItemStack>> HOTBAR_STORAGE = register("hotbar_storage", builder -> builder
            .codec(ItemStack.OPTIONAL_CODEC.listOf())
            .packetCodec(ItemStack.OPTIONAL_PACKET_CODEC.collect(PacketCodecs.toList())));

    /** The player's offhand item, stashed while a deck is active. Absent if the offhand was empty or held the deck. */
    public static final ComponentType<ItemStack> OFFHAND_STORAGE = register("offhand_storage", builder -> builder
            .codec(ItemStack.CODEC).packetCodec(ItemStack.PACKET_CODEC));

    /** The hotbar slot the deck occupied when activated, or -1. */
    public static final ComponentType<Integer> HOTBAR_POSITION = register("hotbar_position", builder -> builder
            .codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT));

    /** Mana stored in a deck while it is not in play. */
    public static final ComponentType<Integer> MANA_STORAGE = register("mana_storage", builder -> builder
            .codec(Codec.INT).packetCodec(PacketCodecs.VAR_INT));

    private static <T> ComponentType<T> register(String path, UnaryOperator<ComponentType.Builder<T>> builderOperator) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, Identifier.of(Battlecards.MODID, path),
                builderOperator.apply(ComponentType.builder()).build());
    }

    public static void register() {}
}
