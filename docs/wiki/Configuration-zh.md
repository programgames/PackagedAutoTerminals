# 配置

配置文件是 `config/packagedautoterminals.cfg`。你也可以在游戏中修改：依次打开 Mod Options、PackagedAuto Terminals、Config。

| 条目 | 默认值 | 作用 |
|---|---|---|
| `refreshTicks` | 20 | 两次扫描网络之间的间隔，单位为刻，范围 5 到 200。只有内容变化时，终端才会发送数据包。 |
| `pullHolderFromNetwork` | true | 当你把配方保存到一台没有储存器的机器时，从 ME 网络取出一个空白样板包储存器。设为 `false` 时，终端会要求你自己放入储存器。分组行上的按钮在两种取值下都会取用储存器，因为点击它是你自己的决定。 |
| `portableEncoder` | true | 允许使用[储存器模式](Holder-mode-zh)。 |
| `machinesTab` | true | 显示 Machines 标签及其报告。 |
| `highlightSeconds` | 15 | 图钉在世界中标记机器的持续时间，单位为秒，范围 3 到 120。 |
| `wirelessPowerPerTick` | 1.0 | 无线终端的能耗，单位为 AE/刻，范围 0 到 1000。设为 0 时，无线终端不耗电。 |
| `wutModeId` | 41 | 终端在 AE2WUT 无线通用终端中的模式 ID，范围 0 到 127。只有与其他模组冲突时才修改。修改后需要重启游戏。修改之前组装的通用终端会保留旧的 ID。 |

## 由哪一端决定

在服务器上，`refreshTicks`、`pullHolderFromNetwork`、`portableEncoder`、`machinesTab` 和 `wirelessPowerPerTick` 由服务器的配置文件决定。`highlightSeconds` 由每位玩家在自己的客户端设置。`wutModeId` 在服务器和每个客户端上必须相同。
