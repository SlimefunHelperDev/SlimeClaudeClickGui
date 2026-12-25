# Slime Custom ClickGui

为 SlimefunHelper 提供可移动、可缩放的 ClickGui，支持模块搜索、收藏和主题设置。

## 安装

需要 Fabric、Fabric API、Java 21 或更高版本，以及 SlimefunHelper 1.2.2.5 或更高版本。已验证可打开界面的 Minecraft 版本为 1.21.1、1.21.4、1.21.8 和 1.21.11。

1. 下载插件 JAR，放入 Minecraft 的 `mods` 文件夹。[下载 Release](https://github.com/SlimefunHelperDev/SlimeClaudeClickGui/releases)
2. 在 SlimefunHelper 的 `ClickGui` 模块中，将“ClickGui 风格”设为 `slime-custom-clickgui:custom`，然后重新打开界面。

## 使用

- 左键点击模块卡片可切换开关，右键可打开设置。
- 按 `Ctrl+F` 搜索，点星标收藏模块。
- 拖动标题栏移动窗口，拖动右下角调整大小。
- 在 `Tasks → CustomGui` 中调整主题和布局。

## 构建

运行 `./gradlew build`，产物位于 `build/libs`。
