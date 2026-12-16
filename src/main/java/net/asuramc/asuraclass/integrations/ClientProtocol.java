package net.asuramc.asuraclass.integrations;

import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Looks up a player's client protocol version through ViaVersion (optional, via reflection so there is no hard
 * dependency). Returns -1 when ViaVersion is absent or the lookup fails. This is how legacy clients such as
 * Eaglercraft (1.8.8 = 47, 1.12.2 = 340) are recognised and given plain menus.
 */
public final class ClientProtocol {
    private static Method getVersion;
    private static boolean resolved;

    private ClientProtocol() {}

    public static boolean viaAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("ViaVersion");
    }

    public static int of(UUID id) {
        if (!viaAvailable()) return -1;
        try {
            Object api = Class.forName("com.viaversion.viaversion.api.Via").getMethod("getAPI").invoke(null);
            if (!resolved) {
                getVersion = Class.forName("com.viaversion.viaversion.api.ViaAPI").getMethod("getPlayerVersion", UUID.class);
                resolved = true;
            }
            Object v = getVersion.invoke(api, id);
            return v instanceof Integer i ? i : -1;
        } catch (Throwable t) {
            return -1;
        }
    }
}
