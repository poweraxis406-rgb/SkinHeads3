package fr.amethyste.spawners.command;

import fr.amethyste.spawners.config.RandomDefinition;
import fr.amethyste.spawners.config.SpawnerConfig;
import fr.amethyste.spawners.config.SpawnerDefinition;
import fr.amethyste.spawners.item.SpawnerItemFactory;
import fr.amethyste.spawners.item.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /spawners give <joueur> <id> [quantité] | list | reload */
public class SpawnersCommand implements TabExecutor {

    private static final String PERMISSION = "amethystespawners.admin";

    private final SpawnerConfig config;
    private final SpawnerItemFactory items;

    public SpawnersCommand(SpawnerConfig config, SpawnerItemFactory items) {
        this.config = config;
        this.items = items;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(Text.parse("&cTu n'as pas la permission."));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(Text.parse("&e/" + label + " give <joueur> <id> [quantité] &7| &e list &7| &e reload"));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                config.load();
                sender.sendMessage(Text.parse("&aConfiguration rechargée."));
            }
            case "list" -> {
                sender.sendMessage(Text.parse("&6Spawners : &f" + String.join(", ", config.spawners().keySet())));
                sender.sendMessage(Text.parse("&6Aléatoires : &f" + String.join(", ", config.randoms().keySet())));
            }
            case "give" -> give(sender, label, args);
            default -> sender.sendMessage(Text.parse("&cSous-commande inconnue."));
        }
        return true;
    }

    private void give(CommandSender sender, String label, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(Text.parse("&cUsage : /" + label + " give <joueur> <id> [quantité]"));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(Text.parse("&cJoueur introuvable : " + args[1]));
            return;
        }
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException e) {
                sender.sendMessage(Text.parse("&cQuantité invalide."));
                return;
            }
        }

        ItemStack item;
        SpawnerDefinition spawner = config.spawner(args[2]);
        RandomDefinition random = config.random(args[2]);
        if (spawner != null) {
            item = items.create(spawner);
        } else if (random != null) {
            item = items.createRandom(random);
        } else {
            sender.sendMessage(Text.parse("&cId inconnu : " + args[2] + " (voir /" + label + " list)"));
            return;
        }

        item.setAmount(amount);
        final ItemStack given = item;
        target.getInventory().addItem(given).values()
                .forEach(left -> target.getWorld().dropItemNaturally(target.getLocation(), left));
        sender.sendMessage(Text.parse("&a" + amount + "x " + args[2] + " donné à " + target.getName() + "."));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission(PERMISSION)) return out;

        if (args.length == 1) {
            out.addAll(List.of("give", "list", "reload"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            Bukkit.getOnlinePlayers().forEach(p -> out.add(p.getName()));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            out.addAll(config.spawners().keySet());
            out.addAll(config.randoms().keySet());
        }
        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(prefix));
        return out;
    }
}
