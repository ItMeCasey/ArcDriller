package com.itmecasey.arcdriller.fabric.mixin;

import com.itmecasey.arcdriller.ModContent;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Holds the drill out in both hands while it runs; Fabric has no hook for custom arm poses. */
@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    @Inject(method = "getArmPose(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
            at = @At("HEAD"), cancellable = true)
    private static void arcdriller$pose(AbstractClientPlayer player, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> info) {
        if (player.getItemInHand(hand).is(ModContent.DRILL) && player.isUsingItem() && player.getUsedItemHand() == hand) {
            info.setReturnValue(HumanoidModel.ArmPose.CROSSBOW_HOLD);
        }
    }
}
