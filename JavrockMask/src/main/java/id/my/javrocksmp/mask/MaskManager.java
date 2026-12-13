package id.my.javrocksmp.mask;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MaskManager implements Listener {

    private final JavrockMask plugin;
    private final Map<UUID, LivingEntity> activeMasks = new HashMap<>();
    private final BukkitTask syncTask;

    public MaskManager(JavrockMask plugin) {
        this.plugin = plugin;
        this.syncTask = Bukkit.getScheduler().runTaskTimer(plugin, this::syncAllEntities, 1L, 1L);
    }

    public boolean applyMask(Player player, EntityType type) {
        if (!type.isAlive() || !type.isSpawnable() || type == EntityType.PLAYER || type == EntityType.ARMOR_STAND) {
            return false;
        }

        removeMask(player, false);

        Location loc = player.getLocation();
        Entity spawned = player.getWorld().spawnEntity(loc, type);
        if (!(spawned instanceof LivingEntity living)) {
            spawned.remove();
            return false;
        }

        living.setInvulnerable(true);
        living.setSilent(true);
        living.setCollidable(false);
        living.setRemoveWhenFarAway(false);
        living.setPersistent(false);
        living.setGravity(false);

        if (living instanceof Mob mob) {
            mob.setAI(false);
            mob.setAware(false);
        }

        player.hideEntity(plugin, living);

        for (Player other : Bukkit.getOnlinePlayers()) {
            if (!other.equals(player)) {
                other.hidePlayer(plugin, player);
            }
        }
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false, false));

        activeMasks.put(player.getUniqueId(), living);
        return true;
    }

    public boolean removeMask(Player player, boolean notify) {
        LivingEntity entity = activeMasks.remove(player.getUniqueId());
        if (entity != null && !entity.isDead()) {
            entity.remove();
        }

        player.removePotionEffect(PotionEffectType.INVISIBILITY);
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (!other.equals(player)) {
                other.showPlayer(plugin, player);
            }
        }
        return entity != null;
    }

    public boolean isMasked(Player player) {
        return activeMasks.containsKey(player.getUniqueId());
    }

    public EntityType getCurrentMask(Player player) {
        LivingEntity entity = activeMasks.get(player.getUniqueId());
        return entity != null ? entity.getType() : null;
    }

    private void syncAllEntities() {
        var iterator = activeMasks.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            LivingEntity entity = entry.getValue();

            if (player == null || !player.isOnline()) {
                if (entity != null && !entity.isDead()) {
                    entity.remove();
                }
                iterator.remove();
                continue;
            }

            if (entity == null || entity.isDead()) {
                iterator.remove();
                removeMask(player, false);
                continue;
            }

            Location target = player.getLocation();
            if (!entity.getWorld().equals(target.getWorld())) {
                EntityType type = entity.getType();
                entity.remove();
                iterator.remove();
                Bukkit.getScheduler().runTask(plugin, () -> applyMask(player, type));
                continue;
            }

            entity.teleport(target);
            entity.setBodyYaw(target.getYaw());
            entity.setHeadRotation(target.getYaw());

            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.equals(player) && other.canSee(player)) {
                    other.hidePlayer(plugin, player);
                }
            }
        }
    }

    public void removeAllMasks() {
        if (syncTask != null) {
            syncTask.cancel();
        }
        for (UUID uuid : activeMasks.keySet().toArray(new UUID[0])) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                removeMask(player, false);
            } else {
                LivingEntity entity = activeMasks.remove(uuid);
                if (entity != null && !entity.isDead()) {
                    entity.remove();
                }
            }
        }
        activeMasks.clear();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        removeMask(event.getPlayer(), false);
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        LivingEntity entity = activeMasks.get(event.getPlayer().getUniqueId());
        if (entity != null && event.getTo() != null && entity.getWorld().equals(event.getTo().getWorld())) {
            entity.teleport(event.getTo());
        }
    }

    @EventHandler
    public void onMaskEntityDamage(EntityDamageEvent event) {
        if (activeMasks.containsValue(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMaskTarget(EntityTargetEvent event) {
        if (activeMasks.containsValue(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerHitOwnMask(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            LivingEntity own = activeMasks.get(player.getUniqueId());
            if (own != null && own.equals(event.getEntity())) {
                event.setCancelled(true);
            }
        }
    }
}
