# 学习通截止提醒

面向超星学习通的 LSPosed / Xposed 模块，自动捕获**作业**与**章节任务点**的截止时间，提供桌面小组件、多档位通知提醒与免打扰调度。

> **维护范围与上游说明**
>
> - **上游项目**：本仓库 fork 自 [qingzhou704](https://github.com/qingzhou704) 的 [Xposed-Modules-Repo/dev.chaoxingdeadline](https://github.com/Xposed-Modules-Repo/dev.chaoxingdeadline)，在保留原作者署名与 [Apache License 2.0](LICENSE) 的前提下进行二次开发。
> - **当前版本**：`1.19.0`（`versionCode 35`）。本 fork 只维护一条主线——**把作业和章节任务点收全、仅隐藏真正已完成的项目**。此前加入又移除的扩展功能（课表、月历、统计、备份、悬浮窗、每日摘要、磁贴等）不再恢复，详见 [CHANGELOG.md](CHANGELOG.md)。
> - **已知限制**：若超星学习通后续调整接口或页面结构，本模块的捕获能力可能失效。

## 下载与安装

### 固定直链（始终指向最新 Release，可直接收藏）

- Release 变体：[Deadline-release.apk](https://github.com/suiren0219/dev.chaoxingdeadline/releases/latest/download/Deadline-release.apk)
- Debug 变体：[Deadline-debug.apk](https://github.com/suiren0219/dev.chaoxingdeadline/releases/latest/download/Deadline-debug.apk)

上述直链会在每次发版时自动覆盖为同名资产，无需随版本号更换链接。手机端也可以在模块内进入 **设置 → 下载最新版**，应用会自动按当前已安装包的变体匹配下载链接。

[最新 Release 说明](https://github.com/suiren0219/dev.chaoxingdeadline/releases/latest)｜[全部版本](https://github.com/suiren0219/dev.chaoxingdeadline/releases)

> 上游仓库的 [Release](https://github.com/Xposed-Modules-Repo/dev.chaoxingdeadline/releases/latest) 仅包含原作者功能；本 fork 的桌面小组件、章节任务点捕获与提醒增强请从上方链接下载。

### 签名说明与覆盖安装

当配置了仓库签名密钥（`keystore.properties` / CI Secrets）时，`release` 与 `debug` 变体使用同一套签名；未配置正式签名时，构建会回退到各自环境的调试签名。**不同签名（包括原作者官方包与本 fork 包）之间无法直接覆盖安装**，若需切换必须先卸载（会清除本地数据库）。

若安装时遇到 `INSTALL_FAILED_UPDATE_INCOMPATIBLE`，说明已装版本与新包签名不一致，而非 APK 损坏。可通过 `adb` 核对当前已安装包的证书指纹：

```bash
adb shell pm path dev.chaoxingdeadline          # 返回形如 package:/data/app/.../base.apk
adb pull /data/app/.../base.apk installed.apk   # 去掉开头的 package:
java -jar <android-sdk>/build-tools/36.0.0/lib/apksigner.jar verify --print-certs installed.apk
```

比对输出中的 `SHA-256 digest`：

| SHA-256 前缀 | 签名来源 | 处理建议 |
| --- | --- | --- |
| `90ae73d9…` | GitHub Actions 构建（CI 发布的 `Deadline-release.apk` / `Deadline-debug.apk`） | 与 Release 下载包同签名，可直接覆盖 |
| `be89aa11…` | 本地配置 `keystore.properties` 时的本仓库正式签名 | 与同密钥本地构建产物可直接覆盖 |
| `47e8918b…` | 本地未配置密钥时的本机 debug 签名 | 仅与同机 debug 构建产物可直接覆盖 |
| 其他 | 原作者官方包或其他机器打出的调试包 | 无法覆盖，需卸载后重装（见下文数据备份） |

> CI 仓库正式签名 Secret 未配置时，两个变体均回退使用 runner 的调试密钥（`90ae73d9…`）。原作者官方包的私钥不在本仓库中，无法签出与官方包互通的 APK。

### 卸载前备份与恢复待办数据

卸载应用会清除 `deadlines.db`。自 `1.19.0` 起模块内已移除备份/恢复入口；如需跨签名迁移且设备已 Root，可在卸载前导出 SQLite 数据库，重装后再放回并修正权限：

```bash
# 卸载前导出
adb shell su -c "cp /data/data/dev.chaoxingdeadline/databases/deadlines.db /sdcard/Download/"
adb pull /sdcard/Download/deadlines.db
```

```bash
# 重装后恢复
adb push deadlines.db /sdcard/Download/deadlines.db
adb shell su -c "cp /sdcard/Download/deadlines.db /data/data/dev.chaoxingdeadline/databases/"
adb shell su -c "chmod 660 /data/data/dev.chaoxingdeadline/databases/deadlines.db"
# 查询重装后的应用 UID（例如 10390）并修正文件归属
adb shell "run-as dev.chaoxingdeadline id -u"
adb shell su -c "chown 10390:10390 /data/data/dev.chaoxingdeadline/databases/deadlines.db"
adb shell am force-stop dev.chaoxingdeadline
```

> `1.19.0` 未改动数据库表结构，从 `1.18.x` 导出的 `deadlines.db` 可直接恢复使用。

## 快速开始

- **运行环境**：Android 8.0+（API 26+）、LSPosed 框架、超星学习通（`com.chaoxing.mobile`）

1. 安装本模块并在 LSPosed Manager 中启用，作用域仅需勾选 **学习通**。
2. 打开学习通并正常浏览课程页面，模块会自动捕获作业与章节任务点。
3. 临近截止时系统会按设定档位推送通知提醒（Android 12+ 建议授予精确闹钟权限）。
4. **桌面小组件**：长按桌面空白处添加 **「待办」**（默认 4×2，支持缩放）或 **「待办小卡」**（2×2），点击 `⟳` 可手动刷新。
5. **待办标签**：支持按关键字搜索、按「作业 / 章节」筛选、一键标记完成，点击条目可跳转至学习通对应页面。
6. **我的标签**：集中提供设置、课程管理（逐课程独立开关）与关于页。

> **显示与隐藏原则**：所有未完成的**作业**与**章节任务点**（包括已过截止时间者）都会显示；只有接口标记为已提交，或你手动标记「完成」的条目才会隐藏。

## 本 fork 改动

### 收全与隐藏规则

自 `1.19.0` 起，模块**只收集作业与章节任务点**，不再扫描考试与课堂活动，每门课程的请求次数随之减半。

**隐藏条件只有一条：仅隐藏真正做完的项目。**

| 任务状态 | 是否显示 |
| --- | --- |
| 未到截止、未提交 | 显示 |
| **已过截止、未提交** | **显示**（已过期未交更应保留提醒） |
| 连续两轮扫描未返回 | **显示**，仅标记「可能已撤销」 |
| 学校字段标记为已提交 | 隐藏 |
| 手动点击「完成」 | 隐藏 |

此前解析层存在 `if (dueAt <= now) return null;`（上游原有逻辑），导致任何已过截止时间的作业在解析阶段即被丢弃、无法入库；同时“过期即隐藏”“扫不到即判完成”的策略会让列表越用越空。`1.19.0` 移除了该截断并修正了展示规则。

### 保留的核心功能

- **桌面小组件**：提供「待办」（默认 4×2）与「待办小卡」（2×2），纯原生 `RemoteViews` 实现，毛玻璃风格并跟随系统深浅色。
  - 「待办」小组件会根据实际高度自动计算显示行数（1–8 行），拉高即可查看更多条目，无需翻页；行内展示类型徽标、课程、标题与剩余时间，点击直达学习通对应页面。
  - 行容器采用 `LinearLayout` 而非 `ViewFlipper` / `StackView`，避免单子视图或依赖 `RemoteViewsService` 带来的限制。
- **提醒增强**：
  - 支持「截止时提醒」（到达截止时刻再提醒一次）。
  - 支持免打扰时段（默认 `23:00–07:00`），时段内提醒不发声弹窗且不丢失，可选顺延至时段结束后立即补发。
  - 通知按场景拆分独立渠道（截止提醒、即将截止、免打扰提醒等），可在系统通知设置中分别管理铃声与重要程度。
  - 通知栏直接提供「稍后 30 分钟」（仅延后该条提醒，不修改截止时间）与「标记已完成」操作。
- **章节任务点主动拉取**：除被动截获外，支持通过 `gas/clazz` 主动扫描未手动点开的课程章节任务点。
- **搜索、筛选与课程管理**：主界面支持按标题/课程搜索及按「作业 / 章节」筛选；课程管理支持按课程与类型独立开关。
- **两标签毛玻璃界面**：精简为 **待办** 与 **我的** 两个标签，使用原生绘制实现统一视觉，不引入第三方模糊库（API 26+ 一致）。
- **最小权限边界**：不扩大 Xposed 作用域，不新增权限。

### 仍生效的历史修复

- **1.5**：课程扫描评分不再自动屏蔽课程（此前连续多天空扫描会让该课程待办静默消失，现仅降频并保留数据）；错过的提醒按最贴近当前的档位补发。
- **1.6**：修复提醒档位为「截止时刻」（提前 0 分钟）被误判为未配置导致不触发的问题，改为以 `-1` 作为未配置哨兵。
- **1.11**：
  - 根治重复待办：改用「课程名 + 课程 ID」双重判定替代仅按 `course_id` 精确匹配，解决被动捕获的 `legacy:` ID 与主动扫描真实 ID 冲突导致的重复入库，并在数据库升级时自动合并旧重复项。
  - 新增章节任务点主动拉取通道。
  - 兼容部分小组作业使用 `closeDate` / `endDate` 字段表示截止时间的情况，放宽时间兜底字段匹配。

### 1.19.0 移除的功能

已移除课表整套（逐周抓取、周网格、JSON/ICS 导入、上课提醒、小组件课表面）、月历与调休、统计概览、备份导出、悬浮窗面板、每日摘要入口、快捷设置磁贴、手动添加待办、课表字段映射、上课期间加强检测、课程任务总览页与课程详情页（共删减约 11,400 行代码）。

**数据库表结构保持兼容**，升级后既有数据仍保留并按新规则展示。完整变更记录见 [CHANGELOG.md](CHANGELOG.md)。

## 构建与测试

- **构建环境**：JDK 21、Android SDK（`compileSdk 36`、`buildToolsVersion 36.0.0`、`minSdk 26`）

```bash
./gradlew :app:assembleRelease    # 构建 release 包
./gradlew :app:assembleDebug      # 构建 debug 包
./gradlew :app:testDebugUnitTest  # 运行单元测试（解析、存储、提醒、设置与启动烟测等）
```

> **Windows 提示**：工程路径应仅包含 ASCII 字符。路径含中文可能触发 JDK 展开 `@argfile` 时的编码问题，导致 `./gradlew test` 找不到测试类；可将工程移至纯 ASCII 目录，或使用目录联接 / 符号链接映射后执行。Linux CI 不受影响。

推送 `v*`（或上游风格 `[0-9]-*` / `[0-9][0-9]-*`）标签会自动触发 `.github/workflows/release.yml` 构建并发布 APK；手动触发 `workflow_dispatch` 仅执行构建验证而不发布 Release。签名密钥通过仓库 Secrets（`SIGNING_KEYSTORE_BASE64`、`SIGNING_STORE_PASSWORD`、`SIGNING_KEY_ALIAS`、`SIGNING_KEY_PASSWORD`）注入，未配置时回退为调试签名。

## 隐私与数据脱敏

本仓库的代码、文档、测试数据及完整 Git 历史均已进行脱敏处理：

- **无真实个人数据**：示例与测试中的课程名、教师姓名、教室、学号、`curriculumUuid` 等均为占位数据。
- **无真实设备标识**：请求头中的 User-Agent 仅包含 Android 与学习通客户端版本信息，不含具体机型；文档中不出现真实设备型号、局域网地址或本机路径。
- **数据仅存本地**：模块本身**不声明 `INTERNET` 权限**，所有待办与配置仅保存在本机应用私有目录。
- 模块在学习通进程内捕获数据时复用学习通自身会话，不额外收集或向第三方上传任何信息。

若基于本仓库二次开发，建议延续上述隐私与脱敏约定，避免将个人课程或设备信息提交进仓库。

## 致谢与署名

- **原作者**：[qingzhou704](https://github.com/qingzhou704)（上游项目：[Xposed-Modules-Repo/dev.chaoxingdeadline](https://github.com/Xposed-Modules-Repo/dev.chaoxingdeadline)）
- 感谢原作者的开源工作；原作者代码与本 fork 的所有增量修改均遵循 [Apache License 2.0](LICENSE)。

## 开源许可与第三方组件

本项目基于 [Apache License 2.0](LICENSE)（SPDX：`Apache-2.0`）开源。分发、修改或二次开发时请保留版权声明、许可证文本及第三方组件声明。

本项目使用或引用了以下第三方组件（详见 [NOTICE](NOTICE)）：

- Android Gradle Plugin / Gradle Wrapper
- Android SDK APIs
- libxposed API 102
- `app/libs/service-102.0.0-patched.aar`
- `app/libs/interface-102.0.0-patched.aar`

其中两份 `*-patched.aar` 仅用于本模块针对目标 libxposed API 版本的构建与运行；若重新分发或继续修改，请保留其上游项目的许可证、版权与 NOTICE 声明。

## 免责声明

本项目仅用于个人待办提醒与学习辅助，不隶属于超星、学习通或任何学校平台。使用本项目时请遵守所在学校、课程平台及相关服务的使用规则。
