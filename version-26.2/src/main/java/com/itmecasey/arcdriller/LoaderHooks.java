package com.itmecasey.arcdriller;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import java.util.function.Function;
import net.minecraft.world.item.Item;

/** Things a loader sets before the content is built. Kept apart from {@link ModContent}, whose static setup must not run early. */
public final class LoaderHooks {
    /** A loader that needs its own drill class (Forge, for the client extensions) replaces this. */
    public static Function<Item.Properties, ArcDrillItem> drillFactory = ArcDrillItem::new;

    private LoaderHooks() {
    }
}
