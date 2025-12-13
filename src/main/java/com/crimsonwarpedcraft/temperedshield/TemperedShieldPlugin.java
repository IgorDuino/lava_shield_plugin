package com.crimsonwarpedcraft.temperedshield;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import io.papermc.lib.PaperLib;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin class for Tempered Shield.
 */
public class TemperedShieldPlugin extends JavaPlugin {

  private NamespacedKey temperedShieldKey;
  private NamespacedKey recipeKey;
  private final Map<UUID, Long> lavaSavingStart = new ConcurrentHashMap<>();

  @Override
  public void onEnable() {
    PaperLib.suggestPaper(this);

    saveDefaultConfig();

    temperedShieldKey = new NamespacedKey(this, "tempered_shield");
    recipeKey = new NamespacedKey(this, "tempered_shield_upgrade");

    registerTemperedShieldRecipe();
    Bukkit.getPluginManager()
        .registerEvents(new TemperedShieldListener(this), this);
  }

  NamespacedKey getTemperedShieldKey() {
    return temperedShieldKey;
  }

  long getLavaSavingStarted(UUID playerId) {
    return lavaSavingStart.getOrDefault(playerId, 0L);
  }

  void setLavaSavingStarted(UUID playerId, long startedAt) {
    lavaSavingStart.put(playerId, startedAt);
  }

  void clearLavaSaving(UUID playerId) {
    lavaSavingStart.remove(playerId);
  }

  @SuppressFBWarnings(value = "RV_RETURN_VALUE_IGNORED_NO_SIDE_EFFECT",
      justification = "setItemMeta modifies the ItemStack in practice")
  ItemStack createTemperedShield() {
    ItemStack itemStack = new ItemStack(Material.SHIELD, 1);
    ItemMeta meta = itemStack.getItemMeta();
    if (meta != null) {
      meta.setDisplayName("Tempered Shield");
      meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
      meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
      meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
      PersistentDataContainer container = meta.getPersistentDataContainer();
      container.set(temperedShieldKey, PersistentDataType.BYTE, (byte) 1);
      itemStack.setItemMeta(meta);
    }
    return itemStack;
  }

  boolean isTemperedShield(ItemStack itemStack) {
    if (itemStack == null || itemStack.getType() != Material.SHIELD) {
      return false;
    }
    ItemMeta meta = itemStack.getItemMeta();
    if (meta == null) {
      return false;
    }
    PersistentDataContainer container = meta.getPersistentDataContainer();
    return container.has(temperedShieldKey, PersistentDataType.BYTE);
  }

  @SuppressFBWarnings(value = "RV_RETURN_VALUE_IGNORED_NO_SIDE_EFFECT",
      justification = "setItemMeta modifies the ItemStack in practice")
  void damageTemperedShield(ItemStack shield, int amount) {
    if (shield == null || amount <= 0) {
      return;
    }
    ItemMeta meta = shield.getItemMeta();
    if (meta instanceof Damageable damageable) {
      int newDamage = damageable.getDamage() + amount;
      if (newDamage >= shield.getType().getMaxDurability()) {
        shield.setAmount(0);
        return;
      }
      damageable.setDamage(newDamage);
      shield.setItemMeta(damageable);
    }
  }

  private void registerTemperedShieldRecipe() {
    SmithingTransformRecipe recipe = new SmithingTransformRecipe(
        recipeKey,
        createTemperedShield(),
        new RecipeChoice.MaterialChoice(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
        new RecipeChoice.MaterialChoice(Material.SHIELD),
        new RecipeChoice.MaterialChoice(Material.NETHERITE_INGOT)
    );

    if (Bukkit.getRecipe(recipeKey) != null) {
      Bukkit.removeRecipe(recipeKey);
    }
    Bukkit.addRecipe(recipe);
  }
}
