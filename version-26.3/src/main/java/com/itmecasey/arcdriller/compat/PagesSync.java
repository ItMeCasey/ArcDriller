package com.itmecasey.arcdriller.compat;

import com.itmecasey.arcdriller.net.PagesPayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraft.server.level.ServerPlayer;

/** Sends a player the Assembly Table's recipes; a loader calls it when a player joins and when data packs reload. */
public final class PagesSync {
    private PagesSync() {
    }

    public static void sendTo(ServerPlayer player) {
        BarelyCorePayloads.sendToPlayer(player, new PagesPayload(AssemblyPages.collect(player.level().getServer())));
    }
}
