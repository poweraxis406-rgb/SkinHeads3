package fr.amethyste.spawners.listener;

import fr.amethyste.spawners.stack.StackManager;
import fr.amethyste.spawners.stack.StackedMob;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustByBlockEvent;
import org.bukkit.event.entity.EntityCombustByEntityEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.WorldUnloadEvent;

import java.util.UUID;

public class StackListener implements Listener {

    private final StackManager stacks;

    public StackListener(StackManager stacks) {
        this.stacks = stacks;
    }

    /** Mort du mob visible : le suivant de la pile apparaît au même endroit. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        StackedMob stack = stacks.byEntity(event.getEntity());
        if (stack == null) return;
        stacks.onVisibleDeath(stack, event.getEntity().getLocation());
    }

    /** Le soleil ne fait pas brûler les mobs empilés (le feu d'une source reste actif). */
    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent event) {
        if (event instanceof EntityCombustByEntityEvent || event instanceof EntityCombustByBlockEvent) return;
        if (stacks.byEntity(event.getEntity()) != null) event.setCancelled(true);
    }

    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        UUID id = event.getWorld().getUID();
        stacks.destroyIf(s -> s.visible().getWorld().getUID().equals(id));
    }
}
