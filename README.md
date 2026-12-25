# Slime Custom ClickGui

SlimefunHelper 的 ClickGui 风格插件：一个可移动、可缩放的窗口，左侧导航，中间模块卡片，右侧设置面板。

## 环境

- Minecraft 1.21.11，Fabric，Java 21
- SlimefunHelper 1.2.2.5 或更高版本

## 使用

1. 将 `slime-custom-clickgui-<版本>.jar` 与 SlimefunHelper 一起放入 `mods`。
2. 打开 ClickGui，在 `ClickGui` 模块的“ClickGui风格”中选择 `slime-custom-clickgui:custom`。
3. 重新打开 ClickGui。

| 操作 | 效果 |
| --- | --- |
| 左键卡片 | 开关模块；没有总开关的模块打开设置面板 |
| 右键卡片 | 打开 / 关闭设置面板 |
| Shift + 点击卡片 | 打开 SlimefunHelper 原版设置界面 |
| 中键卡片，或点击星标 | 收藏 / 取消收藏 |
| 直接输入文字，或 Ctrl + F | 搜索模块和设置 |
| 右键搜索框 | 清空搜索 |
| 拖动标题栏 | 移动窗口 |
| 中键标题栏 | 恢复默认位置和大小 |
| 拖动右下角 | 缩放窗口 |
| 在数值框上按住右键拖动 | 以滑条方式调整数值 |

窗口位置和大小、当前分组、打开的设置面板和收藏会被保存。

## 设置

在 `Tasks` 分组的 `CustomGui` 模块中修改：

- 主题：石墨、午夜蓝、茄紫、余烬、纸白，或自定义底色；可单独指定强调色；不透明度、背景变暗、圆角
- 布局：侧栏、卡片、设置面板的宽度，紧凑卡片
- 行为：动画、悬停提示

“全配置”页以及其他插件添加的工具页沿用 SlimefunHelper 自己的样式。

## 构建

```
./gradlew build
```

产物在 `build/libs`。指定 SlimefunHelper jar：`-Pslimefunhelper_local_jar=<路径>`。

圆角贴图 `corners.png` 由 `python tools/make_corners.py`（需要 Pillow）生成。

## 测试

`test-mcp-scripts/` 中的脚本通过 Slime MCP 操作开发客户端（`./gradlew runClient`，端口 25591），流程写在各脚本开头。
除 `20261224-overview.py` 和 `20261224-interaction.py` 外，其余脚本需要在 `run/config/controller-mcp.json` 中将 `enableExecuteJs` 设为 `true`。

### 本轮兼容性测试

2026-12-24 测试 `slime-custom-clickgui-1.0.0.jar` 和 SlimefunHelper 1.2.3.1。`gradlew.bat assemble` 通过，插件声明支持 `minecraft >=1.21`，实际验证结果见下表。启动测试使用工作区 PCL 实例的游戏文件和对应版本依赖，配置和日志写入独立测试目录。

| Minecraft | 启动 | 界面验证 |
| --- | --- | --- |
| 1.21.1 | 通过 | 打开自定义 ClickGui 和设置抽屉。 |
| 1.21.4 | 通过 | 搜索到 BoatFly 并打开设置抽屉。 |
| 1.21.8 | 通过 | 搜索到 BoatFly，确认 Zoom 设置抽屉正常绘制。 |
| 1.21.11 | 通过 | 开发客户端验证了搜索与清空、BoatFly 卡片和抽屉开关、工具页切换。交互断言通过，截图中部分文字缺笔。 |
| 26.1.2 | 失败 | 原宿主声明只支持 26.1。使用仅调整版本声明的诊断宿主后，插件注册模块时抛出 `NoClassDefFoundError: net/minecraft/class_437`。 |
| 26.3 | 失败 | 插件注册模块时抛出同样的 `NoClassDefFoundError`。 |

本地工作区中的启动矩阵、日志和截图位于 `build-summary/slime-custom-clickgui-compat-20261224/`。
