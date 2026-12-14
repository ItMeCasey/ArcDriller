package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Lets the drill's item model pick the pieces to add: the tier of one augment fitted to it, 0 when it is not. */
public record AugmentTierProperty(String augment) implements RangeSelectItemModelProperty {
    public static final MapCodec<AugmentTierProperty> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(Codec.STRING.fieldOf("augment").forGetter(AugmentTierProperty::augment))
                    .apply(i, AugmentTierProperty::new));

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return stack.getOrDefault(ModContent.AUGMENTS, Map.<String, Integer>of()).getOrDefault(augment, 0);
    }

    @Override
    public MapCodec<AugmentTierProperty> type() {
        return MAP_CODEC;
    }
}
