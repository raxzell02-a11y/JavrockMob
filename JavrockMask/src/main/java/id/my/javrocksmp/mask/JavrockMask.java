package id.my.javrocksmp.mask;

import org.bukkit.plugin.java.JavaPlugin;

public class JavrockMask extends JavaPlugin {

    private MaskManager maskManager;

    @Override
    public void onEnable() {
        this.maskManager = new MaskManager(this);
        getServer().getPluginManager().registerEvents(maskManager, this);

        MaskCommand maskCommand = new MaskCommand(this, maskManager);
        if (getCommand("mask") != null) {
            getCommand("mask").setExecutor(maskCommand);
            getCommand("mask").setTabCompleter(maskCommand);
        }
        if (getCommand("unmask") != null) {
            getCommand("unmask").setExecutor(maskCommand);
        }

        getLogger().info("JavrockMask aktif! Gunakan /mask <mob> untuk menyamar.");
    }

    @Override
    public void onDisable() {
        if (maskManager != null) {
            maskManager.removeAllMasks();
        }
    }
}
