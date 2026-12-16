package com.itmecasey.arcdriller.neoforge;

import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.client.BeamRenderer;
import com.itmecasey.arcdriller.client.ReturningItems;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import com.itmecasey.arcdriller.net.HarvestPayload;
import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arceffects.client.ArcEffectsClient;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Draws the drill's beam and the items riding it with Arc Effects. */
public final class ArcBeams {
    private static final Vec3 FIRST_PERSON = new Vec3(0.56, -0.395, 0.995), THIRD_PERSON = new Vec3(0.14, -0.3, 1.05);
    private static final Set<UUID> SHOWING = new HashSet<>();

    private ArcBeams() {
    }

    public static void install() {
        BeamRenderer.external = true;
        BeamRenderer.externalItems = ArcBeams::harvest;
        BarelyCoreClient.tick(ArcBeams::tick);
    }

    private static Anchor muzzle(Player player, InteractionHand hand) {
        return Anchor.hand(player, hand, FIRST_PERSON, THIRD_PERSON);
    }

    private static UUID id(Player player, String part) {
        return UUID.nameUUIDFromBytes(("arcdriller:" + part + ":" + player.getId()).getBytes(StandardCharsets.UTF_8));
    }

    private static void tick(Minecraft minecraft) {
        Set<UUID> now = new HashSet<>();
        if (BeamRenderer.external && minecraft.level != null) {
            for (Player player : minecraft.level.players()) {
                BlockHitResult hit = BeamRenderer.target(player, 1.0F);
                if (hit == null) {
                    continue;
                }
                Upgrades upgrades = ArcDrillItem.upgrades(player.getUseItem());
                Anchor muzzle = muzzle(player, player.getUsedItemHand());
                float spread = (float) (1.0 + 0.14 * (Math.max(upgrades.width(), upgrades.height()) - 1));
                UUID beam = id(player, "beam");
                ArcEffectsClient.show(beam, ArcEffects.preset("drill").silent().from(muzzle)
                        .to(Anchor.look(player, upgrades.range())).spread(spread).power((float) upgrades.power()));
                now.add(beam);

                ArcEffects.Builder fan = ArcEffects.preset("drill_fan").silent().from(muzzle).power((float) upgrades.power());
                Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
                boolean any = false;
                for (Upgrades.Offset offset : upgrades.cut()) {
                    if (offset.forward() != 0 || offset.right() == 0 && offset.up() == 0) {
                        continue;
                    }
                    BlockPos at = DrillMining.place(hit.getBlockPos(), hit.getDirection(), player.getDirection(), offset);
                    if (!minecraft.level.getBlockState(at).isAir()) {
                        fan.at(Vec3.atCenterOf(at).add(normal.scale(0.53)));
                        any = true;
                    }
                }
                if (any) {
                    UUID id = id(player, "fan");
                    ArcEffectsClient.show(id, fan);
                    now.add(id);
                }
            }
        }
        for (UUID id : SHOWING) {
            if (!now.contains(id)) {
                ArcEffectsClient.remove(id);
            }
        }
        SHOWING.clear();
        SHOWING.addAll(now);
    }

    private static void harvest(HarvestPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level.getEntity(payload.playerId()) instanceof Player player) {
            List<ItemStack> drops = payload.drops().stream().map(ItemStack::copy).toList();
            ArcEffectsClient.carry(muzzle(player, player.getUsedItemHand()), Anchor.center(payload.pos()), drops, (int) ReturningItems.TICKS);
        }
    }
}
