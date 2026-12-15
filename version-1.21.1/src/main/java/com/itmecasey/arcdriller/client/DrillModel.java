package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.Names;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The drill's model with its augments on it. A version without item definition files cannot pick several models for one
 * item, so the drill's model is wrapped: for each stack it returns the base model joined with the piece of every fitted
 * augment. Each loader adds {@link #pieces()} to the models it bakes and wraps the drill's model with {@link #wrap}.
 */
public final class DrillModel implements BakedModel {
    /** The base model, as held, and the same for the Assembly Table's large picture. */
    private static final ResourceLocation HELD = ModContent.id("item/arc_drill_held");
    private static final ResourceLocation PREVIEW_HELD = ModContent.id("item/preview/arc_drill_held");

    /** Every model file the drill is drawn from, apart from the item's own. */
    public static List<ResourceLocation> pieces() {
        List<ResourceLocation> ids = new ArrayList<>(List.of(HELD, PREVIEW_HELD));
        for (String name : Names.AUGMENTS) {
            for (int tier = 1; tier <= (Names.SINGLE_AUGMENTS.contains(name) ? 1 : 5); tier++) {
                ids.add(piece(name, tier, false));
                ids.add(piece(name, tier, true));
            }
        }
        return ids;
    }

    private static ResourceLocation piece(String augment, int tier, boolean preview) {
        return ModContent.id("item/" + (preview ? "preview/" : "") + "augment/" + augment + "_" + tier);
    }

    /** Wraps the drill's baked model; {@code lookup} gives the baked model of each of {@link #pieces()}. */
    public static BakedModel wrap(BakedModel base, Function<ResourceLocation, BakedModel> lookup) {
        return new DrillModel(base, lookup);
    }

    private final BakedModel base;
    private final Function<ResourceLocation, BakedModel> lookup;
    private final Map<String, BakedModel> cache = new HashMap<>();
    private final ItemOverrides overrides = new ItemOverrides() {
        @Nullable
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            return forStack(stack);
        }
    };

    private DrillModel(BakedModel base, Function<ResourceLocation, BakedModel> lookup) {
        this.base = base;
        this.lookup = lookup;
    }

    private BakedModel forStack(ItemStack stack) {
        CustomModelData marker = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        boolean preview = marker != null && marker.value() == 1;
        Map<String, Integer> fitted = stack.getOrDefault(ModContent.AUGMENTS, Map.of());
        StringBuilder key = new StringBuilder(preview ? "p" : "h");
        for (String name : Names.AUGMENTS) {
            key.append(fitted.getOrDefault(name, 0));
        }
        return cache.computeIfAbsent(key.toString(), k -> {
            List<BakedModel> parts = new ArrayList<>();
            parts.add(lookup.apply(preview ? PREVIEW_HELD : HELD));
            for (String name : Names.AUGMENTS) {
                int tier = fitted.getOrDefault(name, 0);
                if (tier > 0) {
                    parts.add(lookup.apply(piece(name, tier, preview)));
                }
            }
            return new Joined(parts);
        });
    }

    /** The pieces drawn together, with the first one's look and transforms. */
    private static final class Joined implements BakedModel {
        private final List<BakedModel> parts;

        Joined(List<BakedModel> parts) {
            this.parts = parts;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            List<BakedQuad> quads = new ArrayList<>();
            for (BakedModel part : parts) {
                quads.addAll(part.getQuads(state, side, random));
            }
            return quads;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return parts.get(0).useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return parts.get(0).isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return parts.get(0).usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return parts.get(0).getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return parts.get(0).getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return base.getQuads(state, side, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return base.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return base.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return base.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return base.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return base.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }
}
