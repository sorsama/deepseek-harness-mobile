<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile，手机上的 DeepSeek Harness" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  一款 Android 应用（现已提供 iPhone 和 iPad 测试版），让你在手机上操控 <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a>。
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/zh-CN/beta"><img alt="Google Play 封闭测试" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
  <a href="https://discord.gg/KNQSuDfhYv"><img alt="Discord" src="https://img.shields.io/badge/Discord-join%20the%20chat-5865F2?style=flat-square&logo=discord&logoColor=white"></a>
  <a href="https://github.com/sponsors/sorsama"><img alt="Sponsor" src="https://img.shields.io/badge/Sponsor-GitHub%20Sponsors-EA4AAA?style=flat-square&logo=githubsponsors&logoColor=white"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/sorsama/deepseek-harness-mobile?style=flat-square"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/actions/workflows/ci.yml"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/sorsama/deepseek-harness-mobile/ci.yml?branch=main&style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square">
  <img alt="iOS 15+ beta" src="https://img.shields.io/badge/iOS-15%2B%20beta-0A84FF?style=flat-square">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square"></a>
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>中文</b> ·
  <a href="README.hi.md">हिन्दी</a> ·
  <a href="README.es.md">Español</a> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.th.md">ไทย</a>
</p>

DeepSeek Harness 是一个运行在你电脑上的 AI 编程代理，自带网页界面。DSH Mobile 连接到这个 harness，把同样的操作搬进原生 Android 应用。你可以在电脑前开始一个任务，然后在手机上跟进进度、回答它的提问、批准它要执行的命令。

你不需要电脑。在大多数 Android 手机上，应用可以自己运行 harness：点一次**设置**，手机就有了自己的 harness。如果你已经在电脑上运行 harness，应用也可以连接它，通过家里的 Wi-Fi，或者通过中继在任何地方连接。

这是一个非官方的社区应用。

[项目主页](https://dshm.zyphite.com)用一页做了概览，[文档索引](docs/README.md)和[用户指南](docs/USER-GUIDE.md)（英文）涵盖了全部界面、设置方式和开发参考（另见 [wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki)）。

有问题、遇到困难，或者只是想聊聊？欢迎加入 [Discord](https://discord.gg/KNQSuDfhYv)。

## 截图

| 连接 | 对话 | 轨迹 | 详情 |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="连接界面，地址栏里填好了 harness 的地址"> | <img src="docs/images/chat.png" width="200" alt="回复正在流式输出，顶栏显示“运行中”，停止按钮可见"> | <img src="docs/images/trajectory.png" width="200" alt="轨迹标签页，列出第一个回合的每一次工具调用"> | <img src="docs/images/session-info.png" width="200" alt="详情面板，显示会话及其模型、上下文用量和活动"> |
| 粘贴 harness 打印出的链接，就能连接并登录。 | 回复实时流式显示。工具调用折叠成一行，点开即可查看。 | 每一次工具调用，按回合排列。 | 会话的模型、上下文、目标、计划模式和后台任务。 |

| 子代理 | 终端 | 会话 | 预览 |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="子代理的对话记录，包含它的发现，下方是发送追问的输入框"> | <img src="docs/images/terminal.png" width="200" alt="harness 电脑上的终端，显示一次全部通过的测试运行"> | <img src="docs/images/sessions.png" width="200" alt="按最近更新排序的会话抽屉，有一张需要你处理的会话卡片、一个正在运行的会话和日期标题"> | <img src="docs/images/preview.png" width="200" alt="全屏预览中的 README，按 GitHub 的样子显示，里面有徽章、表格和代码块"> |
| 查看子代理做了什么，并给它发一条追问。 | harness 电脑上一个真正的 shell。 | 一眼看清哪些在运行、哪些在等你。按最近更新排序、按项目分组，或者排成你自己的顺序。 | README 按 GitHub 的样子显示，独占整个屏幕。 |

| 外观 | 颜色选择器 | 浅色主题 | 深色主题 |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="外观设置，显示自定义强调色、文字大小和触感反馈选项"> | <img src="docs/images/accent-picker.png" width="200" alt="自定义颜色选择器，有色相条、明度区域和十六进制输入框"> | <img src="docs/images/light.png" width="200" alt="浅色主题下的对话"> | <img src="docs/images/dark.png" width="200" alt="深色主题下的对话"> |
| 七种强调色，或者任意颜色，还能试一试触感反馈。 | 用色带和色域选颜色，或直接输入十六进制代码。 | 浅色主题，带暖色纸张质感。 | 深色主题，或跟随系统。 |

## 能做什么

- 和代理对话。回复会连同推理过程、代码块和工具调用一起流式显示。你可以附加照片和文件，用 `@` 引用文件和会话，用 `/` 运行命令和技能；在没有打开会话时点击输入框会自动创建或复用会话并聚焦键盘。
- 在 Android 上使用手机自带的语音识别听写消息（优先离线模型，支持 11 种语言，键盘快捷键 `Ctrl+M`；音频不会发给 harness）。
- 自由控制细节程度：**工作步骤**提供四档（**精简**、**标准**、**详细**、**完全展开**），工具输出支持水平滚动与全屏搜索查看器，还支持**自动翻译思考过程**（需翻译插件）、对可重试失败回合点击**重试**（`0.2.2-rc.2+`）以及**回退**（需 `dsh-rewind-plugin`）。
- 长按消息、工具调用或文件（桌面端可右键），查看快捷操作：复制内容、修改已发消息并重发、在下一条消息中引用文件、查看原始 JSON 或回退。点其他位置即可清除文本选中。
- 处理代理需要你做的事：批准或拒绝命令，回答提问（包括限时问题），在计划开始前先审阅。
- 盯住耗时较长的工作：目标、待办列表、排队或引导消息（**默认发送模式**）、后台任务、子代理以及只读的**代理团队（Agent Teams）**面板。
- 轻松管理会话与主机：置顶、长按移动会话与项目、按项目分组、下拉刷新、有任务运行时直接弹出**停止并归档**、在详情中**复制会话 ID**，并在侧边栏**远程控制**面板快速切换主机与快捷入口。
- 在**轨迹**标签页查看每回合**耗时分布**条形图与记录检查器（耗时、Token、原始 JSON）。
- 所有地方都用同一个搜索框：会话、模型、命令、插件、定时任务和工作区文件。
- 回合结束、目标完成或受阻、代理等待回答时收到通知，连接会在后台保持。
- 使用完整**工作区**：浏览和预览文件（Markdown、代码、diff、CSV 表格、JSON 树、笔记本、沙箱化 HTML/SVG、PDF、图片、视频、音频和压缩包，支持查找和**保存副本**），打开真实**终端**，并在隔离的**浏览器**标签页查看开发服务器或本地链接。
- 管理 harness 本身：**模型与 API 密钥**（含自定义 OpenAI/Anthropic/Gemini 提供商、模型发现与默认模型）、**DeepSeek 账号**登录（内置与本机回环 harness 支持一键登录，并可选第二货币余额估算）、**Harness 设置**（网页搜索/抓取、Shell、子代理、代理循环、会话日志、权限、代理预设及通用插件页）、插件（含**发现**市场）、桌面端界面插件（`dsh-ui-sync`）、定时任务和已归档会话。
- 适配多种屏幕：手机、平板、折叠屏（书本式和悬停模式）以及 Chromebook / 桌面窗口，支持可固定、可调宽度的侧边栏、键盘快捷键、鼠标悬停/右键菜单和拖放或 `Ctrl+V` 附件。详见 [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md)。
- 把应用调成你喜欢的样子。Ink 设计提供浅色与深色模式、七种强调色预设或自定义颜色、OLED 纯黑、可调字号、可测试的触感反馈，以及可选的输入框**节日主题**（**冬季**、**万圣节**、**农历新年**）。
- 应用界面支持英语、中文、印地语、西班牙语、法语、阿拉伯语、孟加拉语、葡萄牙语、俄语、乌尔都语和泰语，并支持从右到左书写。
- GitHub 版可在应用内直接更新：下载、校验并交给 Android 安装程序。（Google Play 版通过 Google Play 更新。）

详见[用户指南](docs/USER-GUIDE.md)（英文）和[更新日志](CHANGELOG.md)。

## 不需要电脑：手机上的 harness（测试版）

| 连接 | 设置 | harness 页面 | 项目 | 审批 |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="本机模式下的连接页面，内置 harness 卡片和设置按钮"> | <img src="docs/images/on-device/setup.png" width="160" alt="正在解包的设置页面，以及手机上命令如何运行的说明"> | <img src="docs/images/on-device/control.png" width="160" alt="harness 页面，包含命令选择、项目和 harness 更新"> | <img src="docs/images/on-device/projects.png" width="160" alt="这台手机上的项目，有一个克隆下来的仓库"> | <img src="docs/images/on-device/approval.png" width="160" alt="一条等待允许或拒绝的命令，完整显示"> |
| 新安装的应用会打开这里。 | 下载、校验、解包、启动、登录。 | 启动、停止、命令、更新、存储、日志。 | 克隆、导入、分享，或在文件应用中打开。 | 选了先问我，每条命令都会等你。 |

**测试版。** 内置 harness 是 0.22.0 的新功能，只在模拟器和一台三星手机上测试过，所以可能还不能在每台手机上正常运行。电脑上的 harness（局域网、中继）或 Termux 里的 harness 仍然和以前一样可用。

应用可以在自己内部运行 DeepSeek Harness：一个带 Node.js 和 harness 的小型 Linux 系统，只下载一次，按签名校验，用 `proot` 运行。它和你在电脑上运行的是同一个 harness，会话和工具都一样。

- **代价。** 第一次大约下载 155 MB，在手机上占用约 1.1 GB（设置过程中需要约 1.4 GB 可用空间）。运行时 harness 大约占用 300 到 400 MB 内存。需要 Android 8.0 或更高版本的 64 位手机，以及一个 DeepSeek 账号（一键**登录 DeepSeek**）或某个模型服务商的 API 密钥（在**设置 → 模型**中添加）。
- **能做什么。** 对话、代理和子代理、文件和 shell 命令（`git`、`node`、`npm`、`curl`，更多工具可用 `apt-get` 安装）、克隆 Git 仓库，以及应用连接电脑上的 harness 时能做的一切。
- **不能做什么。** 在沙箱里运行命令（Android 不允许应用内有沙箱），访问你的照片、下载或其他应用，或在手机上运行模型。它通过互联网连接你的模型服务商。
- **命令。** 你来决定代理要运行命令时怎么办：**直接运行**，或**先问我**，后者会完整显示每条命令，等你允许或拒绝。无论哪种，harness 都留在应用内部；命令可以上网，也能修改 harness 自己的文件和项目。
- **你的文件。** 项目保存在应用里，并在系统文件应用中以 **DSH Mobile** 显示，你可以打开它们、复制文件进出，或把项目打包成 zip 分享。
- **更新。** harness 的新版本不需要更新应用就能获得：应用只提醒你一次，你点更新时安装（如果打开了自动安装，也可以在 Wi-Fi 下自己装）。新版本启动不了时，会自动换回之前的版本。应用本身在**设置，关于**里更新。这两者是分开的。
- **保持运行。** Android 会停止后台工作。harness 页面有一个检查清单（通知、电池、后台进程限制），有些手机厂商还需要单独设置。

完整指南（含按应用提示整理的疑难解答）见 [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md)（英文）。

## iPhone 和 iPad（测试版）

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="iPhone 和 iPad 上的 DSH Mobile" width="100%">
</p>

**iOS 版正在测试中。** 自 0.25.0 起，应用也支持在 iPhone 和 iPad 上运行，共用相同的会话列表和聊天界面（iPad 可并排显示列表与对话）。目前仅在 iOS 模拟器中验证过，可能会有小问题，欢迎带上设备型号、iOS 版本和问题截图[提交 issue](https://github.com/sorsama/deepseek-harness-mobile/issues/new)。

- **已支持：** 通过局域网连接电脑上的 harness、中继配对、会话列表、查看与发送消息、停止回复，以及响应审批、提问和计划审阅。
- **暂未支持：** 附件、设置页、模型/预设选择、斜杠命令、子代理、轨迹与文件标签页、听写和通知。内置 harness 仅支持 Android。
- **安装：** 每次构建提供 `DSH-Mobile-<version>-unsigned.ipa`（iOS 15+），可用 Sideloadly 或 AltStore 配合个人 Apple ID 侧载，步骤见 [docs/IOS.md](docs/IOS.md#installing-on-an-iphone)（免费 Apple ID 每 7 天需重签一次）。

## 快速开始

### 1. 安装应用

从[最新版本](https://github.com/sorsama/deepseek-harness-mobile/releases/latest)下载 APK 并安装。需要 Android 8.0 或更高版本。

或者加入 **Google Play 封闭测试**以获取自动更新。Play 版使用独立包名（`com.zyphite.dshmobile`，GitHub 版为 `com.labteto.dshmobile`），可与 GitHub 版并存安装且数据互不干扰（切换时需重新配对）。受 Google Play 政策限制，Play 版不包含内置手机 harness 和应用内更新器，并将 GitHub Sponsors 链接替换为可选打赏入口：

<p>
  <a href="https://dshm.zyphite.com/zh-CN/beta"><img alt="加入 Google Play 封闭测试" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. 让 harness 可以被访问

使用内置 harness（见上文）时这里什么都不用设置：选择**本机**，点**设置**即可。如果要用电脑上的 harness，它默认只在自己的电脑上监听。根据手机会在哪里使用，选择对应的方式。

#### 和电脑连着同一个 Wi-Fi

让 harness 在电脑的局域网地址上启动。harness 0.2.1-alpha.2 及更新版本可以这样做：

```sh
dsh web --host 192.168.1.20
```

把 `192.168.1.20` 换成你电脑的实际地址。harness 会打印一行类似 `dsh web: http://192.168.1.20:3080/?token=…` 的内容。在应用里选择**局域网**，把这整条链接粘贴到地址栏（或点粘贴按钮），然后点**连接**。链接里的令牌会让手机完成登录，之后这个 harness 会出现在**最近使用**里，下次直接点就行。更早的 harness 版本不支持 `--host`，需要打一个小补丁，见 [`harness/README.md`](harness/README.md)。

#### 不在家时

安装 [dsh-relay](https://github.com/sorsama/deepseek-harness-relay)。这是一个 harness 插件，提供密码、加密和设备配对。然后在应用里选择**中继**，扫描配对二维码。[wiki 上的 Relay 页面](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)有完整的步骤。

#### USB 数据线或模拟器

在电脑上运行 `dsh web` 和 `adb reverse tcp:3080 tcp:3080`。在应用里选择**本机**，用 `dsh web` 打印出的链接登录。

#### 在手机上运行

选择**本机**，点**设置**：应用会自己下载并运行 harness，然后登录。见 [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md)。

如果你想用自己的 Node 和 harness 版本，harness 也可以在 [Termux](https://f-droid.org/packages/com.termux/) 里运行（在同一页面展开**改用 Termux**），应用可以替你启动和停止它并自动登录。在 Termux 里配置 Node 目前还不是每台设备都能成功，请先阅读 [`harness/TERMUX.md`](harness/TERMUX.md)。

#### 你自己的 HTTPS 反向代理

在**局域网**模式下粘贴它的 `https://` 地址。代理会加密连接，但不会检查连过来的是谁。见 [`harness/README.md`](harness/README.md)。

### 3. 开始工作

从列表里选一个会话（从屏幕左边缘向右滑），或者新建一个。连接失败时，应用会说明原因，wiki 的[疑难解答页面](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting)就是按这些提示来组织的。

## 社区与帮助

- **提问、求助和闲聊：**[Discord 服务器](https://discord.gg/KNQSuDfhYv)。
- **Bug 和功能建议：**[GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues)。
- **安全问题：**请通过[安全政策](https://github.com/sorsama/deepseek-harness-mobile/security/policy)私下报告，不要发在 Discord 或公开的 issue 里。
- **支持项目：** 如果应用帮到了你，可以在 [GitHub Sponsors](https://github.com/sponsors/sorsama) 赞助。

## 安全

通过网络连接之前，请先阅读 [docs/SECURITY.md](docs/SECURITY.md)。已登录的手机能做代理能做的任何事，而代理会在你的电脑上执行命令。让手机登录这件事，要像交出 shell 权限一样慎重对待。

- 局域网模式会检查登录令牌，但不做任何加密。只在你信任的网络上使用。
- 中继模式加上了加密和固定证书，在你的网络之外也能用。
- 不要把 `dsh web` 链接给别人。拿到链接的人在 harness 重启之前都能登录。
- 内置 harness 留在应用内部，看不到你的照片、联系人或其他应用，但它的命令没有沙箱：命令可以上网，也能修改 harness 自己的文件、设置和保存的 API 密钥。选择**先问我**，就能在每条命令运行前先看一遍。

## 兼容性

DSH Mobile 针对 **DeepSeek Harness 0.2.2-rc.5 至 0.3.0-rc.4** 测试。最早到 0.1.6 的旧版 harness 大部分功能仍然可用，但较新的功能需要较新的 harness。[兼容性表](docs/COMPATIBILITY.md)列出了每个应用版本对应的 harness、内置运行时、`dsh-relay` 和 `dsh-ui-sync` 版本。

## 从源码构建

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

调试构建会显示为 **DSH Mobile Debug**，方便与正式版并存安装。macOS 上的 iOS 构建说明见 [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac)。

要用真实的 harness 检验应用，先构建一份 harness 源码，再运行一致性测试套件（CI 会同时针对 `0.2.2-rc.5` 与 `0.3.0-rc.4` 运行 OkHttp 与 Ktor 两套传输）：

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

发布构建的版本号取自 git 标签。[CONTRIBUTING.md](CONTRIBUTING.md) 介绍了开发流程、模块划分、风味校验和发布步骤。

| 路径 | 内容 |
|---|---|
| `app/` | Android 应用：平台界面、发布风味（`github` / `play`）、连接、通知、翻译 |
| `sharedUi/` | Android 和 iOS 共享的 Compose Multiplatform 界面：主题、组件、连接/配对、会话列表、对话、模型、运行时状态、自适应布局 |
| `core/` | Kotlin Multiplatform 协议代码：线路类型、RPC/流客户端、Ktor/OkHttp/Darwin 传输、重连、设置/账号/市场/ui-sync/汇率逻辑、事件折叠 |
| `iosApp/` | SwiftUI 宿主壳、XcodeGen 配置（`project.yml`）以及 iOS 构建/模拟器脚本 |
| `conformance/` | 启动真实 harness 并检查应用发出的每一个调用的测试 |
| `mock-harness/` | 供测试使用的小型模拟 harness 服务端与 CI 夹具 |
| `tools/` | 开发脚本：`capture/`、`icons/`、`shared-strings/`、`brand/`、`play/` |
| `harness/` | 内置 harness、局域网和 Termux 的设置指南 |
| `docs/` | [文档索引](docs/README.md)、[用户指南](docs/USER-GUIDE.md)、[架构](docs/ARCHITECTURE.md)、[协议](docs/PROTOCOL.md)、[兼容性](docs/COMPATIBILITY.md)、[iOS](docs/IOS.md)、[自适应布局](docs/ADAPTIVE.md)、[Play 发布](docs/PLAY-RELEASE.md)、[安全](docs/SECURITY.md) |

中继插件在单独的仓库里：
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay)。

## 许可证

[MIT](LICENSE)。随应用附带的第三方材料列在 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) 中。DeepSeek Harness 及其品牌归其所有者所有，本项目与他们没有任何关联。
