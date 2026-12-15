package com.itmecasey.arcdriller;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * One value kept on an item stack in its NBT. This Minecraft version has no data components, so the drill's energy,
 * augments and settings live here, written and read through a codec. The methods mirror the component calls of newer versions.
 */
public final class StackData<T> {
    private final String key;
    private final Codec<T> codec;

    public StackData(String key, Codec<T> codec) {
        this.key = key;
        this.codec = codec;
    }

    public T get(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(key)) {
            return null;
        }
        return codec.parse(NbtOps.INSTANCE, tag.get(key)).result().orElse(null);
    }

    public T getOrDefault(ItemStack stack, T fallback) {
        T value = get(stack);
        return value == null ? fallback : value;
    }

    public boolean has(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(key);
    }

    public void set(ItemStack stack, T value) {
        Tag encoded = codec.encodeStart(NbtOps.INSTANCE, value).result().orElse(null);
        if (encoded == null) {
            return;
        }
        stack.getOrCreateTag().put(key, encoded);
    }

    public void remove(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(key);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
    }
}
