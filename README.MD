# FirstJoinWorld - Minecraft Paper 插件

一个用于检测玩家首次进入特定世界并执行自定义命令的 Paper 插件。

## 功能特性

- ✅ 检测玩家首次进入配置文件中指定的世界
- ✅ 支持为不同世界配置不同的执行命令
- ✅ 支持多个命令配置
- ✅ 可选择以控制台或玩家权限执行命令
- ✅ 支持 `{player}` 占位符替换
- ✅ 明文记录玩家首次进入信息
- ✅ 提供重载命令实时更新配置

## 安装方法

1. 将插件 JAR 文件放入服务器的 `plugins` 文件夹
2. 启动服务器生成默认配置文件
3. 编辑 `plugins/FirstJoinWorld/config.yml` 进行配置
4. 重启服务器或使用重载命令

## 配置文件说明

### config.yml 示例

```yaml
# 世界配置 - 只有这里列出的世界才会被检测
worlds:
  # 主世界配置
  world:
    commands:
      - command: "say {player} 首次进入了主世界!"
        as-console: true
      - command: "give {player} diamond 1"
        as-console: true
  
  # 下界配置
  world_nether:
    commands:
      - command: "say {player} 首次进入了地狱!"
        as-console: true
      - command: "effect give {player} fire_resistance 30 1"
        as-console: true
  
  # 末地配置
  world_the_end:
    commands:
      - command: "say {player} 首次进入了末地!"
        as-console: true
      - command: "give {player} elytra 1"
        as-console: false  # 以玩家权限执行
```
## 命令和权限
```bash
/fjw reload
```
- 重载插件配置，需要 firstjoinworld.reload 权限（默认: OP）
- 插件会在 plugins/FirstJoinWorld/records.txt 中记录玩家首次进入信息