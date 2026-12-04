package tr.rp.phone;

import org.bukkit.Location;
import java.util.*;

public class DatabaseManager {

    private final GalaxyS2Plugin plugin;
    private final Map<UUID, String> phoneNumbers = new HashMap<>();
    private final Map<String, List<String>> inbox = new HashMap<>();
    private final List<String> ads = new ArrayList<>();
    private final List<String[]> posts = new ArrayList<>();
    private final List<String> darkChatMessages = new ArrayList<>();
    private final Map<UUID, Location> savedVehicles = new HashMap<>();
    private final Map<UUID, Location> sharedPins = new HashMap<>();
    private final Map<UUID, Integer> snakeHighScores = new HashMap<>();
    private final Set<UUID> silentUsers = new HashSet<>();
    private int postIdCounter = 1;

    public DatabaseManager(GalaxyS2Plugin plugin) {
        this.plugin = plugin;
    }

    public String getOrCreatePhoneNumber(UUID uuid, String name) {
        return phoneNumbers.computeIfAbsent(uuid, k -> "555-" + (1000 + new Random().nextInt(9000)));
    }

    public void saveMessage(String fromNum, String toNum, String text) {
        inbox.computeIfAbsent(toNum, k -> new ArrayList<>()).add(0, "§e" + fromNum + ": §f" + text);
    }

    public List<String> getMessagesFor(String num) {
        return inbox.getOrDefault(num, Collections.emptyList());
    }

    public void saveAd(String author, String text, double fee) {
        ads.add(0, author + ": " + text);
    }

    public List<String> getAds() { return ads; }

    public void savePost(String author, String text) {
        posts.add(0, new String[]{String.valueOf(postIdCounter++), author, text, "0"});
    }

    public List<String[]> getPosts() { return posts; }

    public void likePost(int id) {
        for (String[] p : posts) {
            if (Integer.parseInt(p[0]) == id) {
                p[3] = String.valueOf(Integer.parseInt(p[3]) + 1);
                break;
            }
        }
    }

    public void addDarkChatMessage(String msg) {
        darkChatMessages.add(0, msg);
        if (darkChatMessages.size() > 15) darkChatMessages.remove(darkChatMessages.size() - 1);
    }

    public List<String> getDarkChatMessages() { return darkChatMessages; }

    public void setVehicleLocation(UUID uuid, Location loc) { savedVehicles.put(uuid, loc); }
    public Location getVehicleLocation(UUID uuid) { return savedVehicles.get(uuid); }

    public void setSharedPin(UUID uuid, Location loc) { sharedPins.put(uuid, loc); }
    public Location getSharedPin(UUID uuid) { return sharedPins.get(uuid); }

    public int getSnakeHighScore(UUID uuid) { return snakeHighScores.getOrDefault(uuid, 0); }
    public void updateSnakeScore(UUID uuid, int score) {
        if (score > getSnakeHighScore(uuid)) snakeHighScores.put(uuid, score);
    }

    public boolean isSilent(UUID uuid) { return silentUsers.contains(uuid); }
    public void toggleSilent(UUID uuid) {
        if (!silentUsers.remove(uuid)) silentUsers.add(uuid);
    }
}
