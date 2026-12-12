package fr.amethyste.spawners.stack;

import fr.amethyste.spawners.item.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** Gère toutes les piles actives. Appelé uniquement depuis le thread principal. */
public class StackManager {

    private static final byte[] NO_DATA = new byte[0];

    private final JavaPlugin plugin;
    private final Map<UUID, StackedMob> stacks = new HashMap<>();

    public StackManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public StackedMob byEntity(Entity entity) {
        return entity == null ? null : stacks.get(entity.getUniqueId());
    }

    /** Cherche la pile du même type la plus proche dans le rayon donné. */
    public StackedMob findNear(Location center, EntityType type, double radius) {
        double r2 = radius * radius;
        StackedMob best = null;
        double bestDist = Double.MAX_VALUE;
        for (StackedMob s : stacks.values()) {
            Mob v = s.visible();
            if (s.type() != type || !v.isValid()) continue;
            if (!v.getWorld().equals(center.getWorld())) continue;
            double d = v.getLocation().distanceSquared(center);
            if (d <= r2 && d < bestDist) {
                best = s;
                bestDist = d;
            }
        }
        return best;
    }

    /** Crée un mob sans IA mais avec physique (gravité, knockback) et l'enregistre comme pile de 1. */
    public StackedMob create(Location at, EntityType type) {
        Entity raw = at.getWorld().spawnEntity(at, type, SpawnReason.SPAWNER);
        if (!(raw instanceof Mob mob)) {
            raw.remove();
            return null;
        }
        freeze(mob);
        StackedMob stack = new StackedMob(type, mob);
        stacks.put(stack.visibleId(), stack);
        refreshName(stack);
        return stack;
    }

    /** Ajoute un mob à une pile en gardant son état (variante) pour plus tard. */
    public void addTo(StackedMob stack, Location at) {
        int max = plugin.getConfig().getInt("engine.max-stack-size", 500);
        if (max > 0 && stack.count() >= max) return;
        stack.queued().addLast(capture(at, stack.type()));
        refreshName(stack);
    }

    /** À la mort du mob visible : le suivant de la pile prend sa place. */
    public void onVisibleDeath(StackedMob stack, Location deathLocation) {
        stacks.remove(stack.visibleId());
        byte[] next = stack.queued().pollFirst();
        if (next == null) return;

        World world = deathLocation.getWorld();
        Entity revived = null;
        try {
            if (next.length > 0) {
                revived = Bukkit.getUnsafe().deserializeEntity(next, world);
                if (!revived.spawnAt(deathLocation, SpawnReason.SPAWNER)) revived = null;
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Variante illisible, mob recréé normalement : " + t.getMessage());
            revived = null;
        }
        if (revived == null) {
            revived = world.spawnEntity(deathLocation, stack.type(), SpawnReason.SPAWNER);
        }
        if (!(revived instanceof Mob mob)) {
            revived.remove();
            return;
        }
        freeze(mob);
        stack.setVisible(mob);
        stacks.put(stack.visibleId(), stack);
        refreshName(stack);
    }

    public void refreshName(StackedMob stack) {
        Mob v = stack.visible();
        if (stack.count() <= 1) {
            v.customName(null);
            v.setCustomNameVisible(false);
            return;
        }
        String format = plugin.getConfig().getString("engine.stack-name", "&e&lx{count}");
        v.customName(Text.parse(format.replace("{count}", String.valueOf(stack.count()))));
        v.setCustomNameVisible(true);
    }

    /** Supprime une pile entière sans aucun drop. */
    public void destroy(StackedMob stack) {
        stacks.remove(stack.visibleId());
        stack.queued().clear();
        Mob v = stack.visible();
        if (v.isValid()) v.remove();
    }

    public void destroyAll() {
        for (StackedMob s : new ArrayList<>(stacks.values())) destroy(s);
    }

    public void destroyIf(Predicate<StackedMob> predicate) {
        for (StackedMob s : new ArrayList<>(stacks.values())) {
            if (predicate.test(s)) destroy(s);
        }
    }

    /**
     * setAware(false) (Paper) coupe l'IA mais garde la physique :
     * gravité, collisions, poussée de l'eau et recul fonctionnent normalement.
     */
    private void freeze(Mob mob) {
        mob.setAware(false);
        mob.setRemoveWhenFarAway(false);
        mob.setPersistent(false);
        mob.setCanPickupItems(false);
    }

    /** Sérialise un mob tout neuf (avec ses variantes aléatoires) sans l'ajouter au monde. */
    private byte[] capture(Location at, EntityType type) {
        try {
            Class<? extends Entity> cls = type.getEntityClass();
            if (cls == null) return NO_DATA;
            Entity e = at.getWorld().createEntity(at, cls);
            return Bukkit.getUnsafe().serializeEntity(e);
        } catch (Throwable t) {
            return NO_DATA;
        }
    }
}
