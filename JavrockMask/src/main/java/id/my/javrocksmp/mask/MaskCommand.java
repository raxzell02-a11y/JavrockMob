package id.my.javrocksmp.mask;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public class MaskCommand implements CommandExecutor, TabCompleter {

    private static final Set<EntityType> BOSS_MOBS = Set.of(
            EntityType.ENDER_DRAGON,
            EntityType.WITHER,
            EntityType.WARDEN
    );

    private final JavrockMask plugin;
    private final MaskManager maskManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public MaskCommand(JavrockMask plugin, MaskManager maskManager) {
        this.plugin = plugin;
        this.maskManager = maskManager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Command ini hanya bisa digunakan oleh pemain.");
            return true;
        }

        if (command.getName().equalsIgnoreCase("unmask")) {
            handleUnmask(player);
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(mm.deserialize("<gradient:#0a2472:#00d2ff><bold>ᴊᴀᴠʀᴏᴄᴋ ᴍᴀꜱᴋ</bold></gradient> <dark_gray>»</dark_gray> <gray>Gunakan <white>/mask <mob></white> atau <white>/mask off</white>.</gray>"));
            return true;
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        if (input.equals("off") || input.equals("remove") || input.equals("clear")) {
            handleUnmask(player);
            return true;
        }

        if (input.equals("list")) {
            String list = getAvailableMobs(player).stream()
                    .map(t -> t.name().toLowerCase(Locale.ROOT))
                    .collect(Collectors.joining(", "));
            player.sendMessage(mm.deserialize("<gradient:#0a2472:#00d2ff><bold>ᴅᴀꜰᴛᴀʀ ᴍᴏʙ</bold></gradient> <dark_gray>»</dark_gray> <white>" + list + "</white>"));
            return true;
        }

        EntityType targetType;
        try {
            targetType = EntityType.valueOf(input.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            player.sendMessage(mm.deserialize("<red>✖ Mob <white>" + input + "</white> tidak ditemukan! Ketik <yellow>/mask list</yellow> untuk melihat daftar mob.</red>"));
            return true;
        }

        if (BOSS_MOBS.contains(targetType) && !player.hasPermission("javrockmask.boss")) {
            player.sendMessage(mm.deserialize("<red>✖ Kamu tidak memiliki izin untuk menyamar menjadi boss mob (<white>" + targetType.name().toLowerCase(Locale.ROOT) + "</white>).</red>"));
            return true;
        }

        if (!maskManager.applyMask(player, targetType)) {
            player.sendMessage(mm.deserialize("<red>✖ Entitas <white>" + input + "</white> bukan mob hidup yang bisa digunakan untuk menyamar.</red>"));
            return true;
        }

        String mobName = targetType.name().toLowerCase(Locale.ROOT).replace("_", " ");
        player.sendMessage(mm.deserialize("<gradient:#0a2472:#00d2ff><bold>ᴊᴀᴠʀᴏᴄᴋ ᴍᴀꜱᴋ</bold></gradient> <dark_gray>»</dark_gray> <green>Berhasil menyamar menjadi <white><bold>" + mobName + "</bold></white>! Ketik <yellow>/unmask</yellow> untuk kembali.</green>"));
        return true;
    }

    private void handleUnmask(Player player) {
        if (maskManager.removeMask(player, true)) {
            player.sendMessage(mm.deserialize("<gradient:#0a2472:#00d2ff><bold>ᴊᴀᴠʀᴏᴄᴋ ᴍᴀꜱᴋ</bold></gradient> <dark_gray>»</dark_gray> <yellow>Penyamaran dilepas. Kamu kembali ke wujud asli.</yellow>"));
        } else {
            player.sendMessage(mm.deserialize("<gray>Kamu sedang tidak menggunakan penyamaran mob.</gray>"));
        }
    }

    private List<EntityType> getAvailableMobs(Player player) {
        return Arrays.stream(EntityType.values())
                .filter(EntityType::isAlive)
                .filter(EntityType::isSpawnable)
                .filter(t -> t != EntityType.PLAYER && t != EntityType.ARMOR_STAND)
                .filter(t -> !BOSS_MOBS.contains(t) || player.hasPermission("javrockmask.boss"))
                .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                .toList();
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        if (!(sender instanceof Player player) || args.length != 1) {
            return List.of();
        }

        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> suggestions = new ArrayList<>();
        if ("off".startsWith(prefix)) suggestions.add("off");
        if ("list".startsWith(prefix)) suggestions.add("list");

        for (EntityType type : getAvailableMobs(player)) {
            String name = type.name().toLowerCase(Locale.ROOT);
            if (name.startsWith(prefix)) {
                suggestions.add(name);
            }
        }
        return suggestions;
    }
}
