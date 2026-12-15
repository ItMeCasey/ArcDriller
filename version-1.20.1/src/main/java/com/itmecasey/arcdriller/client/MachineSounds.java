package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.DrillRules;
import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.block.ChargingStationBlock;
import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The looping hums: one for each running beam and each charging dock, fading in and out. */
public final class MachineSounds {
    private static final Map<Object, Loop> LOOPS = new HashMap<>();

    private MachineSounds() {
    }

    /** Called every client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LOOPS.values().removeIf(loop -> loop.isStopped() || !minecraft.getSoundManager().isActive(loop));
        if (minecraft.level == null) {
            return;
        }
        for (Player player : minecraft.level.players()) {
            start(player.getUUID(), ModContent.BEAM_HUM, SoundSource.PLAYERS, player::position,
                    () -> player.isAlive() && player.level() == minecraft.level && BeamRenderer.target(player, 1.0F) != null,
                    () -> volume(player));
        }
    }

    /** Called every client tick for each charging station. */
    public static void dock(ChargingStationBlockEntity station) {
        start(station.getBlockPos(), ModContent.DOCK_HUM, SoundSource.BLOCKS, () -> Vec3.atCenterOf(station.getBlockPos()), () -> {
            BlockState state = station.getBlockState();
            return !station.isRemoved() && station.getLevel() == Minecraft.getInstance().level
                    && state.getValue(ChargingStationBlock.CHARGING);
        }, () -> 1.0F);
    }

    /** A short run of pops for the blocks a drill broke, one a tick: more for a bigger cut, but never one each. */
    public static void pops(BlockPos pos, int blocks, float volume) {
        if (volume <= 0) {
            return;
        }
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        RandomSource random = SoundInstance.createUnseededRandom();
        int count = DrillRules.pops(blocks);
        for (int i = 0; i < count; i++) {
            SoundInstance pop = new SimpleSoundInstance(ModContent.BLOCK_POP, SoundSource.BLOCKS, (count > 1 ? 0.8F : 1.0F) * volume,
                    0.9F + random.nextFloat() * 0.25F, SoundInstance.createUnseededRandom(), pos);
            if (i == 0) {
                sounds.play(pop);
            } else {
                sounds.playDelayed(pop, i);
            }
        }
    }

    /** How loud the player has set the drill in their hand, 0 to 1. */
    public static float volume(Player player) {
        ItemStack held = player.getMainHandItem().getItem() instanceof ArcDrillItem ? player.getMainHandItem() : player.getOffhandItem();
        return ArcDrillItem.settings(held).volume() / 100.0F;
    }

    /** How many hums are playing, for the dev checks. */
    public static int playing() {
        return LOOPS.size();
    }

    private static void start(Object key, SoundEvent sound, SoundSource source, Supplier<Vec3> at, BooleanSupplier on,
                              Supplier<Float> gain) {
        if (!LOOPS.containsKey(key) && on.getAsBoolean()) {
            Loop loop = new Loop(sound, source, at, on, gain);
            LOOPS.put(key, loop);
            Minecraft.getInstance().getSoundManager().play(loop);
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float FADE = 0.2F;

        private final Supplier<Vec3> at;
        private final BooleanSupplier on;

        private final Supplier<Float> gain;
        private float fade = FADE;

        Loop(SoundEvent sound, SoundSource source, Supplier<Vec3> at, BooleanSupplier on, Supplier<Float> gain) {
            super(sound, source, SoundInstance.createUnseededRandom());
            this.at = at;
            this.on = on;
            this.gain = gain;
            looping = true;
            delay = 0;
            volume = FADE * gain.get();
            move();
        }

        private void move() {
            Vec3 position = at.get();
            x = position.x;
            y = position.y;
            z = position.z;
        }

        /** A muted drill still has its hum running, so turning it up is heard at once. */
        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            move();
            fade = com.itmecasey.arcdriller.Java17.clamp(fade + (on.getAsBoolean() ? FADE : -FADE), 0.0F, 1.0F);
            volume = fade * gain.get();
            if (fade == 0.0F) {
                stop();
            }
        }
    }
}
