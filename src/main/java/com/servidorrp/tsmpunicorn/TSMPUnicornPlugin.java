package com.servidorrp.tsmpunicorn;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.event.block.Action;
import org.bukkit.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class TSMPUnicornPlugin extends JavaPlugin implements Listener {

    private final Random random = new Random();
    private NamespacedKey itemIdKey;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.itemIdKey = new NamespacedKey(this, "tsmp_item_id");
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("TSMPUnicorn activado.");
    }

    @EventHandler
    public void onHorseDeath(EntityDeathEvent event) {
        if (event.getEntityType() != EntityType.HORSE) return;
        if (!(event.getEntity() instanceof Horse)) return;

        FileConfiguration cfg = getConfig();
        boolean requirePlayerKill = cfg.getBoolean("require-player-kill", true);
        Player killer = event.getEntity().getKiller();
        if (requirePlayerKill && killer == null) return;

        double chance = cfg.getDouble("drop-chance", 0.10);
        double lootingBonus = cfg.getDouble("looting-bonus-per-level", 0.05);

        int lootingLevel = 0;
        if (killer != null && killer.getInventory().getItemInMainHand() != null) {
            lootingLevel = killer.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.LOOTING);
        }
        double finalChance = Math.min(1.0, chance + (Math.max(0, lootingLevel) * lootingBonus));

        if (random.nextDouble() <= finalChance) {
            event.getDrops().add(createItem("horn"));
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String id = getItemId(item);
        if (id == null) return;
        Player player = event.getPlayer();

        switch (id) {
            case "kit_medico": {
                event.setCancelled(true);
                if (onCooldown(player, "kit_medico", 30)) { player.sendMessage("§cKit médico en cooldown."); return; }
                player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 20 * 8, 1));
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 20 * 30, 0));
                player.playSound(player.getLocation(), Sound.ITEM_HONEY_BOTTLE_DRINK, 1f, 1f);
                consumeOne(player, item);
                player.sendMessage("§aUsaste un Kit Médico.");
                return;
            }
            case "bomba_humo": {
                event.setCancelled(true);
                if (onCooldown(player, "bomba_humo", 20)) { player.sendMessage("§cBomba de humo en cooldown."); return; }
                player.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, player.getLocation().add(0,1,0), 120, 2, 1, 2, 0.01);
                player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation().add(0,1,0), 60, 2, 0.5, 2, 0.02);
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 0.8f, 1.4f);
                for (org.bukkit.entity.Entity e : player.getNearbyEntities(4, 3, 4)) {
                    if (e instanceof LivingEntity) {
                        LivingEntity le = (LivingEntity) e;
                        le.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 20 * 4, 0));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 4, 1));
                    }
                }
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, 20 * 4, 0));
                consumeOne(player, item);
                player.sendMessage("§7¡Bomba de humo activada!");
                return;
            }
            case "caja_suministros": {
                event.setCancelled(true);
                consumeOne(player, item);
                player.getInventory().addItem(new ItemStack(Material.BREAD, 4));
                player.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE, 1));
                player.getInventory().addItem(new ItemStack(Material.TORCH, 8));
                player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 1f, 1.1f);
                player.sendMessage("§6Abriste una Caja de Suministros.");
                return;
            }
            case "waystone_runa": {
                event.setCancelled(true);
                if (onCooldown(player, "waystone_runa", 60)) { player.sendMessage("§cLa runa aún se está recargando."); return; }
                org.bukkit.Location dest = player.getRespawnLocation();
                if (dest == null) dest = player.getWorld().getSpawnLocation();
                player.teleport(dest);
                player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                player.sendMessage("§bLa runa te llevó a tu punto de regreso.");
                return;
            }
            case "llave_antigua":
            case "carta_sellada":
            case "fragmento_grieta":
                event.setCancelled(true);
                player.sendMessage("§7Este objeto es parte del lore/una misión. Úsalo con el NPC o evento correspondiente.");
                return;
            default:
                return;
        }
    }

    @EventHandler
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player)) return;
        if (!(event.getEntity() instanceof LivingEntity)) return;
        Player player = (Player) event.getDamager();
        ItemStack item = player.getInventory().getItemInMainHand();
        String id = getItemId(item);
        if (id == null) return;
        if (id.equals("daga_pacto")) {
            if (random.nextDouble() <= 0.25) {
                ((LivingEntity) event.getEntity()).addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * 3, 1));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, 1.3f);
            }
        }
    }

    private boolean onCooldown(Player player, String key, int seconds) {
        long now = System.currentTimeMillis();
        String mapKey = player.getUniqueId().toString() + ":" + key;
        // simple in-memory cooldown using player UUID in map key through hash
        UUID k = new UUID(player.getUniqueId().getMostSignificantBits() ^ key.hashCode(), player.getUniqueId().getLeastSignificantBits());
        Long until = cooldowns.get(k);
        if (until != null && until > now) return true;
        cooldowns.put(k, now + (seconds * 1000L));
        return false;
    }

    private void consumeOne(Player player, ItemStack item) {
        if (item.getAmount() <= 1) player.getInventory().setItemInMainHand(null);
        else item.setAmount(item.getAmount() - 1);
    }

    private String getItemId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage("Uso: /tsmpunicorn give <jugador> <horn|sword|pickaxe|axe|shovel|hoe|helmet|chestplate|leggings|boots|llave|carta|kit|humo|daga|fragmento|waystone|caja> [cantidad]");
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage("Jugador no encontrado o no está conectado: " + args[1]);
            return true;
        }

        String key = args[2].toLowerCase(Locale.ROOT);
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException ignored) {
                sender.sendMessage("Cantidad inválida: " + args[3]);
                return true;
            }
        }

        ItemStack item = createItem(key);
        if (item == null) {
            sender.sendMessage("Item desconocido: " + key);
            return true;
        }
        item.setAmount(amount);
        target.getInventory().addItem(item);
        sender.sendMessage("Entregado " + amount + "x " + key + " a " + target.getName());
        if (sender != target) {
            target.sendMessage("Recibiste " + amount + "x " + displayNameFor(key) + ".");
        }
        return true;
    }

    private ItemStack createItem(String key) {
        switch (key) {
            case "horn":
            case "cuerno":
            case "cuerno_unicornio":
                return build(Material.GOAT_HORN, 900100, "Cuerno de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP - Material mítico", "Úsalo para forjar equipo ancestral."), "unicorn_horn");
            case "sword":
            case "espada":
                return build(Material.NETHERITE_SWORD, 900001, "Espada de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjada con cuerno de unicornio."), "unicorn_sword");
            case "pickaxe":
            case "pico":
                return build(Material.NETHERITE_PICKAXE, 900002, "Pico de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjado con cuerno de unicornio."), "unicorn_pickaxe");
            case "axe":
            case "hacha":
                return build(Material.NETHERITE_AXE, 900003, "Hacha de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjada con cuerno de unicornio."), "unicorn_axe");
            case "shovel":
            case "pala":
                return build(Material.NETHERITE_SHOVEL, 900004, "Pala de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjada con cuerno de unicornio."), "unicorn_shovel");
            case "hoe":
            case "azada":
                return build(Material.NETHERITE_HOE, 900005, "Azada de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjada con cuerno de unicornio."), "unicorn_hoe");
            case "helmet":
            case "casco":
                return build(Material.NETHERITE_HELMET, 900011, "Casco de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Protección mítica y ligera."), "unicorn_helmet");
            case "chestplate":
            case "pechera":
                return build(Material.NETHERITE_CHESTPLATE, 900012, "Pechera de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjada con cuerno de unicornio."), "unicorn_chestplate");
            case "leggings":
            case "grebas":
                return build(Material.NETHERITE_LEGGINGS, 900013, "Grebas de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Forjadas con cuerno de unicornio."), "unicorn_leggings");
            case "boots":
            case "botas":
                return build(Material.NETHERITE_BOOTS, 900014, "Botas de Unicornio", NamedTextColor.LIGHT_PURPLE,
                        List.of("TSMP • Equipo ancestral", "Ligeras como un galope."), "unicorn_boots");
            case "llave":
            case "llave_antigua":
                return build(Material.TRIPWIRE_HOOK, 900201, "Llave Antigua", NamedTextColor.YELLOW,
                        List.of("TSMP • Objeto de misión", "Abre puertas que el tiempo olvidó."), "llave_antigua");
            case "carta":
            case "carta_sellada":
                return build(Material.PAPER, 900202, "Carta Sellada", NamedTextColor.WHITE,
                        List.of("TSMP • Objeto de misión", "Un mensaje que no debía ser leído... aún."), "carta_sellada");
            case "kit":
            case "kit_medico":
                return build(Material.PAPER, 900203, "Kit Médico", NamedTextColor.GREEN,
                        List.of("TSMP • Utilidad RP", "Cura rápida para emergencias."), "kit_medico");
            case "humo":
            case "bomba_humo":
                return build(Material.FIREWORK_STAR, 900204, "Bomba de Humo", NamedTextColor.GRAY,
                        List.of("TSMP • Evento / Combate RP", "Crea una distracción para escapar."), "bomba_humo");
            case "daga":
            case "daga_pacto":
                return build(Material.IRON_SWORD, 900205, "Daga del Pacto", NamedTextColor.DARK_PURPLE,
                        List.of("TSMP • Arma de lore", "Forjada para sellar juramentos en la noche."), "daga_pacto");
            case "fragmento":
            case "fragmento_grieta":
                return build(Material.AMETHYST_SHARD, 900206, "Fragmento de la Grieta", NamedTextColor.DARK_PURPLE,
                        List.of("TSMP • Reliquia de historia", "Vibra con una energía extraña."), "fragmento_grieta");
            case "waystone":
            case "runa":
            case "waystone_runa":
                return build(Material.LODESTONE, 900207, "Runa de Waystone", NamedTextColor.AQUA,
                        List.of("TSMP • Viaje / Utilidad RP", "Te lleva a tu punto de regreso."), "waystone_runa");
            case "caja":
            case "caja_suministros":
                return build(Material.CHEST, 900208, "Caja de Suministros", NamedTextColor.GOLD,
                        List.of("TSMP • Recompensa / Evento", "Contiene provisiones para el viaje."), "caja_suministros");
            default:
                return null;
        }
    }

    private ItemStack build(Material material, int cmd, String name, NamedTextColor color, List<String> loreLines, String id) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, color).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        for (int i = 0; i < loreLines.size(); i++) {
            NamedTextColor lineColor = (i == 0) ? NamedTextColor.DARK_PURPLE : NamedTextColor.GRAY;
            lore.add(Component.text(loreLines.get(i), lineColor).decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(lore);
        meta.setCustomModelData(cmd);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, id);

        // Make equipped armor use the unicorn armor texture from the resource pack (Java 1.21+)
        applyEquippable(meta, material);

        // Small balanced bonuses so it feels special but not OP
        applyAttributes(meta, material);

        item.setItemMeta(meta);
        return item;
    }

    private void applyEquippable(ItemMeta meta, Material material) {
        org.bukkit.inventory.EquipmentSlot slot = slotFor(material);
        if (slot == null) return;
        try {
            // Reflection to keep compatibility with Paper 1.21.1 API at compile time
            java.lang.reflect.Method getEq = meta.getClass().getMethod("getEquippable");
            Object eq = getEq.invoke(meta);
            if (eq == null) return;
            eq.getClass().getMethod("setSlot", org.bukkit.inventory.EquipmentSlot.class).invoke(eq, slot);
            eq.getClass().getMethod("setModel", NamespacedKey.class).invoke(eq, NamespacedKey.minecraft("unicorn"));
            meta.getClass().getMethod("setEquippable", eq.getClass()).invoke(meta, eq);
        } catch (Throwable ignored) {
            // If API version doesn't support this, crafting recipes/datapack will still work on 1.21+
        }
    }

    private void applyAttributes(ItemMeta meta, Material material) {
        // Keep defaults by only adding small extras via attribute modifiers
        // (Paper will keep base attributes unless overridden; we add modest bonuses)
        java.util.Map<org.bukkit.attribute.Attribute, org.bukkit.attribute.AttributeModifier> toAdd = new java.util.HashMap<>();
        org.bukkit.inventory.EquipmentSlot slot = slotFor(material);
        if (material == Material.NETHERITE_HELMET) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_helmet_health"), 2.0,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.HEAD));
        } else if (material == Material.NETHERITE_CHESTPLATE) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_ARMOR_TOUGHNESS,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_chest_toughness"), 1.0,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.CHEST));
        } else if (material == Material.NETHERITE_LEGGINGS) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_ARMOR_TOUGHNESS,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_legs_toughness"), 1.0,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.LEGS));
        } else if (material == Material.NETHERITE_BOOTS) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_MOVEMENT_SPEED,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_boots_speed"), 0.05,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_SCALAR, org.bukkit.inventory.EquipmentSlotGroup.FEET));
        } else if (material == Material.NETHERITE_SWORD) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_sword_damage"), 1.0,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.MAINHAND));
        } else if (material == Material.NETHERITE_AXE) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_axe_damage"), 1.0,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.MAINHAND));
        } else if (material == Material.NETHERITE_PICKAXE) {
            meta.addAttributeModifier(org.bukkit.attribute.Attribute.GENERIC_ATTACK_DAMAGE,
                new org.bukkit.attribute.AttributeModifier(new NamespacedKey(this, "unicorn_pick_damage"), 0.5,
                    org.bukkit.attribute.AttributeModifier.Operation.ADD_NUMBER, org.bukkit.inventory.EquipmentSlotGroup.MAINHAND));
        }
    }

    private org.bukkit.inventory.EquipmentSlot slotFor(Material material) {
        switch (material) {
            case NETHERITE_HELMET: return org.bukkit.inventory.EquipmentSlot.HEAD;
            case NETHERITE_CHESTPLATE: return org.bukkit.inventory.EquipmentSlot.CHEST;
            case NETHERITE_LEGGINGS: return org.bukkit.inventory.EquipmentSlot.LEGS;
            case NETHERITE_BOOTS: return org.bukkit.inventory.EquipmentSlot.FEET;
            default: return null;
        }
    }

    private String displayNameFor(String key) {
        ItemStack item = createItem(key);
        if (item == null || item.getItemMeta() == null || item.getItemMeta().displayName() == null) return key;
        return "el ítem";
    }
}
