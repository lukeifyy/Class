package net.asuramc.asuraclass.storage;

import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.PlayerProfile;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SQLite persistence. A single dedicated thread owns the connection, so every load/save is strictly ordered
 * (a save issued on quit always finishes before the next load on rejoin). Nothing here touches the Bukkit API.
 */
public final class SqliteStorage implements AutoCloseable {
    private final File file;
    private final Logger log;
    private final ExecutorService exec;
    private Connection conn;
    private final int maxLevel;

    public SqliteStorage(File file, Logger log, int maxLevel) {
        this.file = file;
        this.log = log;
        this.maxLevel = maxLevel;
        this.exec = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "AsuraClass-DB");
            t.setDaemon(false);
            return t;
        });
    }

    public void init() throws Exception {
        submit(() -> {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists() && !parent.mkdirs()) throw new SQLException("cannot create " + parent);
            Class.forName("org.sqlite.JDBC");
            conn = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA busy_timeout=5000");
                st.execute("CREATE TABLE IF NOT EXISTS players(uuid TEXT PRIMARY KEY, name TEXT, active_class TEXT, "
                        + "selected_title TEXT, last_switch INTEGER NOT NULL DEFAULT 0, gui_pref TEXT NOT NULL DEFAULT 'AUTO')");
                st.execute("CREATE TABLE IF NOT EXISTS class_progress(uuid TEXT NOT NULL, class_id TEXT NOT NULL, "
                        + "level INTEGER NOT NULL, exp INTEGER NOT NULL, total_exp INTEGER NOT NULL, first_evo TEXT, final_evo TEXT, "
                        + "mobs INTEGER NOT NULL DEFAULT 0, elites INTEGER NOT NULL DEFAULT 0, bosses INTEGER NOT NULL DEFAULT 0, "
                        + "dungeon_bosses INTEGER NOT NULL DEFAULT 0, playtime INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(uuid, class_id))");
                st.execute("CREATE TABLE IF NOT EXISTS titles(uuid TEXT NOT NULL, title_id TEXT NOT NULL, PRIMARY KEY(uuid, title_id))");
                st.execute("CREATE TABLE IF NOT EXISTS ability_uses(uuid TEXT NOT NULL, class_id TEXT NOT NULL, ability_id TEXT NOT NULL, "
                        + "uses INTEGER NOT NULL, PRIMARY KEY(uuid, class_id, ability_id))");
            }
            return null;
        }).get(30, TimeUnit.SECONDS);
    }

    private <T> CompletableFuture<T> submit(Callable<T> c) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return c.call();
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, exec);
    }

    /** Loads (or creates a fresh) profile. Never returns null; fails the future on database errors. */
    public CompletableFuture<PlayerProfile> load(UUID uuid, String name) {
        return submit(() -> {
            PlayerProfile p = new PlayerProfile(uuid, name);
            String id = uuid.toString();
            try (PreparedStatement ps = conn.prepareStatement("SELECT name, active_class, selected_title, last_switch, gui_pref FROM players WHERE uuid=?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        p.activeClass = rs.getString("active_class");
                        p.selectedTitle = rs.getString("selected_title");
                        p.lastSwitchMillis = rs.getLong("last_switch");
                        try {
                            p.guiPref = PlayerProfile.GuiPref.valueOf(rs.getString("gui_pref"));
                        } catch (Exception ignored) {
                            p.guiPref = PlayerProfile.GuiPref.AUTO;
                        }
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM class_progress WHERE uuid=?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ClassProgress c = new ClassProgress(rs.getString("class_id"));
                        c.level = Math.max(1, Math.min(maxLevel, rs.getInt("level")));
                        c.exp = Math.max(0, rs.getLong("exp"));
                        c.totalExp = Math.max(0, rs.getLong("total_exp"));
                        c.firstEvolution = rs.getString("first_evo");
                        c.finalEvolution = rs.getString("final_evo");
                        c.mobsKilled = rs.getLong("mobs");
                        c.elitesKilled = rs.getLong("elites");
                        c.bossesKilled = rs.getLong("bosses");
                        c.dungeonBossesKilled = rs.getLong("dungeon_bosses");
                        c.playtimeSeconds = rs.getLong("playtime");
                        p.progress.put(c.classId, c);
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT title_id FROM titles WHERE uuid=?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) p.titles.add(rs.getString(1));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement("SELECT class_id, ability_id, uses FROM ability_uses WHERE uuid=?")) {
                ps.setString(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        ClassProgress c = p.progress.get(rs.getString(1));
                        if (c != null) c.abilityUses.put(rs.getString(2), rs.getInt(3));
                    }
                }
            }
            return p;
        });
    }

    /** Saves a snapshot (must be a copy owned by the caller of this method, not the live profile). */
    public CompletableFuture<Void> save(PlayerProfile s) {
        return submit(() -> {
            String id = s.uuid.toString();
            boolean oldAuto = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO players(uuid,name,active_class,selected_title,last_switch,gui_pref) VALUES(?,?,?,?,?,?) "
                                + "ON CONFLICT(uuid) DO UPDATE SET name=excluded.name, active_class=excluded.active_class, "
                                + "selected_title=excluded.selected_title, last_switch=excluded.last_switch, gui_pref=excluded.gui_pref")) {
                    ps.setString(1, id);
                    ps.setString(2, s.name);
                    ps.setString(3, s.activeClass);
                    ps.setString(4, s.selectedTitle);
                    ps.setLong(5, s.lastSwitchMillis);
                    ps.setString(6, s.guiPref.name());
                    ps.executeUpdate();
                }
                for (String table : new String[]{"class_progress", "titles", "ability_uses"}) {
                    try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE uuid=?")) {
                        ps.setString(1, id);
                        ps.executeUpdate();
                    }
                }
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO class_progress(uuid,class_id,level,exp,total_exp,first_evo,final_evo,mobs,elites,bosses,dungeon_bosses,playtime) "
                                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?)")) {
                    for (ClassProgress c : s.progress.values()) {
                        ps.setString(1, id);
                        ps.setString(2, c.classId);
                        ps.setInt(3, c.level);
                        ps.setLong(4, c.exp);
                        ps.setLong(5, c.totalExp);
                        ps.setString(6, c.firstEvolution);
                        ps.setString(7, c.finalEvolution);
                        ps.setLong(8, c.mobsKilled);
                        ps.setLong(9, c.elitesKilled);
                        ps.setLong(10, c.bossesKilled);
                        ps.setLong(11, c.dungeonBossesKilled);
                        ps.setLong(12, c.playtimeSeconds);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                try (PreparedStatement ps = conn.prepareStatement("INSERT INTO titles(uuid,title_id) VALUES(?,?)")) {
                    for (String t : s.titles) {
                        ps.setString(1, id);
                        ps.setString(2, t);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                try (PreparedStatement ps = conn.prepareStatement("INSERT INTO ability_uses(uuid,class_id,ability_id,uses) VALUES(?,?,?,?)")) {
                    for (ClassProgress c : s.progress.values()) {
                        for (Map.Entry<String, Integer> e : c.abilityUses.entrySet()) {
                            ps.setString(1, id);
                            ps.setString(2, c.classId);
                            ps.setString(3, e.getKey());
                            ps.setInt(4, e.getValue());
                            ps.addBatch();
                        }
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (Exception e) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    log.log(Level.WARNING, "rollback failed", ex);
                }
                throw e;
            } finally {
                conn.setAutoCommit(oldAuto);
            }
            return null;
        });
    }

    /** Waits for queued work, then closes the connection. */
    @Override
    public void close() {
        exec.shutdown();
        try {
            if (!exec.awaitTermination(30, TimeUnit.SECONDS)) {
                log.warning("Database thread did not finish within 30s; forcing shutdown.");
                exec.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            exec.shutdownNow();
        }
        try {
            if (conn != null) conn.close();
        } catch (SQLException e) {
            log.log(Level.WARNING, "Error closing database", e);
        }
    }
}
