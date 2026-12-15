package com.itmecasey.arcdriller.dev;

import com.itmecasey.arcdriller.script.ScriptEvents;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Development only. With ModJS on the classpath, runs a real script against the ArcDriller global through ModJS's own binding
 * hook. Null when ModJS is absent, "" when it all worked, otherwise what went wrong.
 */
final class ModJsProbe {
    private ModJsProbe() {
    }

    static String run() {
        Class<?> extra;
        try {
            extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
        } catch (ClassNotFoundException e) {
            return null;
        }
        try {
            Field f = extra.getDeclaredField("PROVIDERS");
            f.setAccessible(true);
            Object provider = ((List<?>) f.get(null)).stream()
                    .filter(p -> p.toString().equals("ArcDriller binding")).findFirst().orElse(null);
            if (provider == null) {
                return "the mod did not register its binding";
            }
            Class<?> ctxClass = Class.forName("org.mozilla.javascript.Context");
            Object cx = ctxClass.getMethod("enter").invoke(null);
            try {
                Object scope = ctxClass.getMethod("initStandardObjects").invoke(cx);
                Class<?> typeClass = Class.forName("com.itmecasey.modjs.script.ScriptType");
                Object type = typeClass.getMethod("valueOf", String.class).invoke(null, "SERVER");
                Method install = null;
                for (Method m : Class.forName("com.itmecasey.modjs.script.BindingProvider").getMethods()) {
                    if (m.getName().equals("install")) {
                        install = m;
                    }
                }
                install.invoke(provider, type, cx, scope);
                Method eval = null;
                for (Method m : ctxClass.getMethods()) {
                    if (m.getName().equals("evaluateString") && m.getParameterCount() == 5 && m.getParameterTypes()[1] == String.class) {
                        eval = m;
                    }
                }
                Object first = eval.invoke(cx, scope, "var got = '';"
                        + "ArcDriller.on('mined', function (e) { got = e.player() + ':' + e.count(); });"
                        + "ArcDriller.augments().size() + ':' + ArcDriller.statsFor({width: 4}).get('width');", "probe", 1, null);
                ScriptEvents.fire(new ScriptEvents.Event("mined", "Steve", "minecraft:overworld", 0, 0, 0, "", 7, List.of()));
                Object got = eval.invoke(cx, scope, "got", "probe", 1, null);
                return String.valueOf(first).equals("10:5") && String.valueOf(got).equals("Steve:7") ? ""
                        : "unexpected script results " + first + " / " + got;
            } finally {
                ctxClass.getMethod("exit").invoke(null);
                ScriptEvents.clear("SERVER");
            }
        } catch (Throwable t) {
            return "probe failed: " + t;
        }
    }
}
