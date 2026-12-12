package fr.amethyste.spawners.listener;

import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.config.SpawnerDefinition;
import fr.amethyste.spawners.item.SpawnerItemFactory;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/** Pose, casse et annulation du spawn vanilla. L'id du spawner est stocké dans le bloc lui-même. */
public class SpawnerListener implements Listener {

    private final SpawnerConfig config;
    private final SpawnerItemFactory items;

    public SpawnerListener(SpawnerConfig config, SpawnerItemFactory items) {
        this.config = config;
        this.items = items;
    }

    /** Pose réussie d'un item custom : on écrit le type de mob et l'id dans le bloc spawner. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        String id = items.readSpawnerId(event.getItemInHand());
        if (id == null) return;
        SpawnerDefinition def = config.spawner(id);
        if (def == null) return;
        Block block = event.getBlockPlaced();
        if (block.getType() != Material.SPAWNER) return;

        CreatureSpawner spawner = (CreatureSpawner) block.getState();
        spawner.setSpawnedType(def.entity());
        spawner.getPersistentDataContainer().set(items.spawnerKey(), PersistentDataType.STRING, def.id());
        spawner.update(true, false);
    }

    /** Items dont le matériau n'est pas SPAWNER (papier...) : on pose nous-mêmes le spawner. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        ItemStack hand = event.getItem();
        String id = items.readSpawnerId(hand);
        if (id == null) return;
        SpawnerDefinition def = config.spawner(id);
        if (def == null || def.baseMaterial() == Material.SPAWNER) return;

        event.setCancelled(true);

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(event.getBlockFace());
        if (!target.isEmpty() && !target.isReplaceable()) return;

        // On passe par un vrai BlockPlaceEvent pour respecter les protections (WorldGuard...).
        BlockState replaced = target.getState();
        target.setType(Material.SPAWNER, false);
        BlockPlaceEvent place = new BlockPlaceEvent(target, replaced, clicked, hand, player, true, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(place);
        if (place.isCancelled() || !place.canBuild()) {
            replaced.update(true, false);
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            hand.setAmount(hand.getAmount() - 1);
        }
    }

    /** Casser un spawner custom redonne l'item (n'importe quel outil). */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.SPAWNER) return;
        if (!(block.getState() instanceof CreatureSpawner spawner)) return;

        String id = spawner.getPersistentDataContainer().get(items.spawnerKey(), PersistentDataType.STRING);
        if (id == null) return;
        SpawnerDefinition def = config.spawner(id);
        if (def == null) return;

        event.setExpToDrop(0);
        event.setDropItems(false);
        if (event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), items.create(def));
    }

    /** Le spawn vanilla est désactivé pour tous les spawners : c'est le moteur du plugin qui prend le relais. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onVanillaSpawn(SpawnerSpawnEvent event) {
        event.setCancelled(true);
    }
}
