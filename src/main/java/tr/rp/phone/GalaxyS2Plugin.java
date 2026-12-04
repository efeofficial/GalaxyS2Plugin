package tr.rp.phone;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class GalaxyS2Plugin extends JavaPlugin {

    private Economy economy;
    private DatabaseManager database;
    private PhoneManager phoneManager;

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("Vault bulunamadi! Eklenti devre disi birakiliyor.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        this.database = new DatabaseManager(this);
        this.phoneManager = new PhoneManager(this);
        getServer().getPluginManager().registerEvents(new PhoneListener(this), this);
        getLogger().info("Samsung Galaxy S II (1.21 Display Engine + Orijinal Doku Paketi) aktif!");
    }

    @Override
    public void onDisable() {
        for (Player p : getServer().getOnlinePlayers()) {
            if (phoneManager != null) phoneManager.closePhone(p);
        }
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    public Economy getEconomy() { return economy; }
    public DatabaseManager getDatabase() { return database; }
    public PhoneManager getPhoneManager() { return phoneManager; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("telefon") && sender instanceof Player player) {
            ItemStack phone = new ItemStack(Material.PAPER);
            ItemMeta meta = phone.getItemMeta();
            meta.displayName(Component.text("Samsung Galaxy S II", NamedTextColor.AQUA));
            meta.setCustomModelData(1001);
            phone.setItemMeta(meta);
            player.getInventory().addItem(phone);
            player.sendMessage(Component.text("Samsung Galaxy S II telefonun verildi! Sağ tıklayarak açabilirsin.", NamedTextColor.GREEN));
            return true;
        }
        return false;
    }
}
