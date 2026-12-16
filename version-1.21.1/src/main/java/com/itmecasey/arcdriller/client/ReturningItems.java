package com.itmecasey.arcdriller.client;

import com.itmecasey.arcdriller.net.HarvestPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

/** The items currently riding a beam back to a drill. Purely visual: the server already put them in the inventory. */
public final class ReturningItems {
    /** How long the trip takes. */
    public static final double TICKS = 16.0;

    public record Flight(int playerId, BlockPos pos, ItemStack stack, double start) {
    }

    private static final List<Flight> FLIGHTS = new ArrayList<>();

    private ReturningItems() {
    }

    public static void add(HarvestPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        MachineSounds.pops(payload.pos(), payload.blocks(),
                minecraft.level.getEntity(payload.playerId()) instanceof Player player ? MachineSounds.volume(player) : 1.0F);
        if (BeamRenderer.external) {
            BeamRenderer.externalItems.accept(payload);
            return;
        }
        double now = minecraft.level.getGameTime();
        for (int i = 0; i < payload.drops().size(); i++) {
            // stagger several drops so they string out along the stream
            FLIGHTS.add(new Flight(payload.playerId(), payload.pos(), payload.drops().get(i).copy(), now + i * 2.0));
        }
    }

    static List<Flight> active(double time) {
        // the second test drops flights left over from another world
        FLIGHTS.removeIf(f -> time - f.start() > TICKS || f.start() - time > 100.0);
        return FLIGHTS.stream().filter(f -> time >= f.start()).toList();
    }
}
