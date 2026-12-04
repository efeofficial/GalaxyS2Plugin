package tr.rp.phone;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class PhoneListener implements Listener {

    private final GalaxyS2Plugin plugin;

    public PhoneListener(GalaxyS2Plugin plugin) {
        this.plugin = plugin;
    }

    private void startNavigation(Player player, String label, Location target) {
        player.setCompassTarget(target);
        plugin.getPhoneManager().closePhone(player);
        int dist = (int) player.getLocation().distance(target);
        player.sendMessage(Component.text("[GPS Navigasyon] Hedef: " + label + " (" + target.getBlockX() + ", " + target.getBlockZ() + ") - Mesafe: ~" + dist + "m", NamedTextColor.AQUA));
        player.sendActionBar(Component.text("➤ Hedef: " + label + " | X:" + target.getBlockX() + " Z:" + target.getBlockZ(), NamedTextColor.YELLOW));
    }

    @EventHandler
    public void onPhoneUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) return;
        if (!item.getItemMeta().hasCustomModelData() || item.getItemMeta().getCustomModelData() != 1001) return;

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!plugin.getDatabase().isSilent(player.getUniqueId())) {
            player.playSound(player.getLocation(), "phone.lock", 1.0f, 1.0f);
        }
        plugin.getPhoneManager().togglePhone(player);
    }

    @EventHandler
    public void onScreenRightClick(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (!(event.getRightClicked() instanceof Interaction interaction)) return;

        handleScreenAction(event.getPlayer(), interaction);
    }

    @EventHandler
    public void onScreenLeftClick(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;
        Entity target = event.getEntity();
        if (!(target instanceof Interaction interaction)) return;

        event.setCancelled(true);
        handleScreenAction(player, interaction);
    }

    private void handleScreenAction(Player player, Interaction interaction) {
        PhoneManager pm = plugin.getPhoneManager();
        PhoneManager.PhoneScreenSession session = pm.getSession(player.getUniqueId());
        if (session == null) return;

        String action = session.getActionForInteraction(interaction.getUniqueId());
        if (action == null) return;

        pm.playTouchSound(player);

        if (action.equals("NAV_CLOSE")) {
            pm.closePhone(player);
        } else if (action.equals("NAV_HOME")) {
            pm.openHomeScreen(player);
        } else if (action.equals("APP_MESSAGES")) {
            pm.openMessagesApp(player);
        } else if (action.equals("APP_ADS")) {
            pm.openAdsApp(player);
        } else if (action.equals("APP_SOCIAL")) {
            pm.openSocialApp(player);
        } else if (action.equals("APP_MAPS")) {
            pm.openMapsApp(player);
        } else if (action.equals("APP_BANK")) {
            pm.openBankApp(player);
        } else if (action.equals("APP_GARAGE")) {
            pm.openGarageApp(player);
        } else if (action.equals("APP_DARKCHAT")) {
            pm.openDarkChatApp(player);
        } else if (action.equals("APP_CONTACTS")) {
            pm.openContactsApp(player);
        } else if (action.equals("APP_SNAKE")) {
            pm.openSnakeApp(player);
        } else if (action.equals("APP_MUSIC")) {
            pm.openMusicApp(player);
        } else if (action.equals("APP_SETTINGS")) {
            pm.openSettingsApp(player);
        } else if (action.startsWith("SNAKE_") && session.snakeDirHandler != null) {
            session.snakeDirHandler.accept(action.substring(6));
        } else if (action.equals("MUSIC_PLAY")) {
            player.playSound(player.getLocation(), "phone.music_1", 1.0f, 1.0f);
            player.sendMessage(Component.text("[Müzik] Parça 1 çalınıyor...", NamedTextColor.AQUA));
        } else if (action.equals("MUSIC_STOP")) {
            player.stopSound("phone.music_1");
            player.sendMessage(Component.text("[Müzik] Durduruldu.", NamedTextColor.RED));
        } else if (action.equals("MAP_SHARE")) {
            pm.setChatInputMode(player.getUniqueId(), "SHARE_LOC");
            pm.closePhone(player);
            player.sendMessage(Component.text("[GPS] Konumunu göndermek istediğin oyuncunun adını yaz:", NamedTextColor.AQUA));
        } else if (action.equals("MAP_CAR")) {
            Location carLoc = plugin.getDatabase().getVehicleLocation(player.getUniqueId());
            if (carLoc == null) {
                player.sendMessage(Component.text("[GPS] Kayıtlı araç konumun yok!", NamedTextColor.RED));
            } else {
                startNavigation(player, "Kayıtlı Aracın", carLoc);
            }
        } else if (action.equals("NAV_SPAWN")) {
            startNavigation(player, "Şehir Merkezi", new Location(player.getWorld(), 0, 64, 0));
        } else if (action.equals("NAV_PD")) {
            startNavigation(player, "Polis Departmanı", new Location(player.getWorld(), 120, 64, -85));
        } else if (action.equals("NAV_EMS")) {
            startNavigation(player, "Hastane", new Location(player.getWorld(), -95, 64, 140));
        } else if (action.equals("NAV_MECH")) {
            startNavigation(player, "Galeri & Mekanik", new Location(player.getWorld(), 210, 64, 45));
        } else if (action.equals("NAV_PIN")) {
            Location pin = plugin.getDatabase().getSharedPin(player.getUniqueId());
            if (pin != null) startNavigation(player, "Arkadaş Konumu", pin);
        } else if (action.equals("GARAGE_SAVE")) {
            plugin.getDatabase().setVehicleLocation(player.getUniqueId(), player.getLocation());
            player.sendMessage(Component.text("[Garaj] Mevcut konumun aracının GPS noktası olarak kaydedildi!", NamedTextColor.GREEN));
            pm.openGarageApp(player);
        } else if (action.equals("MSG_NEW")) {
            pm.setChatInputMode(player.getUniqueId(), "MSG");
            pm.closePhone(player);
            player.sendMessage(Component.text("[SMS] Alıcı numarasını ve mesajını yaz (Örn: 555-1234 Merhaba):", NamedTextColor.GREEN));
        } else if (action.equals("AD_NEW")) {
            pm.setChatInputMode(player.getUniqueId(), "AD");
            pm.closePhone(player);
            player.sendMessage(Component.text("[Sarı Sayfalar] İlan metnini yaz (Ücret: $250):", NamedTextColor.YELLOW));
        } else if (action.equals("SOCIAL_NEW")) {
            pm.setChatInputMode(player.getUniqueId(), "SOCIAL");
            pm.closePhone(player);
            player.sendMessage(Component.text("[Sosyal] Paylaşmak istediğin durumu yaz:", NamedTextColor.LIGHT_PURPLE));
        } else if (action.startsWith("LIKE_")) {
            int id = Integer.parseInt(action.substring(5));
            plugin.getDatabase().likePost(id);
            pm.openSocialApp(player);
        } else if (action.equals("DARK_NEW")) {
            pm.setChatInputMode(player.getUniqueId(), "DARKCHAT");
            pm.closePhone(player);
            player.sendMessage(Component.text("[DarkChat] Anonim mesajını yaz:", NamedTextColor.DARK_PURPLE));
        } else if (action.startsWith("CALL_")) {
            String targetName = action.substring(5);
            Player target = Bukkit.getPlayerExact(targetName);
            pm.closePhone(player);
            if (target != null) {
                String myNum = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
                player.sendMessage(Component.text("[Arama] " + target.getName() + " aranıyor...", NamedTextColor.GREEN));
                target.sendMessage(Component.text("[Gelen Arama] " + player.getName() + " (" + myNum + ") seni arıyor!", NamedTextColor.AQUA));
                if (!plugin.getDatabase().isSilent(target.getUniqueId())) {
                    target.playSound(target.getLocation(), "phone.whistle", 1.0f, 1.0f);
                }
            }
        } else if (action.equals("BANK_SEND")) {
            pm.setChatInputMode(player.getUniqueId(), "BANK");
            pm.closePhone(player);
            player.sendMessage(Component.text("[Banka] Oyuncu adını ve tutarı yaz (Örn: Ahmet 500):", NamedTextColor.GOLD));
        } else if (action.equals("SET_SILENT")) {
            plugin.getDatabase().toggleSilent(player.getUniqueId());
            pm.openSettingsApp(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getPhoneManager().closePhone(event.getPlayer());
    }

    @EventHandler
    public void onChatInput(AsyncChatEvent event) {
        Player player = event.getPlayer();
        String mode = plugin.getPhoneManager().getChatInputMode(player.getUniqueId());
        if (mode == null) return;

        event.setCancelled(true);
        plugin.getPhoneManager().setChatInputMode(player.getUniqueId(), null);
        String msg = PlainTextComponentSerializer.plainText().serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            if ("SHARE_LOC".equals(mode)) {
                Player target = Bukkit.getPlayerExact(msg.trim());
                if (target == null) {
                    player.sendMessage(Component.text("[GPS] Oyuncu çevrimiçi değil!", NamedTextColor.RED));
                    return;
                }
                plugin.getDatabase().setSharedPin(target.getUniqueId(), player.getLocation());
                player.sendMessage(Component.text("[GPS] Konumun " + target.getName() + " adlı kişiye gönderildi!", NamedTextColor.GREEN));
                target.sendMessage(Component.text("[GPS] " + player.getName() + " sana konum attı! Harita uygulamasından bakabilirsin.", NamedTextColor.AQUA));
            } else if ("DARKCHAT".equals(mode)) {
                plugin.getDatabase().addDarkChatMessage(msg);
                Bukkit.broadcast(Component.text("[DarkChat] Anonim: " + msg, NamedTextColor.DARK_PURPLE));
                plugin.getPhoneManager().openDarkChatApp(player);
            } else if ("MSG".equals(mode)) {
                String[] parts = msg.split(" ", 2);
                if (parts.length < 2) {
                    player.sendMessage(Component.text("Hatalı format! Örnek: 555-1234 Selam", NamedTextColor.RED));
                    return;
                }
                String myNum = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
                plugin.getDatabase().saveMessage(myNum, parts[0], parts[1]);
                player.sendMessage(Component.text("SMS gönderildi -> " + parts[0], NamedTextColor.GREEN));
                for (Player target : Bukkit.getOnlinePlayers()) {
                    String tNum = plugin.getDatabase().getOrCreatePhoneNumber(target.getUniqueId(), target.getName());
                    if (tNum.equals(parts[0])) {
                        target.sendMessage(Component.text("[SMS] " + myNum + ": " + parts[1], NamedTextColor.AQUA));
                        if (!plugin.getDatabase().isSilent(target.getUniqueId())) {
                            target.playSound(target.getLocation(), "phone.whistle", 1.0f, 1.0f);
                        }
                    }
                }
                plugin.getPhoneManager().openMessagesApp(player);
            } else if ("AD".equals(mode)) {
                if (plugin.getEconomy().getBalance(player) < 250) {
                    player.sendMessage(Component.text("Yetersiz bakiye! İlan ücreti $250.", NamedTextColor.RED));
                    return;
                }
                plugin.getEconomy().withdrawPlayer(player, 250);
                plugin.getDatabase().saveAd(player.getName(), msg, 250.0);
                Bukkit.broadcast(Component.text("[Sarı Sayfalar] " + player.getName() + ": " + msg, NamedTextColor.YELLOW));
                plugin.getPhoneManager().openAdsApp(player);
            } else if ("SOCIAL".equals(mode)) {
                plugin.getDatabase().savePost(player.getName(), msg);
                player.sendMessage(Component.text("[Sosyal] Gönderin paylaşıldı!", NamedTextColor.LIGHT_PURPLE));
                plugin.getPhoneManager().openSocialApp(player);
            } else if ("BANK".equals(mode)) {
                String[] parts = msg.split(" ");
                if (parts.length < 2) {
                    player.sendMessage(Component.text("Hatalı format! Örnek: Ahmet 500", NamedTextColor.RED));
                    return;
                }
                Player target = Bukkit.getPlayerExact(parts[0]);
                if (target == null) {
                    player.sendMessage(Component.text("Oyuncu çevrimiçi değil!", NamedTextColor.RED));
                    return;
                }
                try {
                    double amount = Double.parseDouble(parts[1]);
                    if (amount <= 0 || plugin.getEconomy().getBalance(player) < amount) {
                        player.sendMessage(Component.text("Geçersiz tutar veya yetersiz bakiye!", NamedTextColor.RED));
                        return;
                    }
                    plugin.getEconomy().withdrawPlayer(player, amount);
                    plugin.getEconomy().depositPlayer(target, amount);
                    player.sendMessage(Component.text("[Banka] " + target.getName() + " hesabına $" + amount + " gönderildi.", NamedTextColor.GREEN));
                    target.sendMessage(Component.text("[Banka] " + player.getName() + " hesabınıza $" + amount + " gönderdi.", NamedTextColor.GREEN));
                    plugin.getPhoneManager().openBankApp(player);
                } catch (NumberFormatException e) {
                    player.sendMessage(Component.text("Lütfen geçerli bir sayı girin!", NamedTextColor.RED));
                }
            }
        });
    }
}
