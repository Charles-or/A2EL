<div align="center">

# 👁️ A2EL

[简体中文](README.md) | [English](README.en.md)

![Release](https://img.shields.io/github/v/release/Charles-or/A2EL)
![Downloads](https://img.shields.io/github/downloads/Charles-or/A2EL/total)
![License](https://img.shields.io/github/license/Charles-or/A2EL)
![Android](https://img.shields.io/badge/Android-12%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF)

</div>

**A2EL（A 20-20-20 Eye Land）** 是一个开源的 20-20-20 护眼计时应用：
只统计亮屏时间，亮屏满 20 分钟后弹出岛式通知，提醒你看向 6 米外、休息 20 秒，然后自动进入下一轮。

> A 20-20-20 eye-care timer counting screen-on time only, with island reminders every 20 minutes. Fully local, no network permission.

<table align="center">
  <tr>
    <td align="center" width="33%"><img src="docs/images/home.jpg" width="100%" alt="主页计时中" /></td>
    <td align="center" width="34%"><img src="docs/images/island.jpg" width="100%" alt="岛提醒" /></td>
    <td align="center" width="33%"><img src="docs/images/tile-panel.jpg" width="100%" alt="磁贴长按面板" /></td>
  </tr>
  <tr>
    <td align="center">主页计时中</td>
    <td align="center">岛提醒</td>
    <td align="center">磁贴长按面板</td>
  </tr>
</table>

## ✨ 功能

### 计时
- 只统计亮屏时间，息屏自动暂停、亮屏自动恢复；休息阶段息屏满时长视为休息完成
- 长休息：每 N 轮休息自动延长（默认关，2–10 轮、10–600 秒可调）
- 一次性本轮时长：未启动时点圆环数字直接改这一轮，休息后自动恢复自定义时长
- 未计时时按钮为「进入休息」，随时手动开始一次休息
- 「暂停 N 分钟」：到时直接进休息弹岛，杀进程/重启不丢
- 睡眠时段：到点无论亮屏息屏直接停表，睡醒第一次亮屏弹「早上好」，60 秒无操作自动开始新的一天

### 提醒
- Android 16+ Live Update 岛式呈现，HyperOS、ColorOS 等国产定制系统亦可借此上岛；不支持时回退标准通知
- 息屏过久询问：息屏太久再亮屏时问「继续 / 重新 / 进入休息」，15 秒不点默认继续——适合息屏期间去看另一台设备的场景
- 休息开始/结束两组独立反馈：振动 5 预设 + 自定义节奏，8 种内置提示音 + 自定义，独立音量，走媒体音渠道，插耳机只走耳机
- 提示音播放前温和闪避其他音频，不抢、不炸
- 全屏悬浮提醒（可选，默认关）：全屏游戏/视频时岛被盖住，休息时在屏幕上浮一张方形小卡（计时器主体，图标可作背景水印/放提示语旁/隐藏，默认右上角 150dp，可拖动改位置、调大小，深浅跟随应用）；只在横屏浮卡避免与岛重复提醒，开启 root 增强后任意方向真全屏才浮卡

### 界面
- 控制中心磁贴：点按开始/暂停，长按弹出悬浮面板（圆环计时器 + 设置，背景模糊）
- 主页 / 自定义 / 设置三页，中英文双语
- 深色模式、磨砂玻璃、自适应布局（手机单列、横屏双列、平板导航轨）
- 所有数字设置即时保存，输入即生效
- 关于页版本号连点有小彩蛋 🍊

### 其他
- 后台划卡继续运行：前台服务 + 精确闹钟里程碑，无后台轮询，低耗电
- 数据只存本地，备份/恢复用 JSON 文件
- 可选 root/Shizuku 增强（开机自启），核心功能不依赖

## 为什么做它

20-20-20 原则听起来简单，难的是「记得」。做了近视手术的我想要让自己使用手机时注意休息和尽量减缓疲劳，在手机里查找相关功能发现：Android系统做到了用眼时长统计，却没有做出遵循20-20-20原则的提醒功能（至于为什么不做好像不是我能够解释的...），注意到这点之后我便使用 Muse 协助我开发此简易应用。经过不断的自用调试和优化决定发出来供大家使用。A2EL 只做一件事：**统计你盯着屏幕的时间**，到点用岛式通知轻轻提醒一下，不打扰、不联网、不用注册。

## 可用性
- 系统要求：Android 12+
- 岛式呈现：Android 16 QPR1+（Live Update）
此应用理论上在所有拥有Live Update机制的安卓系统上可拥有最佳体验。
本人实际测试设备为搭载HyperOS 4 (Android 17)的Xiaomi 17。

## 📦 下载

到 [Releases](https://github.com/Charles-or/A2EL/releases) 下载最新 APK 安装即可。

## 🔒 权限说明

A2EL **没有联网权限**，不收集任何数据。声明的权限只有这些：

| 权限 | 用途 |
|---|---|
| 通知 | 弹岛提醒、息屏询问、早上好问候 |
| Live Update 升格 | 把提醒呈现为岛/胶囊形态 |
| 精确闹钟 | 20 分钟里程碑准时触发 |
| 前台服务 | 后台划卡后继续计时、监听亮屏/息屏 |
| 开机自启 | 重启后恢复计时状态 |
| 振动 | 休息开始/结束振动反馈 |
| 电池优化白名单 | 防止系统冻结导致提醒迟到（可选） |
| 悬浮窗 | 全屏悬浮提醒小卡（可选，默认关） |

## 🔨 构建

需要 JDK 17 和 Android SDK（platform 37.1 / build-tools 37.0.0）：

```bash
./gradlew :app:assembleRelease
```

Release 签名需自备密钥（根目录 `keystore.properties`，已 gitignore）；没有密钥时回退 debug 签名，可自测不可分发。

## 🙏 致谢

- UI 组件库 [ItosEO COUI](https://github.com/ItosEO/COUI-Kit)（MPL-2.0）
- 提示音为程序合成的短音，生成脚本见 `tools/gen_sounds.py`

## ☕ 赞助 / Support

如果它帮到了你，欢迎请作者吃点小零食 (´꒳`)

[爱发电赞助](https://afdian.com/a/charles-or)（海外用户可用 PayPal 支付）

## 📄 开源协议

[MIT License](LICENSE) © 2026 Charles
