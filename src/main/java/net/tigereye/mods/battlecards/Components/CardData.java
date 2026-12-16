package net.tigereye.mods.battlecards.Components;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * Identifies which data-driven card a battlecard stack represents, and which art variant (if any) it displays.
 */
public record CardData(Identifier id, Optional<Identifier> variant) {
    public static final Codec<CardData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("id").forGetter(CardData::id),
            Identifier.CODEC.optionalFieldOf("variant").forGetter(CardData::variant)
    ).apply(instance, CardData::new));

    public static final PacketCodec<ByteBuf, CardData> PACKET_CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, CardData::id,
            PacketCodecs.optional(Identifier.PACKET_CODEC), CardData::variant,
            CardData::new);

    public CardData(Identifier id) {
        this(id, Optional.empty());
    }

    /** The identifier used to look up this card's model: the variant if present, otherwise the card itself. */
    public Identifier artId() {
        return variant.orElse(id);
    }
}
