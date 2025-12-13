package com.crimsonwarpedcraft.temperedshield;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Event listener for tempered shield mechanics.
 */
public class TemperedShieldListener implements Listener {

  private static final long LAVA_SAVE_DURATION_MS = 12_000;
  private final TemperedShieldPlugin plugin;

  /**
   * Creates a new tempered shield listener.
   *
   * @param plugin the plugin instance
   */
  @SuppressFBWarnings(value = "EI_EXPOSE_REP2",
      justification = "Plugin instance is intentionally stored for event handling")
  public TemperedShieldListener(TemperedShieldPlugin plugin) {
    this.plugin = plugin;
  }

  /**
   * Reduces damage to tempered shields.
   *
   * @param event the item damage event
   */
  @EventHandler(ignoreCancelled = true)
  public void onItemDamage(PlayerItemDamageEvent event) {
    ItemStack itemStack = event.getItem();
    if (!plugin.isTemperedShield(itemStack)) {
      return;
    }

    int reduced = Math.max(1, event.getDamage() / 3);
    event.setDamage(reduced);
  }

  /**
   * Handles lava damage for players with tempered shields.
   *
   * @param event the entity damage event
   */
  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onLavaContact(EntityDamageEvent event) {
    if (event.getCause() != DamageCause.LAVA || !(event.getEntity() instanceof Player player)) {
      return;
    }

    ItemStack shield = getActiveTemperedShield(player);
    if (shield == null) {
      clearTracking(player.getUniqueId());
      return;
    }

    if (!player.isBlocking()) {
      clearTracking(player.getUniqueId());
      return;
    }

    if (!isFacingFlowingLava(player)) {
      clearTracking(player.getUniqueId());
      return;
    }

    if (shouldBreakShield(player)) {
      breakShield(player, shield);
      return;
    }

    event.setCancelled(true);
    player.setFireTicks(0);
    plugin.damageTemperedShield(shield, 3);
  }

  /**
   * Cleans up tracking data when a player quits.
   *
   * @param event the player quit event
   */
  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    clearTracking(event.getPlayer().getUniqueId());
  }

  private boolean isFacingFlowingLava(Player player) {
    Vector direction = player.getLocation().getDirection();
    Block frontFeet = player.getLocation().clone().add(direction).getBlock();
    Block frontEyes = player.getEyeLocation().clone().add(direction).getBlock();
    return isFlowingLava(frontFeet) || isFlowingLava(frontEyes);
  }

  private boolean isFlowingLava(Block block) {
    if (block.getType() != Material.LAVA) {
      return false;
    }
    if (block.getBlockData() instanceof Levelled levelled) {
      return levelled.getLevel() > 0;
    }
    return false;
  }

  private ItemStack getActiveTemperedShield(Player player) {
    ItemStack main = player.getInventory().getItemInMainHand();
    if (plugin.isTemperedShield(main)) {
      return main;
    }
    ItemStack off = player.getInventory().getItemInOffHand();
    if (plugin.isTemperedShield(off)) {
      return off;
    }
    return null;
  }

  private boolean shouldBreakShield(Player player) {
    UUID id = player.getUniqueId();
    long now = System.currentTimeMillis();
    long started = plugin.getLavaSavingStarted(id);
    if (started == 0L) {
      plugin.setLavaSavingStarted(id, now);
      return false;
    }
    if (now - started >= LAVA_SAVE_DURATION_MS) {
      plugin.clearLavaSaving(id);
      return true;
    }
    return false;
  }

  private void breakShield(Player player, ItemStack shield) {
    ItemStack mainHand = player.getInventory().getItemInMainHand();
    ItemStack offHand = player.getInventory().getItemInOffHand();
    if (mainHand != null && (mainHand == shield || mainHand.isSimilar(shield))) {
      player.getInventory().setItemInMainHand(null);
    } else if (offHand != null && (offHand == shield || offHand.isSimilar(shield))) {
      player.getInventory().setItemInOffHand(null);
    } else {
      player.getInventory().removeItem(shield);
    }
    clearTracking(player.getUniqueId());
  }

  private void clearTracking(UUID uuid) {
    plugin.clearLavaSaving(uuid);
  }
}
