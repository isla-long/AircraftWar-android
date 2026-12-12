# 《飞机大战》Java Swing 到 Android 迁移说明

本文以软件构造实验归档中的 `Lab1/AircraftWar-base` 为 Java 版基准，并对照当前 Android 工程。下文的 Java 路径相对于该归档目录，Android 链接指向本项目源码。

迁移保留了 `512 × 768` 游戏坐标系、`40 ms` 逻辑步长、五档难度和原有设计模式。Android 端用 Compose 承接窗口、绘制和输入，用 Android 音频 API 承接播放，用 SQLite 承接成绩读写。按代码依赖顺序，可以先迁移规则，再接上画面与触控，随后处理音频和生命周期，最后接入结算及持久化。

## 1. 模块对应表

| 模块 | Java Swing 版 | Android 版与实现 |
| --- | --- | --- |
| 构建、应用入口 | IntelliJ IDEA 工程 `AircraftWar-base.iml`，`application/Main.java#main` 创建 `JFrame` | [Gradle 模块][app-build]编译 APK，[AndroidManifest.xml][manifest]注册启动页及竖屏方向，[MainActivity.kt][activity]通过 `setContent` 挂载 Compose。 |
| 首页、选择难度 | `DifficultySelect.java` 与 `DifficultySelect.form` 读取昵称和难度，确认后开启游戏窗口 | [HomeScreen.kt][home]通过输入框、难度选项和回调更新页面状态，直接提供开局、排行榜、自定义对局入口。 |
| 页面切换 | 由 `DifficultySelect`、`Game.checkResultAction()` 创建或关闭不同的 `JFrame` | [MainActivity.kt][activity]维护 `AppScreen`，在首页、配置页、对局、联机大厅和排行榜之间切换。 |
| 难度参数 | `application/difficulty-config`，由 `Game.readconfig()` 按行读取 | [GameConfig.kt][config]以 `DifficultyConfig` 和 `DifficultyRepository` 提供五套预设。 |
| 游戏主循环 | `GameTemplate.java` 继承 `JPanel`，用 `TimerTask` 定期执行游戏步骤；`Game.java` 实现各步骤 | [GameEngine.kt][engine]保留 `GameTemplate.step()` 和规则实现，[GameScreen.kt][game-screen]用协程定时调用并消费每步状态。 |
| 飞行物与战机 | `basic/AbstractFlyingObject.java`、`aircraft/AbstractAircraft.java`、`HeroAircraft.java` 及敌机类 | [FlyingObject.kt][flying]实现浮点坐标、生命、碰撞和对象失效。`HeroAircraft` 用 Kotlin `object` 实现单例，创建新对局时重置。 |
| 子弹与射击策略 | `bullet/` 中的 `BaseBullet`、`HeroBullet`、`EnemyBullet`；`aircraft/Stratege.java` 和五个策略类 | [FlyingObject.kt][flying]定义子弹类型，[ShootStrategy.kt][strategy]根据飞机持有的策略创建弹幕。 |
| 敌机与道具工厂 | `factory/EnemyFactory.java` 及各实现，`factory/PropSimpleFactory.java` | [GameFactories.kt][factories]集中创建敌机和道具，引擎负责决定生成时机、概率、位置和参数。 |
| 道具与观察者 | `aircraft/prop.java` 及五种道具；`observer/observer.java`、`propobserver.java` | [FlyingObject.kt][flying]定义 `Prop` 子类，[PropObserver.kt][observer]的观察者通过 `GameContextActions` 通知引擎处理炸弹和冻结。 |
| 触控操纵 | `HeroController.java` 注册 `MouseAdapter`，将拖动时的鼠标位置写给英雄机 | [GameScreen.kt][game-screen]用 `pointerInput`、`detectDragGestures` 获取触摸位移，换算后交给 `moveHeroBy()`。 |
| 场景、素材与图层 | `ImageManager.java` 通过 `ImageIO` 从 `src/images` 加载图片；`Game.paint(Graphics)` 绘图 | [GameArtwork.kt][artwork]统一选择背景资源，[GameScreen.kt][game-screen]缓存位图，以 Compose `Canvas` 绘制滚动背景和精灵。 |
| 对局信息与动效 | `Game.paintScoreAndLife()` 在画面上绘制分数和生命；战斗反馈包含命中、补给等音效 | [GameHud.kt][hud]绘制四角信息与首领血条，[CombatEffects.kt][effects]绘制命中火花和击毁爆炸。 |
| 暂停、结算与重开 | `Game.checkResultAction()` 取消定时器、写入成绩并打开排行榜窗口 | [GameScreen.kt][game-screen]协调 Activity 生命周期、手动暂停和结算，支持重开；[MainActivity.kt][activity]处理保存及跳转。 |
| 背景乐与短音效 | `player/musicPlayerThread.java` 使用 `javax.sound.sampled`；`musicThreadManager.java` 管理播放线程 | [AudioManagers.kt][audio]将循环背景乐交给 `MediaPlayer`，将短音效交给 `SoundPool`，通过事件接口与引擎连接。 |
| 排行榜展示 | `gradesList.java` 与 `gradesList.form` 使用 `JTable` 和 `DefaultTableModel` | [RankScreen.kt][rank]将 `ListView` 和 `BaseAdapter` 嵌入 Compose，适配器复用卡片行，计算名次并高亮第一名。 |
| 成绩存储 | `dao/GradeDao.java`、`GradeDaoImpl.java` 按难度读写 `grade_1` 到 `grade_5` 文本文件 | 保留 [GradeDao][dao] 接口，新增 [GradeRecord][record]、[SQLite 实现][sqlite]与 [RankDbHelper][database]，集中存放各难度成绩。 |
| 自定义对局 | 对应原版的固定难度参数体系，编辑入口由 Android 端新增 | [CustomGameScreen.kt][custom-screen]提供设置页，[CustomGameConfig.kt][custom-model]基于预设覆盖参数，[CustomGameConfigStore.kt][custom-store]保存设置。 |
| 联机与云榜 | 对应原版的单机对局与本地榜，联网功能由实验 5 新增 | [OnlineScreens.kt][online]承载匹配和云榜，[BattleClient.kt][battle]用 TCP 同步比分，[CloudRankClient.kt][cloud]走 HTTP。独立 [Java 服务端][server]负责配对、结算和持久化云榜。 |
| 界面主题与交互 | Swing 控件样式和表单布局 | [Theme.kt][theme]统一黑白主题、圆角和字体，[MonoControls.kt][controls]复用边框、输入框配色和主按钮按压动画。 |

## 2. 建立 Android 工程与页面入口

Java 版从 `Main.main()` 启动，先显示 `DifficultySelect` 窗口。确认后，程序读取用户输入的难度数字与名字，构造 `Game(difficulty, name)`，把游戏面板放进新的 `JFrame`，再调用 `game.action()`。

Android 版是单 Activity 应用。系统根据清单启动 `MainActivity`，它在 `onCreate()` 创建音频管理器和成绩 DAO，再在 `setContent { AircraftWarTheme { … } }` 中按 `AppScreen` 状态选择当前界面。首页通过状态和回调提交昵称、选定的预设与音频开关。常规开始按钮传入难度编号，自定义入口传入当前配置。`enableEdgeToEdge()` 让场景可以铺到屏幕边缘，页面和 HUD 用安全区内边距给系统栏预留空间。

工程使用 [Gradle 8.9][wrapper]、[AGP 8.7.3、Kotlin 2.0.21 和 Compose BOM][versions]。`:app` 的 `compileSdk` 和 `targetSdk` 都是 35，最低支持 API 30，Java 与 Kotlin 的目标字节码版本为 17。

## 3. 迁移每个逻辑步与玩法规则

### 3.1 模板方法和界面状态

Java 的 `GameTemplate.action()` 将定时调度和 Swing 的 `repaint()` 放在同一段代码里。Android 的 `GameTemplate.step()` 负责依次调用游戏步骤，`AircraftWarEngine` 实现这些步骤，`GameScreen` 用 `LaunchedEffect(engine)` 负责调度。每轮调用 `tickFrame()` 后延时 `40 ms`。游戏计时以每秒约 25 步换算，实际频率还取决于每轮用时与主线程调度。

`step()` 沿用 Java 版的业务顺序。

1. 给炸弹和冻结道具注册观察者，检查敌机与首领生成。
2. 更新火力和冻结计时，按射击周期发射子弹，移动双方子弹。
3. 根据首领是否存活切换背景乐，移动敌机与掉落道具。
4. 检查双方子弹命中、机身碰撞与补给拾取。
5. 清理失效对象，判定英雄机生命是否归零。

Java 原先在结束判定前请求重绘。Android 由 `tickFrame()` 在逻辑步完成后构建 `GameUiState`，其中包含分数、生命、实体位置、首领血量比例和战斗特效。`GameScreen` 将快照写入 Compose 状态，`Canvas` 和 HUD 读取该状态。触控调用引擎的移动接口，绘制代码只读取位置，因此换分辨率时可以沿用同一套碰撞和计分规则。

```mermaid
flowchart LR
    A["拖动手势"] --> B["屏幕位移换算为游戏位移"]
    B --> C["AircraftWarEngine"]
    T["GameScreen 协程"] --> C
    C --> S["GameUiState"]
    S --> U["Canvas 场景与 HUD"]
    C --> E["AudioEventListener"]
    E --> F["背景乐与短音效"]
```

### 3.2 飞行物、工厂与难度

- **飞行物。** Java 的 `AbstractFlyingObject` 从 `ImageManager` 获得图片和宽高。Android 让模型持有 `SpriteType`，由引擎注入 `spriteSizeProvider` 提供 `SpriteSize`。碰撞继续判定两个轴对齐矩形是否重叠，飞机在纵轴使用较短的判定范围。`vanish()` 先将对象标记为失效，清理由同一逻辑步的 `postProcessAction()` 统一完成。
- **英雄机。** Java 通过 `HeroAircraft.getInstance()` 取单例，初始生命为 500。Android 改用 `object HeroAircraft`，普通对局默认 1000 生命。引擎在开局调用 `reset()`，重置生命、位置、火力持续时间和射击策略，使重开能从一局新状态开始。
- **敌机。** 每次计数达到刷新周期后，引擎按普通、精英、精英 Plus、精英 Pro 的累计概率选择工厂。首领通过单独的分数阈值与存活检查生成。Java 检查分数是不是阈值的非零倍数，Android 用 `score >= nextBossScore` 并在生成后推进阈值，跨过触发分数时仍能出现首领。
- **工厂。** `EnemyFactory.createAircraft()` 接收浮点位置和速度，返回 `Enemy`。`PropSimpleFactory` 用 `when` 根据内部编号构造道具，返回 `Prop?`。Java 和 Android 的炸弹、普通火力编号互换，随机掉落仍在 1–5 中抽取。
- **射击。** Java 的 `Stratege` 对应 Kotlin `ShootStrategy`。无射击、单发、双发、扇形和环形策略分别生成 0、1、2、3、20 发子弹。引擎定时调用飞机的 `shoot()`，飞机再委托当前策略。普通火力道具切换到扇形，强化火力道具切换到环形；计时 250 个逻辑步后恢复单发，约 10 秒。
- **命中与计分。** Android 中敌方子弹命中玩家会扣血并消耗子弹，玩家子弹命中第一个有效目标后消耗。机身相撞独立于子弹循环判定。Java 归档中的击落分数统一加 10；Android 中击落普通敌机加 10、击落首领加 50，并为首领生成三份补给。

五套预设的初始周期与敌机概率沿用 Java 的 `difficulty-config`。表中周期以逻辑步计，秒数为乘以 40 ms 后的初始值。

| 预设 | 敌机上限参数 | 普通 / 精英 / 精英 Plus / 精英 Pro | 初始射击 / 刷新周期 | 首领 |
| --- | ---: | --- | --- | --- |
| LV.1 简单 | 3 | 70% / 15% / 10% / 5% | 20 / 20，约 0.80 秒 | 关闭 |
| LV.2 普通 | 5 | 60% / 20% / 15% / 5% | 15 / 15，约 0.60 秒 | 每 200 分推进一次门槛，生命固定 |
| LV.3 困难 | 5 | 50% / 25% / 15% / 10% | 13 / 13，约 0.52 秒 | 每 150 分推进一次门槛，后续首领生命增加 |
| LV.4 专家 | 6 | 50% / 25% / 15% / 10% | 12 / 12，约 0.48 秒 | 每 150 分推进一次门槛，后续首领生命增加 |
| LV.5 炼狱 | 6 | 40% / 20% / 20% / 20% | 10 / 10，约 0.40 秒 | 每 150 分推进一次门槛，后续首领生命增加 |

Android 用浮点数累计敌机速度和精英血量增量。普通档逐步加快刷新并增强敌机，困难到炼狱也会缩短射击周期。普通对局生成非首领敌机时按在场敌机列表大小检查上限，首领按自己的条件生成；自定义对局的「普通敌机上限」只统计非首领敌机。

### 3.3 道具、观察者和冻结

Java 版 `prop_bomb`、`prop_freeze` 拾取后通知 `propobserver`，观察者直接操作 `Game` 公开的敌机、子弹列表及分数。Android 版保留观察者模式。道具调用 `PropObserver.onBomb()` 或 `onFreeze()`，`DefaultPropObserver` 再通过 `GameContextActions` 转发。引擎负责修改自己的列表与计分。

| 道具 | Android 实际效果 |
| --- | --- |
| `PropBlood` | 恢复 200 生命，最多恢复到本局初始生命上限。 |
| `PropBullet` / `PropBulletPlus` | 暂时切换为扇形 / 环形射击。 |
| `PropBomb` | 清除在场敌方子弹，对精英 Plus 造成 20 点伤害，击毁其他可受炸弹影响的敌机；首领不受影响。炸弹产生的补给先放进缓冲列表，拾取遍历结束后统一加入。 |
| `PropFreeze` | 给当前敌方子弹设置 125 步计时，约 5 秒。普通敌机使用极长计时，精英与精英 Pro 分别冻结约 4 秒、3 秒，精英 Plus 约 5 秒内半速，首领不受影响。 |

Java 的冻结计时会将速度字段写成零或半速，再尝试恢复。当前 Android 版将 `freezeTime` 与速度分离。`forward()` 只按冻结状态修改本步位移，时间归零就使用原速度与方向。敌方子弹随后按原有边界规则失效并清理，画面中的淡蓝染色也随冻结结束消失。

## 4. 把 Swing 绘制和鼠标输入迁到 Compose

### 4.1 保留游戏坐标，适配不同屏幕

Java 版窗口尺寸固定为 `512 × 768`，`HeroController.mouseDragged()` 直接使用鼠标的绝对坐标。Android 同样在 `512 × 768` 的逻辑空间里模拟，再根据实际画布大小转换。横、纵轴分别计算比例，因此游戏场景会填满不同长宽比的竖屏。

```text
渲染比例 scaleX = 画布宽 / 512
渲染比例 scaleY = 画布高 / 768

精灵屏幕中心 = (逻辑 x × scaleX, 逻辑 y × scaleY)
精灵左上角   = 屏幕中心 - 缩放后图片尺寸 / 2

触控逻辑位移 = (拖动像素 Δx / scaleX, 拖动像素 Δy / scaleY)
```

触控把位移叠加到英雄机当前坐标，因此从场景中任意可拖动位置开始拖拽，战机都会相对移动。模型用 `coerceIn()` 将英雄机中心限制在离四边至少 24 个逻辑单位处。暂停或结算时，引擎拒绝移动。

### 4.2 图片、背景与图层

核对归档后，Android 的 18 张场景及精灵位图和 6 个 WAV 音频与相应 Java 素材逐字节一致。图片移入 [res/drawable][drawable]，音频移入 [res/raw][raw]。资源命名按 Android 习惯调整，例如 `elitePlus.png`、`elitePro.png`、`prop_bulletPlus.png` 改为小写加下划线。启动图标由 Android 单独定义。

`SpriteAssetCache` 用 `BitmapFactory.decodeResource()` 读取资源，设置 `inScaled = false` 保留素材原始尺寸，再转成 Compose `ImageBitmap`。`sceneBackground()` 让首页预览和对局共用同一套难度到地图的映射。对局把两张同样的背景上下拼接，逻辑步推进纵向偏移，滚满一屏后从头循环。绘制顺序为背景、敌方子弹、己方子弹、敌机、道具、英雄机及战斗特效。对局使用素材原色，冻结中的敌机和子弹额外染成淡蓝色。

### 4.3 首页、透明 HUD 和战斗反馈

菜单界面用 Compose Material 3 组件重建。首页选择难度时用 `Crossfade` 淡入对应彩色地图，战机预览随动画轻微浮动。按钮、输入框和难度选项沿用统一的黑白配色。实战信息采用透明布局，左上显示分数，右上显示难度或模式，左下显示玩家生命，右下放音频和暂停图标。

首领存活时，HUD 读取 `hp / maxHp`，在顶部居中绘制首领名、细长红色生命条和浅色伤害尾迹。红条先响应扣血，尾迹随后退去。战斗反馈由引擎在碰撞阶段产生 `RenderCombatEffect`，记录事件坐标、类型和经历的逻辑步数。画布在精灵之上绘制短暂火花和爆炸，首领击毁使用更大的粒子范围。暂停时特效随场景停止，结算后剩余特效可播完淡出。

## 5. 替换桌面音频并接入生命周期

Java 版的 `musicPlayerThread` 通过 `AudioInputStream` 和 `SourceDataLine` 循环读取、播放 WAV，`musicThreadManager` 持有背景乐线程并按需创建短音效线程。Android 按播放用途拆分为三层。

| Android 类 | 实现 |
| --- | --- |
| `MusicPlayerManager` | 用两个可按需创建的 `MediaPlayer` 实例播放普通和首领 BGM。记录当前曲目模式，以便暂停后继续，离开对局时停止当前模式并将进度归零。 |
| `SoundPoolManager` | 用 `SoundPool` 预加载命中、炸弹爆炸、补给和游戏结束四段短音效，允许多个音效同时播放。 |
| `GameAudioCoordinator` | 实现 `AudioEventListener`。引擎发出开始主音乐、开始首领音乐、命中等事件，协调器分发给播放管理器。音频开关同时控制背景乐和短音效。 |

引擎按「是否有存活的首领」发出 BGM 切换事件。`GameScreen` 用 `DisposableEffect` 注册生命周期观察者。Activity 进入 `ON_PAUSE` 时暂停游戏与 BGM；进入 `ON_RESUME` 时，仅在玩家没有手动暂停且本局未结束的情况下恢复。手动暂停和返回键也能暂停；离开游戏页时移除观察者、停止 BGM，`LaunchedEffect` 随页面退出取消；`MainActivity.onDestroy()` 负责释放播放器、音效池和数据库连接。

## 6. 从成绩文本文件迁到 SQLite

Java 版在 `Game.checkResultAction()` 中自动保存成绩。`GradeDaoImpl` 按难度读入 `grade_<difficulty>`，把 `ID`、`Grade`、`Time` 放进 `Map`，按分数降序排完后写回文件，并把列表交给 `gradesList` 显示。其中字符串 `ID` 是玩家名。

Android 的结算界面提供「保存并查看排行」「再玩一次」和「返回首页」。点击保存时，`MainActivity` 生成时间字符串，调用 `GradeDao.addGrade()` 后跳转到对应难度的排行页。空白代号使用 `Player`。存储细节由 DAO 实现负责。

- `RankDbHelper` 用 `SQLiteOpenHelper` 建立应用沙箱内的 `databases/rank.db`，表名为 `rank`。
- `GradeRecord` 将列映射为 `id`、`name`、`score`、`difficulty`、`time`。`_id` 是 SQLite 自增主键。同名多局仍各占一行，删除按主键进行。
- `getAllGrades(filter)` 使用 `difficulty = ?` 筛选，有筛选参数时只查对应难度。全部和单独难度视图均按 `score DESC` 查询，界面按查询结果顺序计算名次。
- `RankScreen` 在切换难度时查询对应成绩，添加、单条删除或确认清空后刷新当前结果。游戏结束的保存入口与排行页的手动添加都使用同一个 DAO。

```text
结算确认保存 → MainActivity 生成时间 → GradeDaoSqliteImpl 插入 SQLite
             → AppScreen.Rank(难度) → RankScreen 查询并显示
```

旧 `grade_1` 到 `grade_5` 文件可以作为后续导入的数据源。要保留原有成绩，需要另写导入流程，从文件名取得难度并逐行写入 `rank.db`。

## 7. Android 新增的自定义对局

自定义页复用五档预设作为起点。用户可以设置初始生命 200–2000、普通敌机上限 1–12、刷新间隔 0.24–1.60 秒、是否启用首领，以及首领分数间隔 50–600。滑杆把刷新间隔显示成秒，模型内部保存逻辑步数。

`CustomGameScreen` 每次修改产生一份 `CustomGameConfig`。返回首页或点开始时，`MainActivity` 通过 `CustomGameConfigStore` 写入 `SharedPreferences`，重新启动 Activity 时加载上次保存的配置。`toDifficultyConfig()` 保留所选预设的敌机概率、射击周期等参数，并覆盖敌机上限、刷新周期和首领规则。对局初始化应用自定义生命，刷新周期固定为设定值。对局画面通过预设获取地图，同时在右上标为「自定义」。保存成绩以 `difficulty = 6` 归档，因此排行页可筛选「自定义」记录。

[开题任务书][proposal]中的账号登录和云存档仍是方案设计。实验 5 实现了双人联机与云排行榜。独立 Java 服务端使用 `ServerSocket` 匹配、同步分数和裁决胜负，使用 `HttpServer` 与服务端 SQLite 接收成绩并返回云榜。Android 端的本地成绩仍走 `SQLiteOpenHelper`，道具事件通过观察者接口回调。启动方式和联调步骤见 [README](README.md)。

## 8. 运行和验收路径

使用 Android Studio 打开工程，完成 Gradle Sync 后选择 API 30 或以上的模拟器或真机运行。也可以在已配置 Android SDK 的环境下打包。

```sh
./gradlew :app:assembleDebug
```

| 检查项 | 操作与预期 |
| --- | --- |
| 原有玩法 | 分别进入简单档和普通档，观察不同地图和刷新节奏。拖拽移动，验证自动射击、命中和计分；普通档达到首领门槛时检查首领血条和 BGM。 |
| 手势与生命周期 | 从战机附近和画面其他位置拖动，检查相对移动和边界。切到后台再返回，检查恢复；手动暂停后切换前后台，检查本局仍暂停。 |
| 道具、冻结与特效 | 在有敌方弹幕时拾取冻结道具，检查在场子弹停住、染色、解冻后继续飞行并出界消失。验证命中火花、击毁爆炸和结算后的尾部特效。 |
| 结算与成绩 | 保存一局成绩，核对难度、分数与时间，重启应用后再次打开排行。可用同名的两局成绩检查按主键单条删除。 |
| 自定义对局 | 修改初始生命、刷新间隔与首领开关，返回首页后重启应用，重新打开配置页核对回读。开局核对 HUD 生命值与实际刷新节奏，保存后打开自定义筛选。 |

[activity]: app/src/main/java/edu/hitsz/aircraftwar/MainActivity.kt
[manifest]: app/src/main/AndroidManifest.xml
[app-build]: app/build.gradle.kts
[wrapper]: gradle/wrapper/gradle-wrapper.properties
[versions]: gradle/libs.versions.toml
[home]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/HomeScreen.kt
[game-screen]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/GameScreen.kt
[artwork]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/GameArtwork.kt
[hud]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/GameHud.kt
[effects]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/CombatEffects.kt
[rank]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/RankScreen.kt
[custom-screen]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/CustomGameScreen.kt
[online]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/OnlineScreens.kt
[battle]: app/src/main/java/edu/hitsz/aircraftwar/network/BattleClient.kt
[cloud]: app/src/main/java/edu/hitsz/aircraftwar/network/CloudRankClient.kt
[server]: server/
[theme]: app/src/main/java/edu/hitsz/aircraftwar/ui/theme/Theme.kt
[controls]: app/src/main/java/edu/hitsz/aircraftwar/ui/screen/MonoControls.kt
[config]: app/src/main/java/edu/hitsz/aircraftwar/model/GameConfig.kt
[custom-model]: app/src/main/java/edu/hitsz/aircraftwar/model/CustomGameConfig.kt
[flying]: app/src/main/java/edu/hitsz/aircraftwar/model/FlyingObject.kt
[engine]: app/src/main/java/edu/hitsz/aircraftwar/game/engine/GameEngine.kt
[strategy]: app/src/main/java/edu/hitsz/aircraftwar/game/strategy/ShootStrategy.kt
[factories]: app/src/main/java/edu/hitsz/aircraftwar/game/factory/GameFactories.kt
[observer]: app/src/main/java/edu/hitsz/aircraftwar/game/observer/PropObserver.kt
[audio]: app/src/main/java/edu/hitsz/aircraftwar/audio/AudioManagers.kt
[record]: app/src/main/java/edu/hitsz/aircraftwar/data/model/GradeRecord.kt
[dao]: app/src/main/java/edu/hitsz/aircraftwar/data/dao/GradeDao.kt
[sqlite]: app/src/main/java/edu/hitsz/aircraftwar/data/dao/GradeDaoSqliteImpl.kt
[database]: app/src/main/java/edu/hitsz/aircraftwar/data/db/RankDbHelper.kt
[custom-store]: app/src/main/java/edu/hitsz/aircraftwar/data/CustomGameConfigStore.kt
[drawable]: app/src/main/res/drawable/
[raw]: app/src/main/res/raw/
[proposal]: 开题任务书.md
