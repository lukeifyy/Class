package net.asuramc.asuraclass.resourcepack;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.config.Text;
import net.asuramc.asuraclass.integrations.ClientProtocol;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;

import java.net.URI;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Decides, per player, whether menus use the resource-pack artwork or the plain vanilla look, and (optionally)
 * delivers the pack. The pack is optional: every menu works without it.
 */
public final class ResourcePackManager {
    private static final Pattern SHA1 = Pattern.compile("[0-9a-fA-F]{40}");

    private final AsuraClassPlugin plugin;
    private final Set<UUID> loaded = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Integer> protocols = new ConcurrentHashMap<>();
    private final Set<UUID> notified = ConcurrentHashMap.newKeySet();

    private volatile String globalMode = "auto";
    private volatile String delivery = "none";
    private volatile String url = "";
    private volatile String sha1 = "";
    private volatile UUID packId = UUID.randomUUID();
    private volatile boolean required;
    private volatile String prompt = "";
    private volatile int delayTicks = 40;
    private volatile boolean skipLegacy = true;
    private volatile boolean assumeLoaded;
    private volatile int legacyCutoff = 735;
    private volatile String msgDeclined = "";
    private volatile String msgFailed = "";

    public ResourcePackManager(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload(FileConfiguration gui, FileConfiguration rp) {
        globalMode = gui.getString("gui.mode", "auto").toLowerCase(Locale.ROOT);
        delivery = rp.getString("resourcepack.delivery", "none").toLowerCase(Locale.ROOT);
        url = rp.getString("resourcepack.url", "");
        sha1 = rp.getString("resourcepack.sha1", "");
        try {
            packId = UUID.fromString(rp.getString("resourcepack.pack-id", ""));
        } catch (IllegalArgumentException e) {
            packId = UUID.nameUUIDFromBytes("asuraclass-pack".getBytes());
        }
        required = rp.getBoolean("resourcepack.required", false);
        prompt = rp.getString("resourcepack.prompt", "");
        delayTicks = Math.max(1, rp.getInt("resourcepack.send-delay-ticks", 40));
        skipLegacy = rp.getBoolean("resourcepack.skip-legacy-clients", true);
        assumeLoaded = rp.getBoolean("resourcepack.assume-loaded", false);
        legacyCutoff = rp.getInt("resourcepack.legacy-protocol-cutoff", 735);
        msgDeclined = rp.getString("resourcepack.messages.declined", "");
        msgFailed = rp.getString("resourcepack.messages.failed", "");
        if (delivery.equals("plugin") && (url.isBlank() || !SHA1.matcher(sha1).matches())) {
            plugin.getLogger().warning("resourcepack.yml: delivery is 'plugin' but url/sha1 are missing or invalid - the pack will not be sent.");
        }
    }

    public boolean deliveryConfigured() {
        return delivery.equals("plugin") && !url.isBlank() && SHA1.matcher(sha1).matches();
    }

    // ------------------------------------------------------------------ decision
    public boolean isLegacy(Player p) {
        Integer v = protocols.get(p.getUniqueId());
        return v != null && v > 0 && v < legacyCutoff;
    }

    /** True if menus for this player should use the resource-pack artwork. */
    public boolean usePack(Player p) {
        if (p.hasPermission("asuraclass.gui.plain")) return false;
        PlayerProfile pr = plugin.classManager().profile(p);
        if (pr != null) {
            if (pr.guiPref == PlayerProfile.GuiPref.PLAIN) return false;
            if (pr.guiPref == PlayerProfile.GuiPref.PACK) return true;
        }
        if (globalMode.equals("plain")) return false;
        if (globalMode.equals("pack")) return true;
        if (isLegacy(p)) return false;
        if (loaded.contains(p.getUniqueId())) return true;
        return delivery.equals("external") && assumeLoaded;
    }

    // ------------------------------------------------------------------ lifecycle
    public void onJoin(Player p) {
        protocols.put(p.getUniqueId(), ClientProtocol.of(p.getUniqueId()));
        if (!deliveryConfigured()) return;
        if (skipLegacy && isLegacy(p)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) send(p);
        }, delayTicks);
    }

    public void onQuit(UUID id) {
        loaded.remove(id);
        protocols.remove(id);
        notified.remove(id);
    }

    public boolean send(Player p) {
        if (!deliveryConfigured()) return false;
        try {
            ResourcePackInfo info = ResourcePackInfo.resourcePackInfo()
                    .id(packId).uri(URI.create(url)).hash(sha1.toLowerCase(Locale.ROOT)).build();
            ResourcePackRequest.Builder b = ResourcePackRequest.resourcePackRequest().packs(info).required(required).replace(true);
            if (!prompt.isBlank()) b.prompt(Text.mm(prompt));
            p.sendResourcePacks(b.build());
            return true;
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Could not send resource pack to " + p.getName(), e);
            return false;
        }
    }

    public void onStatus(Player p, Status status) {
        UUID id = p.getUniqueId();
        switch (status) {
            case SUCCESSFULLY_LOADED -> loaded.add(id);
            case DECLINED -> {
                loaded.remove(id);
                tell(p, msgDeclined);
            }
            case FAILED_DOWNLOAD, FAILED_RELOAD, INVALID_URL -> {
                loaded.remove(id);
                tell(p, msgFailed);
            }
            case DISCARDED -> loaded.remove(id);
            default -> { /* ACCEPTED / DOWNLOADED: wait for the final result */ }
        }
    }

    private void tell(Player p, String mm) {
        if (mm == null || mm.isBlank() || !notified.add(p.getUniqueId())) return;
        p.sendMessage(Text.mm(mm));
    }
}
