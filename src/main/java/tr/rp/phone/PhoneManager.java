package tr.rp.phone;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.*;

public class PhoneManager {

    private final GalaxyS2Plugin plugin;
    private final Map<UUID, PhoneScreenSession> activeScreens = new HashMap<>();
    private final Map<UUID, String> chatInputMode = new HashMap<>();
    private final Map<UUID, BukkitTask> snakeTasks = new HashMap<>();

    public PhoneManager(GalaxyS2Plugin plugin) {
        this.plugin = plugin;
    }

    public boolean hasPhoneOpen(UUID uuid) {
        return activeScreens.containsKey(uuid);
    }

    public String getChatInputMode(UUID uuid) {
        return chatInputMode.get(uuid);
    }

    public void setChatInputMode(UUID uuid, String mode) {
        if (mode == null) chatInputMode.remove(uuid);
        else chatInputMode.put(uuid, mode);
    }

    public void playTouchSound(Player player) {
        if (!plugin.getDatabase().isSilent(player.getUniqueId())) {
            player.playSound(player.getLocation(), "phone.touch", 1.0f, 1.0f);
        }
    }

    public void stopSnake(UUID uuid) {
        BukkitTask t = snakeTasks.remove(uuid);
        if (t != null) t.cancel();
    }

    public void closePhone(Player player) {
        stopSnake(player.getUniqueId());
        PhoneScreenSession session = activeScreens.remove(player.getUniqueId());
        if (session != null) {
            session.destroy();
        }
    }

    public void togglePhone(Player player) {
        if (hasPhoneOpen(player.getUniqueId())) {
            closePhone(player);
            player.sendActionBar(Component.text("Telefon kilitlendi.", NamedTextColor.GRAY));
        } else {
            openHomeScreen(player);
        }
    }

    private PhoneScreenSession getOrCreateSession(Player player, boolean isHome) {
        stopSnake(player.getUniqueId());
        PhoneScreenSession session = activeScreens.get(player.getUniqueId());
        if (session == null) {
            session = new PhoneScreenSession(plugin, player);
            activeScreens.put(player.getUniqueId(), session);
        } else {
            session.clearWidgets();
        }
        // 1020 = home_screen.png (Mavi TouchWiz duvar kağıtlı Galaxy S2 kasası)
        // 1021 = app_generic.png (Gri uygulama içi Galaxy S2 kasası)
        session.setPhoneFrameModel(isHome ? 1020 : 1021);
        return session;
    }

    private Location getRelativeLoc(Player player, double forward, double right, double up) {
        Location eye = player.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        Vector worldUp = new Vector(0, 1, 0);
        Vector rightVec = dir.clone().crossProduct(worldUp);
        if (rightVec.lengthSquared() < 0.001) rightVec = new Vector(1, 0, 0);
        else rightVec.normalize();
        Vector upVec = rightVec.clone().crossProduct(dir).normalize();

        return eye.clone()
                .add(dir.multiply(forward))
                .add(rightVec.multiply(right))
                .add(upVec.multiply(up));
    }

    private ItemStack makeIconItem(Material mat, int cmd) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (cmd > 0) meta.setCustomModelData(cmd);
        item.setItemMeta(meta);
        return item;
    }

    // --- ANA EKRAN (Orijinal home_screen.png + Orijinal 64x64 İkonlar) ---
    public void openHomeScreen(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, true);
        s.currentApp = "HOME";
        String number = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
        double bal = plugin.getEconomy().getBalance(player);

        s.setHeader("§f" + number + "  §8|  §a$" + String.format("%.0f", bal));

        // 1. Satır
        s.addAppButton(-0.21, 0.25, Material.PAPER, 1002, "§fMesajlar", "APP_MESSAGES");
        s.addAppButton(0.00, 0.25, Material.PAPER, 1003, "§fİlanlar", "APP_ADS");
        s.addAppButton(0.21, 0.25, Material.PAPER, 1004, "§fSosyal", "APP_SOCIAL");

        // 2. Satır
        s.addAppButton(-0.21, 0.06, Material.PAPER, 1007, "§fHarita", "APP_MAPS");
        s.addAppButton(0.00, 0.06, Material.PAPER, 1008, "§fKBank", "APP_BANK");
        s.addAppButton(0.21, 0.06, Material.PAPER, 1010, "§fGaraj", "APP_GARAGE");

        // 3. Satır
        s.addAppButton(-0.21, -0.13, Material.PAPER, 1011, "§fDarkChat", "APP_DARKCHAT");
        s.addAppButton(0.00, -0.13, Material.PAPER, 1012, "§fRehber", "APP_CONTACTS");
        s.addAppButton(0.21, -0.13, Material.PAPER, 1005, "§fYılan", "APP_SNAKE");

        // 4. Satır (Alt Dock)
        s.addAppButton(-0.14, -0.31, Material.PAPER, 1006, "§fMüzik", "APP_MUSIC");
        s.addAppButton(0.14, -0.31, Material.PAPER, 1009, "§fAyarlar", "APP_SETTINGS");

        // Kasa altındaki kapasitif tuşlar (Menü / Orta Home Tuşu / Geri)
        s.addHardwareButtons();
    }

    public void openMapsApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "MAPS";
        Location loc = player.getLocation();
        s.setHeader("§3§lHARİTA & GPS\n§8X:" + loc.getBlockX() + " Y:" + loc.getBlockY() + " Z:" + loc.getBlockZ());

        s.addTextButton(-0.16, 0.23, "§a[Konum At]", "MAP_SHARE");
        s.addTextButton(0.16, 0.23, "§e[Aracımı Bul]", "MAP_CAR");

        s.addTextButton(-0.16, 0.06, "§bŞehir Merkezi", "NAV_SPAWN");
        s.addTextButton(0.16, 0.06, "§9Polis Merkezi", "NAV_PD");
        s.addTextButton(-0.16, -0.09, "§cHastane", "NAV_EMS");
        s.addTextButton(0.16, -0.09, "§6Galeri/Mekanik", "NAV_MECH");

        if (plugin.getDatabase().getSharedPin(player.getUniqueId()) != null) {
            s.addTextButton(0.0, -0.24, "§d★ Gelen Konuma Git", "NAV_PIN");
        }

        s.addHardwareButtons();
    }

    public void openGarageApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "GARAGE";
        Location car = plugin.getDatabase().getVehicleLocation(player.getUniqueId());
        String status = car != null ? "§2Kayıtlı: " + car.getBlockX() + ", " + car.getBlockZ() : "§4Araç Konumu Yok";
        s.setHeader("§b§lGARAJ & ARAÇ GPS\n" + status);

        s.addTextButton(0.0, 0.14, "§a[Mevcut Konumu Aracım Yap]", "GARAGE_SAVE");
        s.addTextButton(0.0, -0.06, "§e[Aracıma Navigasyon Başlat]", "MAP_CAR");

        s.addHardwareButtons();
    }

    public void openMessagesApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "MESSAGES";
        s.setHeader("§2§lMESAJLAR (SMS)");

        s.addTextButton(0.0, 0.24, "§a[+ Yeni SMS Gönder]", "MSG_NEW");

        String myNum = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
        List<String> msgs = plugin.getDatabase().getMessagesFor(myNum);
        double y = 0.07;
        for (int i = 0; i < Math.min(msgs.size(), 3); i++) {
            s.addLabel(0.0, y, "§f" + msgs.get(i));
            y -= 0.13;
        }

        s.addHardwareButtons();
    }

    public void openAdsApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "ADS";
        s.setHeader("§6§lSARI SAYFALAR");

        s.addTextButton(0.0, 0.24, "§e[+ İlan Ver ($250)]", "AD_NEW");

        List<String> ads = plugin.getDatabase().getAds();
        double y = 0.07;
        for (int i = 0; i < Math.min(ads.size(), 3); i++) {
            s.addLabel(0.0, y, "§e• §f" + ads.get(i));
            y -= 0.13;
        }

        s.addHardwareButtons();
    }

    public void openSocialApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "SOCIAL";
        s.setHeader("§d§lSOSYAL MEDYA");

        s.addTextButton(0.0, 0.24, "§d[+ Durum Paylaş]", "SOCIAL_NEW");

        List<String[]> posts = plugin.getDatabase().getPosts();
        double y = 0.07;
        for (int i = 0; i < Math.min(posts.size(), 3); i++) {
            String[] p = posts.get(i);
            s.addTextButton(0.0, y, "§d@" + p[1] + ": §f" + p[2] + " §c❤" + p[3], "LIKE_" + p[0]);
            y -= 0.13;
        }

        s.addHardwareButtons();
    }

    public void openDarkChatApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "DARKCHAT";
        s.setHeader("§5§lDARKCHAT (ANONİM)");

        s.addTextButton(0.0, 0.24, "§5[+ Anonim Mesaj Yaz]", "DARK_NEW");

        List<String> msgs = plugin.getDatabase().getDarkChatMessages();
        double y = 0.07;
        for (int i = 0; i < Math.min(msgs.size(), 3); i++) {
            s.addLabel(0.0, y, "§8[Anonim] §f" + msgs.get(i));
            y -= 0.13;
        }

        s.addHardwareButtons();
    }

    public void openContactsApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "CONTACTS";
        s.setHeader("§9§lREHBER & ARAMA");

        double y = 0.21;
        int count = 0;
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (count >= 4) break;
            String num = plugin.getDatabase().getOrCreatePhoneNumber(online.getUniqueId(), online.getName());
            s.addTextButton(0.0, y, "§a☎ §f" + online.getName() + " §7(" + num + ")", "CALL_" + online.getName());
            y -= 0.13;
            count++;
        }

        s.addHardwareButtons();
    }

    public void openBankApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "BANK";
        double bal = plugin.getEconomy().getBalance(player);
        s.setHeader("§6§lKBANK MOBİL\n§2Bakiye: $" + String.format("%.2f", bal));

        s.addTextButton(0.0, 0.06, "§e[Para Transferi Yap]", "BANK_SEND");

        s.addHardwareButtons();
    }

    public void openMusicApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "MUSIC";
        s.setHeader("§d§lMÜZİK ÇALAR");

        s.addTextButton(0.0, 0.12, "§a▶ Parça 1 Başlat", "MUSIC_PLAY");
        s.addTextButton(0.0, -0.08, "§c■ Müziği Durdur", "MUSIC_STOP");

        s.addHardwareButtons();
    }

    public void openSettingsApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "SETTINGS";
        String num = plugin.getDatabase().getOrCreatePhoneNumber(player.getUniqueId(), player.getName());
        boolean silent = plugin.getDatabase().isSilent(player.getUniqueId());
        s.setHeader("§8§lAYARLAR\n§8Numara: §0" + num);

        s.addTextButton(0.0, 0.06, "§eSes Modu: " + (silent ? "§cSessiz" : "§aAçık"), "SET_SILENT");

        s.addHardwareButtons();
    }

    // --- YILAN OYUNU (Display Entity Üzerinde Canlı) ---
    public void openSnakeApp(Player player) {
        PhoneScreenSession s = getOrCreateSession(player, false);
        s.currentApp = "SNAKE";

        final int[] snakeX = {2};
        final int[] snakeY = {2};
        final int[] dirX = {1};
        final int[] dirY = {0};
        final int[] appleX = {4};
        final int[] appleY = {2};
        final int[] score = {0};

        s.setHeader("§2§lYILAN OYUNU | Skor: 0");
        s.addLabel(0.0, 0.08, "§fBaşlıyor...");

        s.addTextButton(-0.18, -0.14, "§e◀ SOL", "SNAKE_LEFT");
        s.addTextButton(0.18, -0.14, "§eSAĞ ▶", "SNAKE_RIGHT");
        s.addTextButton(0.0, -0.03, "§e▲ YUKARI", "SNAKE_UP");
        s.addTextButton(0.0, -0.25, "§e▼ AŞAĞI", "SNAKE_DOWN");
        s.addHardwareButtons();

        s.snakeDirHandler = (d) -> {
            if ("LEFT".equals(d)) { dirX[0] = -1; dirY[0] = 0; }
            else if ("RIGHT".equals(d)) { dirX[0] = 1; dirY[0] = 0; }
            else if ("UP".equals(d)) { dirX[0] = 0; dirY[0] = -1; }
            else if ("DOWN".equals(d)) { dirX[0] = 0; dirY[0] = 1; }
        };

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || !hasPhoneOpen(player.getUniqueId()) || !"SNAKE".equals(s.currentApp)) {
                stopSnake(player.getUniqueId());
                return;
            }
            snakeX[0] += dirX[0];
            snakeY[0] += dirY[0];
            if (snakeX[0] < 0 || snakeX[0] > 6 || snakeY[0] < 0 || snakeY[0] > 4) {
                plugin.getDatabase().updateSnakeScore(player.getUniqueId(), score[0]);
                player.sendMessage(Component.text("[Yılan Oyunu] Oyun Bitti! Skorun: " + score[0], NamedTextColor.RED));
                stopSnake(player.getUniqueId());
                openHomeScreen(player);
                return;
            }
            if (snakeX[0] == appleX[0] && snakeY[0] == appleY[0]) {
                score[0] += 10;
                Random r = new Random();
                appleX[0] = r.nextInt(7);
                appleY[0] = r.nextInt(5);
            }
            StringBuilder grid = new StringBuilder();
            for (int y = 0; y < 5; y++) {
                for (int x = 0; x < 7; x++) {
                    if (x == snakeX[0] && y == snakeY[0]) grid.append("§a■ ");
                    else if (x == appleX[0] && y == appleY[0]) grid.append("§c● ");
                    else grid.append("§7· ");
                }
                if (y < 4) grid.append("\n");
                
            }
            s.setHeader("§2§lYILAN | Skor: " + score[0] + " (Rekor: " + plugin.getDatabase().getSnakeHighScore(player.getUniqueId()) + ")");
            s.updateFirstLabel(grid.toString());
        }, 5L, 10L);

        snakeTasks.put(player.getUniqueId(), task);
    }

    public class PhoneScreenSession {
        private final GalaxyS2Plugin plugin;
        private final Player player;
        private final ItemDisplay phoneFrameDisplay;
        private final TextDisplay headerDisplay;
        private final List<Widget> widgets = new ArrayList<>();
        private final Map<UUID, String> interactionActions = new HashMap<>();
        private final BukkitTask followTask;
        public String currentApp = "HOME";
        public java.util.function.Consumer<String> snakeDirHandler;

        public PhoneScreenSession(GalaxyS2Plugin plugin, Player player) {
            this.plugin = plugin;
            this.player = player;

            Location baseLoc = getRelativeLoc(player, 1.48, 0.0, -0.02);

            // Kullanıcının orijinal 1024x1024 telefon kasası (home_screen.png / app_generic.png)
            this.phoneFrameDisplay = player.getWorld().spawn(baseLoc, ItemDisplay.class, d -> {
                d.setItemStack(makeIconItem(Material.PAPER, 1020));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(1.08f, 1.08f, 0.02f),
                        new AxisAngle4f()
                ));
            });

            // Üst durum çubuğu metni
            this.headerDisplay = player.getWorld().spawn(getRelativeLoc(player, 1.45, 0.0, 0.36), TextDisplay.class, d -> {
                d.setBackgroundColor(Color.fromARGB(140, 15, 25, 45));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(0.36f, 0.36f, 0.36f),
                        new AxisAngle4f()
                ));
            });

            this.followTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                if (!player.isOnline() || player.isDead()) {
                    closePhone(player);
                    return;
                }
                updatePositions();
            }, 1L, 1L);
        }

        public void setPhoneFrameModel(int cmd) {
            if (phoneFrameDisplay.isValid()) {
                phoneFrameDisplay.setItemStack(makeIconItem(Material.PAPER, cmd));
            }
        }

        private void facePlayer(Entity entity, Location loc) {
            float yaw = player.getEyeLocation().getYaw() + 180f;
            float pitch = -player.getEyeLocation().getPitch();
            loc.setYaw(yaw);
            loc.setPitch(pitch);
            entity.teleport(loc);
        }

        public void updatePositions() {
            facePlayer(phoneFrameDisplay, getRelativeLoc(player, 1.48, 0.0, -0.02));
            facePlayer(headerDisplay, getRelativeLoc(player, 1.45, 0.0, 0.35));
            for (Widget w : widgets) {
                w.updatePosition();
            }
        }

        public void setHeader(String text) {
            headerDisplay.text(Component.text(text));
        }

        public void updateFirstLabel(String text) {
            for (Widget w : widgets) {
                if (w.icon == null && w.hitbox == null && w.text != null && w.text.isValid()) {
                    w.text.text(Component.text(text));
                    break;
                }
            }
        }

        public void addAppButton(double right, double up, Material mat, int cmd, String label, String action) {
            Location iconLoc = getRelativeLoc(player, 1.44, right, up + 0.02);
            ItemDisplay icon = player.getWorld().spawn(iconLoc, ItemDisplay.class, d -> {
                d.setItemStack(makeIconItem(mat, cmd));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(0.12f, 0.12f, 0.02f),
                        new AxisAngle4f()
                ));
            });

            Location lblLoc = getRelativeLoc(player, 1.44, right, up - 0.055);
            TextDisplay text = player.getWorld().spawn(lblLoc, TextDisplay.class, d -> {
                d.text(Component.text(label));
                d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(0.28f, 0.28f, 0.28f),
                        new AxisAngle4f()
                ));
            });

            Location hitLoc = getRelativeLoc(player, 1.41, right, up - 0.07);
            Interaction hitbox = player.getWorld().spawn(hitLoc, Interaction.class, i -> {
                i.setInteractionWidth(0.17f);
                i.setInteractionHeight(0.17f);
            });

            interactionActions.put(hitbox.getUniqueId(), action);
            widgets.add(new Widget(icon, text, hitbox, right, up));
        }

        public void addTextButton(double right, double up, String label, String action) {
            Location lblLoc = getRelativeLoc(player, 1.44, right, up);
            TextDisplay text = player.getWorld().spawn(lblLoc, TextDisplay.class, d -> {
                d.text(Component.text(label));
                d.setBackgroundColor(Color.fromARGB(210, 25, 35, 55));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(0.35f, 0.35f, 0.35f),
                        new AxisAngle4f()
                ));
            });

            Location hitLoc = getRelativeLoc(player, 1.41, right, up - 0.045);
            Interaction hitbox = player.getWorld().spawn(hitLoc, Interaction.class, i -> {
                i.setInteractionWidth(0.28f);
                i.setInteractionHeight(0.095f);
            });

            interactionActions.put(hitbox.getUniqueId(), action);
            widgets.add(new Widget(null, text, hitbox, right, up));
        }

        public void addLabel(double right, double up, String label) {
            Location lblLoc = getRelativeLoc(player, 1.44, right, up);
            TextDisplay text = player.getWorld().spawn(lblLoc, TextDisplay.class, d -> {
                d.text(Component.text(label));
                d.setBackgroundColor(Color.fromARGB(160, 20, 25, 35));
                d.setBillboard(Display.Billboard.FIXED);
                d.setTeleportDuration(2);
                d.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f(),
                        new Vector3f(0.32f, 0.32f, 0.32f),
                        new AxisAngle4f()
                ));
            });
            widgets.add(new Widget(null, text, null, right, up));
        }

        // Kasanın altındaki fiziksel Galaxy S2 tuşları (Menü / Orta Home / Geri)
        public void addHardwareButtons() {
            addInvisibleButton(-0.18, -0.45, 0.14f, 0.09f, "APP_SETTINGS");
            addInvisibleButton(0.00, -0.45, 0.16f, 0.09f, "NAV_HOME");
            addInvisibleButton(0.18, -0.45, 0.14f, 0.09f, "NAV_CLOSE");
        }

        private void addInvisibleButton(double right, double up, float w, float h, String action) {
            Location hitLoc = getRelativeLoc(player, 1.41, right, up - 0.04);
            Interaction hitbox = player.getWorld().spawn(hitLoc, Interaction.class, i -> {
                i.setInteractionWidth(w);
                i.setInteractionHeight(h);
            });
            interactionActions.put(hitbox.getUniqueId(), action);
            widgets.add(new Widget(null, null, hitbox, right, up));
        }

        public String getActionForInteraction(UUID entityId) {
            return interactionActions.get(entityId);
        }

        public void clearWidgets() {
            for (Widget w : widgets) w.remove();
            widgets.clear();
            interactionActions.clear();
            snakeDirHandler = null;
        }

        public void destroy() {
            followTask.cancel();
            clearWidgets();
            if (phoneFrameDisplay.isValid()) phoneFrameDisplay.remove();
            if (headerDisplay.isValid()) headerDisplay.remove();
        }

        private class Widget {
            final ItemDisplay icon;
            final TextDisplay text;
            final Interaction hitbox;
            final double right;
            final double up;

            Widget(ItemDisplay icon, TextDisplay text, Interaction hitbox, double right, double up) {
                this.icon = icon;
                this.text = text;
                this.hitbox = hitbox;
                this.right = right;
                this.up = up;
            }

            void updatePosition() {
                if (icon != null && icon.isValid()) {
                    facePlayer(icon, getRelativeLoc(player, 1.44, right, up + 0.02));
                }
                if (text != null && text.isValid()) {
                    double yOffset = (icon != null) ? (up - 0.055) : up;
                    facePlayer(text, getRelativeLoc(player, 1.44, right, yOffset));
                }
                if (hitbox != null && hitbox.isValid()) {
                    double yOffset = (icon != null) ? (up - 0.07) : (up - 0.045);
                    hitbox.teleport(getRelativeLoc(player, 1.41, right, yOffset));
                }
            }

            void remove() {
                if (icon != null && icon.isValid()) icon.remove();
                if (text != null && text.isValid()) text.remove();
                if (hitbox != null && hitbox.isValid()) hitbox.remove();
            }
        }
    }

    public PhoneScreenSession getSession(UUID uuid) {
        return activeScreens.get(uuid);
    }
}
