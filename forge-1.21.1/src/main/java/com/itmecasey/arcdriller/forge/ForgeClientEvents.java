package com.itmecasey.arcdriller.forge;

import com.itmecasey.arcdriller.ModContent;
import com.itmecasey.arcdriller.client.DrillModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelEvent;

/** Client-only model hooks: the drill is drawn from a base model and one piece per fitted augment. */
final class ForgeClientEvents {
    private ForgeClientEvents() {
    }

    static void pieces(ModelEvent.RegisterAdditional event) {
        DrillModel.pieces().forEach(id -> event.register(new ModelResourceLocation(id, "standalone")));
    }

    static void drill(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        models.computeIfPresent(new ModelResourceLocation(ModContent.id("arc_drill"), "inventory"),
                (key, model) -> DrillModel.wrap(model, id -> models.get(new ModelResourceLocation(id, "standalone"))));
    }
}
