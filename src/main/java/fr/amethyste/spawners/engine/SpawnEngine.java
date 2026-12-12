package fr.amethyste.spawners.engine;

import fr.amethyste.spawners.stack.StackManager;
import fr.amethyste.spawners.stack.StackedMob;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Boucle principale : à intervalle fixe, parcourt les chunks autour des joueurs,
 * fait agir chaque spawner trouvé, puis supprime les piles sans spawner actif à proximité.
 */
public class SpawnEngine {

    private final JavaPlugin plugin;
    private final StackManager stacks;
    private BukkitTask task;

    public SpawnEngine(JavaPlugin plugin, StackManager stacks) {
        this.plugin = plugin;
        this.stacks = stacks;
    }

    public void start() {
        long interval = Math.max(1L, plugin.getConfig().getLong("engine.spawn-interval-ticks", 100L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    private void tick() {
        FileConfiguration cfg = plugin.getConfig();
        int chunkRadius = cfg.getInt("engine.active-chunk-radius", 2);
        int spawnRadius = cfg.getInt("engine.spawn-radius", 4);
        double stackRadius = cfg.getDouble("engine.stack-radius", 10);
        int perCycle = Math.max(1, cfg.getInt("engine.spawn-per-cycle", 1));

        Map<UUID, Set<Long>> seen = new HashMap<>();
        List<Location> active = new ArrayList<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            World world = player.getWorld();
            int pcx = player.getLocation().getBlockX() >> 4;
            int pcz = player.getLocation().getBlockZ() >> 4;
            Set<Long> done = seen.computeIfAbsent(world.getUID(), k -> new HashSet<>());

            for (int cx = pcx - chunkRadius; cx <= pcx + chunkRadius; cx++) {
                for (int cz = pcz - chunkRadius; cz <= pcz + chunkRadius; cz++) {
                    if (!world.isChunkLoaded(cx, cz)) continue;
                    if (!done.add(Chunk.getChunkKey(cx, cz))) continue;

                    Chunk chunk = world.getChunkAt(cx, cz);
                    for (BlockState state : chunk.getTileEntities(b -> b.getType() == Material.SPAWNER, false)) {
                        if (!(state instanceof CreatureSpawner spawner)) continue;
                        active.add(spawner.getLocation());
                        try {
                            for (int i = 0; i < perCycle; i++) {
                                runSpawner(spawner, spawnRadius, stackRadius);
                            }
                        } catch (Exception e) {
                            plugin.getLogger().warning("Erreur sur un spawner en "
                                    + spawner.getLocation() + " : " + e);
                        }
                    }
                }
            }
        }

        cleanup(active, spawnRadius + stackRadius + 2);
    }

    private void runSpawner(CreatureSpawner spawner, int spawnRadius, double stackRadius) {
        EntityType type = spawner.getSpawnedType();
        if (type == null) return;

        Location origin = spawner.getLocation().add(0.5, 0.5, 0.5);

        // Une pile du même type existe à proximité : on s'y ajoute, sans spawn réel.
        StackedMob near = stacks.findNear(origin, type, stackRadius);
        if (near != null) {
            stacks.addTo(near, origin);
            return;
        }

        Location free = findFreeSpot(origin, spawnRadius);
        if (free != null) stacks.create(free, type);
    }

    /** Un bloc libre (pieds et tête non solides, pas de liquide), sans condition de lumière ni de sol. */
    private Location findFreeSpot(Location origin, int radius) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        World world = origin.getWorld();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight() - 2;
        for (int attempt = 0; attempt < 25; attempt++) {
            int x = origin.getBlockX() + rnd.nextInt(-radius, radius + 1);
            int y = origin.getBlockY() + rnd.nextInt(-radius, radius + 1);
            int z = origin.getBlockZ() + rnd.nextInt(-radius, radius + 1);
            if (y < minY || y > maxY) continue;
            Block feet = world.getBlockAt(x, y, z);
            Block head = feet.getRelative(0, 1, 0);
            if (feet.isPassable() && head.isPassable() && !feet.isLiquid()) {
                return feet.getLocation().add(0.5, 0, 0.5);
            }
        }
        return null;
    }

    /**
     * Une pile n'existe que tant qu'un spawner actif (donc un joueur à moins de 2 chunks)
     * se trouve à portée : sinon elle est détruite en entier.
     */
    private void cleanup(List<Location> activeSpawners, double reach) {
        double reach2 = reach * reach;
        stacks.destroyIf(stack -> {
            Mob v = stack.visible();
            if (!v.isValid()) return true;
            Location at = v.getLocation();
            for (Location spawner : activeSpawners) {
                if (spawner.getWorld().equals(at.getWorld()) && spawner.distanceSquared(at) <= reach2) {
                    return false;
                }
            }
            return true;
        });
    }
}
