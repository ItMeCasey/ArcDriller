package com.itmecasey.arcdriller.compat.smwti;

import com.itmecasey.arcdriller.block.ChargingStationBlockEntity;
import com.itmecasey.arcdriller.compat.DockLines;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;

/** Show Me What This Is finds this by its annotation, so nothing here loads without it. */
@SmwtiPlugin
public class ArcSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            if (entity instanceof ChargingStationBlockEntity station && !station.drill().isEmpty()) {
                DockLines.lines(station).forEach(line -> tooltip.bar(line, DockLines.fraction(station.drill()), 0x35D6F0));
            }
        });
    }
}
