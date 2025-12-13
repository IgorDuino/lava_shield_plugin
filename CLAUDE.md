# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a PaperMC/Spigot Minecraft server plugin that implements the **Tempered Shield** feature. The Tempered Shield is crafted at a smithing table using a Netherite Upgrade Template, a regular shield, and a Netherite Ingot. It provides enhanced lava protection with the following mechanics:

- Triple durability compared to normal shields (damage reduced by 1/3 on each hit)
- Blocks flowing lava when the player is facing it and actively blocking
- Protects for approximately 12 seconds of continuous lava contact before shattering
- Clears fire ticks while blocking lava
- Does NOT protect against lava from behind or lava source blocks

## Build Commands

```bash
# Build the plugin (includes checkstyle, spotbugs, and tests)
./gradlew build

# Build without running checks/tests
./gradlew shadowJar

# Run tests only
./gradlew test

# Run checkstyle only
./gradlew checkstyle

# Run spotbugs only
./gradlew spotbugs

# Create release build (renames JAR without version suffix)
./gradlew release
```

Built JARs are located in `build/libs/`. The project uses Shadow plugin to create shaded JARs.

## Code Architecture

### Plugin Structure

The plugin follows a standard Bukkit plugin architecture with two main classes:

1. **TemperedShieldPlugin** (`src/main/java/com/crimsonwarpedcraft/temperedshield/TemperedShieldPlugin.java`)
   - Main plugin class extending `JavaPlugin`
   - Manages tempered shield creation, identification, and damage mechanics
   - Registers the smithing table recipe (Netherite Upgrade Template + Shield + Netherite Ingot)
   - Uses `PersistentDataContainer` to mark shields as "tempered" using a `NamespacedKey`
   - Tracks lava protection timing using a `ConcurrentHashMap<UUID, Long>` for thread-safe player tracking
   - Provides methods: `isTemperedShield()`, `createTemperedShield()`, `damageTemperedShield()`
   - Manages lava protection timer state: `getLavaSavingStarted()`, `setLavaSavingStarted()`, `clearLavaSaving()`

2. **TemperedShieldListener** (`src/main/java/com/crimsonwarpedcraft/temperedshield/TemperedShieldListener.java`)
   - Event listener that handles all game events
   - `onItemDamage()`: Reduces damage to tempered shields by 2/3 (minimum 1 damage)
   - `onLavaContact()`: Core mechanic - cancels lava damage when player is blocking flowing lava with a tempered shield
   - `onQuit()`: Cleans up tracking data when players disconnect
   - Validates protection conditions: shield must be active, player must be blocking, and lava must be flowing (not source) and in front of player
   - Implements 12-second protection timer before shield shatters
   - Uses `isFlowingLava()` to distinguish flowing lava (Levelled > 0) from source blocks

### Key Design Patterns

- **Persistent Data**: Tempered shields are identified via NBT data stored in `PersistentDataContainer`, not by item name or lore
- **Concurrent Safety**: Player lava timer tracking uses `ConcurrentHashMap` for thread-safe access
- **Event Priority**: Lava damage handler uses `EventPriority.HIGH` to intercept damage before other plugins
- **State Management**: Lava protection timing is tracked per-player using `System.currentTimeMillis()` with automatic cleanup
- **Direction-based Protection**: Uses `player.getLocation().getDirection()` to check blocks in front of player at both foot and eye level

### Testing

Tests are located in `src/test/java/`. The project uses JUnit Jupiter (JUnit 5) for testing.

## Project Configuration

- **Java Version**: 21
- **PaperMC API**: 1.21.11-pre5-R0.1-SNAPSHOT
- **Build Tool**: Gradle with Shadow plugin for JAR shading
- **Code Quality**: Checkstyle (Google standard) and SpotBugs with FindSecBugs plugin
- **Package**: `com.crimsonwarpedcraft.temperedshield`

## Important Implementation Notes

- The plugin uses `PaperLib` for Paper server suggestions
- Shield identification relies on `PersistentDataContainer` with a custom `NamespacedKey`, not display names
- Lava flow detection uses `Levelled.getLevel() > 0` to identify flowing lava vs source blocks
- Shield breaking is handled by directly setting inventory slots to null (or removing item) after protection timer expires
- Player tracking state is cleaned up on disconnect and when protection conditions are no longer met
- Crafting uses `SmithingTransformRecipe` for Minecraft 1.20+ smithing table compatibility
