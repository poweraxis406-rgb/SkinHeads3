package fr.amethyste.spawners.listener;

import fr.amethyste.spawners.config.RandomDefinition;
import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.config.SpawnerDefinition;
import fr.amethyste.spawners.item.RandomPicker;
import fr.amethyste.spawners.item.SpawnerItemFactory;
import fr.amethyste.spawners.item.Text;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Clic droit sur un item aléatoire : consomme l'item et donne un spawner tiré dans le pool. */
public class RandomSpawnerListener implements Listener {

    private final SpawnerConfig config;
    private final SpawnerItemFactory items;
    private final RandomPicker picker;

    public RandomSpawnerListener(SpawnerConfig config, SpawnerItemFactory items, RandomPicker picker) {
        this.config = config;
        this.items = items;
        this.picker = picker;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        ItemStack hand = event.getItem();
        String id = items.readRandomId(hand);
        if (id == null) return;

        event.setCancelled(true);
        RandomDefinition def = config.random(id);
        if (def == null) return;

        Player player = event.getPlayer();
        SpawnerDefinition result = picker.pick(def.pool());
        if (result == null) {
            player.sendMessage(Text.parse(def.emptyMessage()));
            return; // l'item n'est pas consommé
        }

        if (player.getGameMode() != GameMode.CREATIVE) {
            hand.setAmount(hand.getAmount() - 1);
        }
        player.getInventory().addItem(items.create(result)).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }
}
