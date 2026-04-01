package me.wenwen.garytagger;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.atomic.AtomicInteger;

public class GaryTagger extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);

        getLogger().info("GaryTagger enabled");

        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                checkPlayer(player);
            }
        }, 0L, 100L);

        getLogger().info("[DEBUG] Scheduled player check every 100 ticks");
    }

    private void checkPlayer(Player player) {
        String name = player.getName().toLowerCase();

        // --- Tag g (Crash Loop) ---

        if (name.contains("gary") && !player.getScoreboardTags().contains("g")) {
            player.addScoreboardTag("g");
            getLogger().info("[INFO] Added scoreboard tag 'g' to player " + player.getName());
        }

        if (player.getScoreboardTags().contains("g")) {
            getLogger().info("[INFO] Player " + player.getName() + " has tag 'g', attempting to start crash loop");
            startCrashLoop(player);
        }

        // --- Tag v (Visitor / Restricted Mode) ---
        if (player.getScoreboardTags().contains("v")) {
            if (player.getGameMode() != GameMode.SURVIVAL) {
                player.setGameMode(GameMode.SURVIVAL);
            }
        }
    }

    // ==========================================
    // Event Listeners for 'v' tag restrictions
    // ==========================================

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.getPlayer().getScoreboardTags().contains("v")) {
            event.setCancelled(true);
            String blockName = event.getBlock().getType().name();
            event.getPlayer().sendMessage(ChatColor.RED + "You cannot break " + blockName + ".");
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (event.getPlayer().getScoreboardTags().contains("v")) {
            event.setCancelled(true);
            String blockName = event.getBlock().getType().name();
            event.getPlayer().sendMessage(ChatColor.RED + "You cannot place " + blockName + ".");
        }
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) {
            Player player = (Player) event.getDamager();
            if (player.getScoreboardTags().contains("v")) {
                event.setCancelled(true);
                String entityName = event.getEntity().getType().name();
                player.sendMessage(ChatColor.RED + "You cannot attack " + entityName + ".");
            }
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.getScoreboardTags().contains("v")) {
            if (event.getAction() == Action.PHYSICAL || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                event.setCancelled(true);
                if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
                    String blockName = event.getClickedBlock().getType().name();
                    player.sendMessage(ChatColor.RED + "You cannot use " + blockName + ".");
                }
            }
        }
    }

    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        if (event.getPlayer().getScoreboardTags().contains("v")) {
            event.setCancelled(true);
            String itemName = event.getItemDrop().getItemStack().getType().name();
            event.getPlayer().sendMessage(ChatColor.RED + "You cannot drop " + itemName + ".");
        }
    }

    @EventHandler
    public void onEntityPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player) {
            Player player = (Player) event.getEntity();
            if (player.getScoreboardTags().contains("v")) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getPlayer().getScoreboardTags().contains("v")) {
            event.setCancelled(true);
            String entityName = event.getRightClicked().getType().name();
            event.getPlayer().sendMessage(ChatColor.RED + "You cannot interact with " + entityName + ".");
        }
    }



    private void startCrashLoop(Player player) {
        final int maxTries = 20000;
        final int interval = 3;

        AtomicInteger taskIdHolder = new AtomicInteger();

        int taskId = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
            int tries = 0;

            @Override
            public void run() {
                if (!player.isOnline() || !player.getScoreboardTags().contains("g") || tries++ >= maxTries) {
                    Bukkit.getScheduler().cancelTask(taskIdHolder.get());
                    getLogger().info("[INFO] Crash loop stopped for player " + player.getName() + " after " + tries + " tries");
                    return;
                }
                crashTeleport(player);
            }
        }, 0L, interval).getTaskId();

        taskIdHolder.set(taskId);
        getLogger().info("[DEBUG] Crash loop scheduled for player " + player.getName() + " with task ID " + taskId);
    }

    private void crashTeleport(Player player) {
        World end = Bukkit.getWorld("world/DIM1");
        World overworld = Bukkit.getWorld("world");

        if (end == null) {
            getLogger().warning("[WARN] Failed to retrieve world 'world_the_end' for player " + player.getName());
            return;
        }

        if (overworld == null) {
            getLogger().warning("[WARN] Failed to retrieve world 'world' for player " + player.getName());
            return;
        }

        Location endLoc = new Location(end, 29999984, 2550, 29999984);
        player.teleport(endLoc);
        getLogger().info("[INFO] Teleported player " + player.getName() + " to END at " + endLoc);

        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (player.isOnline()) {
                Location spawn = overworld.getSpawnLocation();
                player.teleport(spawn);
                getLogger().info("[INFO] Returned player " + player.getName() + " to OVERWORLD spawn at " + spawn);
            }
        }, 1L);
    }

    @Override
    public void onDisable() {
        Bukkit.getScheduler().cancelTasks(this);
        getLogger().info("GaryTagger disabled, all tasks cancelled");
    }
}