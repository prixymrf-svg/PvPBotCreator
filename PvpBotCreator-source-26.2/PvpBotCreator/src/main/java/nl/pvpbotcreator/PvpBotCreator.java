
package nl.pvpbotcreator;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public final class PvpBotCreator extends org.bukkit.plugin.java.JavaPlugin implements Listener {

    private final Map<UUID, Draft> drafts = new HashMap<>();
    private final Map<UUID, NPC> active = new HashMap<>();
    private final Map<UUID, BukkitTask> aiTasks = new HashMap<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PvP Bot Creator is gestart.");
    }

    @Override
    public void onDisable() {
        for (BukkitTask task : aiTasks.values()) task.cancel();

        for (NPC npc : active.values()) {
            if (npc.isSpawned()) npc.destroy();
        }

        active.clear();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Alleen spelers kunnen dit command gebruiken.");
            return true;
        }

        if (!player.hasPermission("pvpbotcreator.use")) {
            player.sendMessage("§cJe hebt geen toestemming.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("pvpbot")) {
            openSkinMenu(player);
            return true;
        }

        if (command.getName().equalsIgnoreCase("start")) {
            if (args.length == 2 && args[0].equalsIgnoreCase("bot")
                    && args[1].equalsIgnoreCase("duel")) {
                startDuel(player);
            } else {
                player.sendMessage("§eGebruik: /start bot duel");
            }
            return true;
        }

        if (command.getName().equalsIgnoreCase("restart")) {
            if (args.length == 2 && args[0].equalsIgnoreCase("last")
                    && args[1].equalsIgnoreCase("duel")) {
                restartDuel(player);
            } else {
                player.sendMessage("§eGebruik: /restart last duel");
            }
            return true;
        }

        return true;
    }

    private void openSkinMenu(Player p) {
        Inventory inv = Bukkit.createInventory(
                p,
                org.bukkit.event.inventory.InventoryType.ANVIL,
                "PvP Bot - Skinnaam"
        );

        inv.setItem(0, item(
                Material.NAME_TAG,
                "§eMinecraft-naam",
                "§7Vul bovenaan een Minecraft-naam in."
        ));

        drafts.put(p.getUniqueId(), new Draft());

        p.openInventory(inv);
        p.sendMessage("§6[PvPBot] §eVul bovenaan een Minecraft-naam in.");
        p.sendMessage("§7Klik daarna op het rechter naamkaartje.");
    }

    private void openDifficultyMenu(Player p) {
        Inventory inv = Bukkit.createInventory(p, 27, "PvP Difficulty");

        Material[] colors = {
                Material.GREEN_STAINED_GLASS_PANE,
                Material.GREEN_STAINED_GLASS_PANE,
                Material.LIME_STAINED_GLASS_PANE,
                Material.YELLOW_STAINED_GLASS_PANE,
                Material.YELLOW_STAINED_GLASS_PANE,
                Material.ORANGE_STAINED_GLASS_PANE,
                Material.ORANGE_STAINED_GLASS_PANE,
                Material.RED_STAINED_GLASS_PANE,
                Material.RED_STAINED_GLASS_PANE,
                Material.RED_STAINED_GLASS_PANE
        };

        for (int i = 0; i < 10; i++) {
            inv.setItem(i + 8, item(
                    colors[i],
                    "§eLevel " + (i + 1),
                    "§7Klik om deze moeilijkheid te kiezen."
            ));
        }

        p.openInventory(inv);
    }

    private void openKitMenu(Player p) {
        Inventory inv = Bukkit.createInventory(p, 27, "Kies jouw PvP-kit");

        inv.setItem(11, item(
                Material.DIAMOND_CHESTPLATE,
                "§bKit 1 - Diamond",
                "§7Diamond armor en zwaard"
        ));

        inv.setItem(13, item(
                Material.ENCHANTED_BOOK,
                "§dKit 2 - Enchanted Diamond",
                "§7Enchanted armor, shield en pearls"
        ));

        inv.setItem(15, item(
                Material.NETHERITE_CHESTPLATE,
                "§5Kit 3 - Netherite",
                "§7Netherite, potions en cobwebs"
        ));

        p.openInventory(inv);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;

        String title = e.getView().getTitle();

        if (!title.equals("PvP Difficulty")
                && !title.equals("Kies jouw PvP-kit")
                && !title.equals("PvP Bot - Skinnaam")) {
            return;
        }

        e.setCancelled(true);

        if (e.getClickedInventory() == null
                || e.getClickedInventory() != e.getView().getTopInventory()) {
            return;
        }

        Draft d = drafts.get(p.getUniqueId());
        if (d == null) return;

        // Skinnaam bevestigen via het rechter aambeeldslot
        if (title.equals("PvP Bot - Skinnaam")) {
            if (e.getSlot() != 2) return;

            if (!(e.getView().getTopInventory() instanceof AnvilInventory anvil)) {
                return;
            }

            String name = anvil.getRenameText();

            if (name == null || !name.matches("[A-Za-z0-9_]{3,16}")) {
                p.sendMessage("§cOngeldige Minecraft-naam!");
                return;
            }

            d.skin = name;
            d.stage = Stage.DIFFICULTY;

            p.sendMessage("§aSkinnaam gekozen: " + name);

            p.closeInventory();
            openDifficultyMenu(p);
            return;
        }

        // Moeilijkheid kiezen
        if (title.equals("PvP Difficulty")
                && e.getSlot() >= 8 && e.getSlot() <= 17) {

            d.difficulty = e.getSlot() - 7;
            d.stage = Stage.KIT;
            openKitMenu(p);
            return;
        }

        // Kit kiezen
        if (title.equals("Kies jouw PvP-kit")) {
            int slot = e.getSlot();

            if (slot == 11) d.kit = 1;
            else if (slot == 13) d.kit = 2;
            else if (slot == 15) d.kit = 3;
            else return;

            d.stage = Stage.READY;
            saveLast(p, d);
            p.closeInventory();
            spawnBot(p, d);
        }
    }

    private void spawnBot(Player owner, Draft d) {
        if (!Bukkit.getPluginManager().isPluginEnabled("Citizens")) {
            owner.sendMessage("§cCitizens is niet geïnstalleerd.");
            return;
        }

        removeActive(owner.getUniqueId());

        NPC npc;

        try {
            npc = CitizensAPI.getNPCRegistry().createNPC(
                    EntityType.PLAYER,
                    owner.getName() + "'s Bot"
            );

            npc.getOrAddTrait(SkinTrait.class).setSkinName(d.skin);
            npc.spawn(owner.getLocation().add(2, 0, 0));

        } catch (Exception ex) {
            owner.sendMessage("§cNPC kon niet worden gemaakt: " + ex.getMessage());
            getLogger().warning("NPC spawn mislukt: " + ex.getMessage());
            return;
        }

        active.put(owner.getUniqueId(), npc);
        equip(npc, d.kit);

        owner.sendMessage("§aJe PvP-bot is gespawned!");
        owner.sendMessage("§7Skin: " + d.skin + " | Level: " + d.difficulty);
        owner.sendMessage("§eTyp /start bot duel om te beginnen.");
    }

    private void equip(NPC npc, int kit) {
        if (!(npc.getEntity() instanceof Player bot)) return;

        PlayerInventory inv = bot.getInventory();

        Material armor = kit == 3
                ? Material.NETHERITE_HELMET : Material.DIAMOND_HELMET;
        Material chest = kit == 3
                ? Material.NETHERITE_CHESTPLATE : Material.DIAMOND_CHESTPLATE;
        Material legs = kit == 3
                ? Material.NETHERITE_LEGGINGS : Material.DIAMOND_LEGGINGS;
        Material boots = kit == 3
                ? Material.NETHERITE_BOOTS : Material.DIAMOND_BOOTS;

        inv.setHelmet(new ItemStack(armor));
        inv.setChestplate(new ItemStack(chest));
        inv.setLeggings(new ItemStack(legs));
        inv.setBoots(new ItemStack(boots));

        ItemStack sword = new ItemStack(
                kit == 3 ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD
        );

        if (kit >= 2) {
            sword.addEnchantment(Enchantment.SHARPNESS, kit == 3 ? 5 : 3);
            sword.addEnchantment(Enchantment.UNBREAKING, 3);
        }

        inv.setItemInMainHand(sword);

        if (kit >= 2) {
            inv.addItem(new ItemStack(Material.ENDER_PEARL, 16));
            inv.setItemInOffHand(new ItemStack(Material.SHIELD));
        }

        if (kit == 3) {
            inv.addItem(new ItemStack(Material.COBWEB, 8));
            inv.addItem(new ItemStack(Material.SPLASH_POTION, 3));

            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED, Integer.MAX_VALUE, 0
            ));

            bot.addPotionEffect(new PotionEffect(
                    PotionEffectType.RESISTANCE, Integer.MAX_VALUE, 0
            ));
        }

        if (kit >= 2) {
            ItemStack[] armorPieces = {
                    inv.getHelmet(),
                    inv.getChestplate(),
                    inv.getLeggings(),
                    inv.getBoots()
            };

            for (ItemStack piece : armorPieces) {
                if (piece != null) {
                    piece.addEnchantment(
                            Enchantment.PROTECTION,
                            kit == 3 ? 4 : 2
                    );
                    piece.addEnchantment(Enchantment.UNBREAKING, 3);
                }
            }
        }
    }

    private void startDuel(Player owner) {
        NPC npc = active.get(owner.getUniqueId());

        if (npc == null || !npc.isSpawned()) {
            owner.sendMessage("§cJe hebt nog geen bot. Gebruik /pvpbot.");
            return;
        }

        Draft d = loadLast(owner);

        if (d == null) {
            owner.sendMessage("§cGeen opgeslagen duel gevonden.");
            return;
        }

        stopAI(owner.getUniqueId());
        owner.sendMessage("§cHet duel begint!");

        npc.getNavigator().getDefaultParameters()
                .speedModifier(0.9f + d.difficulty * 0.045f)
                .range(30);

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (!owner.isOnline() || !npc.isSpawned()
                    || !(npc.getEntity() instanceof Player bot)
                    || !owner.isValid() || owner.isDead()) {
                removeActive(owner.getUniqueId());
                return;
            }

            if (!npc.getNavigator().isNavigating()) {
                npc.getNavigator().setTarget(owner.getLocation());
            }

            double distance = bot.getLocation().distance(owner.getLocation());

            if (distance <= 3.2) {
                bot.swingMainHand();
                double damage = 1.8 + d.difficulty * 0.42;
                owner.damage(damage, bot);
            }

        }, 1L, Math.max(4L, 12L - d.difficulty));

        aiTasks.put(owner.getUniqueId(), task);
    }

    private void restartDuel(Player p) {
        Draft d = loadLast(p);

        if (d == null) {
            p.sendMessage("§cJe hebt nog geen vorig duel opgeslagen.");
            return;
        }

        spawnBot(p, d);
        p.sendMessage("§aJe vorige botconfiguratie is opnieuw geladen.");
    }

    private void saveLast(Player p, Draft d) {
        getConfig().set("players." + p.getUniqueId() + ".skin", d.skin);
        getConfig().set("players." + p.getUniqueId() + ".difficulty", d.difficulty);
        getConfig().set("players." + p.getUniqueId() + ".kit", d.kit);
        saveConfig();
    }

    private Draft loadLast(Player p) {
        String path = "players." + p.getUniqueId();

        if (!getConfig().contains(path + ".skin")) return null;

        Draft d = new Draft();
        d.skin = getConfig().getString(path + ".skin", "Steve");
        d.difficulty = getConfig().getInt(path + ".difficulty", 5);
        d.kit = getConfig().getInt(path + ".kit", 1);
        d.stage = Stage.READY;

        return d;
    }

    private void removeActive(UUID id) {
        stopAI(id);

        NPC npc = active.remove(id);

        if (npc != null) {
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
        }
    }

    private void stopAI(UUID id) {
        BukkitTask task = aiTasks.remove(id);
        if (task != null) task.cancel();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        removeActive(e.getPlayer().getUniqueId());
        drafts.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onDeath(EntityDeathEvent e) {
        for (Map.Entry<UUID, NPC> entry : new HashMap<>(active).entrySet()) {
            NPC npc = entry.getValue();

            if (npc.isSpawned()
                    && npc.getEntity().getUniqueId().equals(e.getEntity().getUniqueId())) {

                UUID ownerId = entry.getKey();
                stopAI(ownerId);
                active.remove(ownerId);

                Player owner = Bukkit.getPlayer(ownerId);

                if (owner != null) {
                    owner.sendMessage("§aJe bot is verslagen! Gebruik /restart last duel.");
                }

                Bukkit.getScheduler().runTaskLater(this, (Runnable) npc::destroy, 1L);
            }
        }
    }

    private ItemStack item(Material material, String name, String lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(List.of(lore));
        stack.setItemMeta(meta);
        return stack;
    }

    private enum Stage {
        SKIN, DIFFICULTY, KIT, READY
    }

    private static final class Draft {
        String skin = "Steve";
        int difficulty = 5;
        int kit = 1;
        Stage stage = Stage.SKIN;
    }
}
