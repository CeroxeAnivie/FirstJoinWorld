package fun.ceroxe.firstJoinWorld;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Level;

public class FirstJoinWorld extends JavaPlugin implements Listener {
    private File recordsFile;
    private Set<String> recordedPlayers;
    private Map<String, List<CommandConfig>> worldCommands;

    @Override
    public void onEnable() {
        // 创建配置文件
        saveDefaultConfig();

        // 初始化记录文件
        setupRecordsFile();

        // 加载已记录的玩家
        loadRecordedPlayers();

        // 加载世界命令配置
        loadWorldCommands();

        // 注册事件监听器
        getServer().getPluginManager().registerEvents(this, this);

        getLogger().info("FirstJoinWorld 插件已启用!");
        getLogger().info("已配置 " + worldCommands.size() + " 个世界进行检测");
    }

    @Override
    public void onDisable() {
        getLogger().info("FirstJoinWorld 插件已禁用!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("fjw")) {
            if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("firstjoinworld.reload")) {
                    sender.sendMessage("§c你没有权限执行此命令!");
                    return true;
                }

                // 重载配置
                reloadConfig();
                loadWorldCommands();
                loadRecordedPlayers();

                sender.sendMessage("§aFirstJoinWorld 配置已重载!");
                getLogger().info("配置已重载，已配置 " + worldCommands.size() + " 个世界进行检测");
                return true;
            }
        }
        return false;
    }

    private void setupRecordsFile() {
        File dataFolder = getDataFolder();
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }

        recordsFile = new File(dataFolder, "records.txt");
        if (!recordsFile.exists()) {
            try {
                recordsFile.createNewFile();
            } catch (IOException e) {
                getLogger().log(Level.SEVERE, "无法创建记录文件: " + e.getMessage());
            }
        }
    }

    private void loadRecordedPlayers() {
        recordedPlayers = new HashSet<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(recordsFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // 提取玩家名（记录格式: 玩家名,时间,世界）
                String[] parts = line.split(",");
                if (parts.length > 0) {
                    recordedPlayers.add(parts[0].toLowerCase());
                }
            }
            getLogger().info("已加载 " + recordedPlayers.size() + " 个已记录玩家");
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "无法读取记录文件: " + e.getMessage());
        }
    }

    private void loadWorldCommands() {
        worldCommands = new HashMap<>();

        // 检查配置是否存在
        if (getConfig().getConfigurationSection("worlds") == null) {
            getLogger().warning("配置文件中未找到 'worlds' 部分!");
            return;
        }

        // 获取配置中的所有世界
        Set<String> worlds = getConfig().getConfigurationSection("worlds").getKeys(false);

        for (String world : worlds) {
            List<CommandConfig> commands = new ArrayList<>();
            List<Map<?, ?>> commandMaps = getConfig().getMapList("worlds." + world + ".commands");

            for (Map<?, ?> cmdMap : commandMaps) {
                String command = (String) cmdMap.get("command");
                boolean asConsole = cmdMap.containsKey("as-console") ?
                        (Boolean) cmdMap.get("as-console") : true;
                commands.add(new CommandConfig(command, asConsole));
            }

            worldCommands.put(world, commands);
            getLogger().info("已为世界 " + world + " 加载 " + commands.size() + " 个命令");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        // 延迟检查以确保玩家完全进入世界
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (event.getPlayer().isOnline()) {
                checkWorld(event.getPlayer(), event.getPlayer().getWorld(), "PlayerJoinEvent");
            }
        }, 5L); // 延迟5 ticks（0.25秒）
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        // 玩家切换世界时检查新世界
        checkWorld(event.getPlayer(), event.getPlayer().getWorld(), "PlayerChangedWorldEvent");
    }

    private void checkWorld(Player player, World world, String eventType) {
        String worldName = world.getName();
        String playerName = player.getName().toLowerCase();

        // 调试信息
        getLogger().info("玩家 " + player.getName() + " 触发了 " + eventType + " 事件，当前世界: " + worldName);

        // 检查是否配置了这个世界
        if (!worldCommands.containsKey(worldName)) {
            getLogger().info("世界 " + worldName + " 未在配置中，跳过检查");
            return;
        }

        // 检查是否已经记录过
        if (recordedPlayers.contains(playerName)) {
            getLogger().info("玩家 " + player.getName() + " 已记录过，跳过执行命令");
            return;
        }

        getLogger().info("玩家 " + player.getName() + " 首次进入世界 " + worldName + "，执行命令");
        // 执行命令并记录
        executeCommands(player, worldName);
        recordPlayer(player, worldName);
    }

    private void executeCommands(Player player, String worldName) {
        List<CommandConfig> commands = worldCommands.get(worldName);

        for (CommandConfig cmdConfig : commands) {
            String command = cmdConfig.getCommand().replace("{player}", player.getName());

            if (cmdConfig.isAsConsole()) {
                // 以控制台权限执行
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                getLogger().info("以控制台执行命令: " + command);
            } else {
                // 以玩家权限执行
                player.performCommand(command);
                getLogger().info("以玩家权限执行命令: " + command);
            }
        }
    }

    private void recordPlayer(Player player, String worldName) {
        String playerName = player.getName().toLowerCase();
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String record = playerName + "," + timestamp + "," + worldName;

        // 添加到内存集合
        recordedPlayers.add(playerName);

        // 写入文件
        try (FileWriter writer = new FileWriter(recordsFile, true);
             BufferedWriter bw = new BufferedWriter(writer);
             PrintWriter out = new PrintWriter(bw)) {
            out.println(record);
            getLogger().info("已记录玩家 " + player.getName() + " 首次进入世界 " + worldName);
        } catch (IOException e) {
            getLogger().log(Level.SEVERE, "无法写入记录文件: " + e.getMessage());
        }
    }

    // 内部类用于存储命令配置
    private static class CommandConfig {
        private final String command;
        private final boolean asConsole;

        public CommandConfig(String command, boolean asConsole) {
            this.command = command;
            this.asConsole = asConsole;
        }

        public String getCommand() {
            return command;
        }

        public boolean isAsConsole() {
            return asConsole;
        }
    }
}