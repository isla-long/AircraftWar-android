# AircraftWar2026 (Android · Kotlin + Jetpack Compose)

基于原 Java Swing《飞机大战》移植至 Android 平台（极简黑白风格），覆盖软件构造实验二至实验四全部核心功能：

- **实验二（游戏核心迁移）**：`512×768` 逻辑坐标系自适应屏幕缩放、触屏拖拽操控英雄机、40ms 协程主循环、模板方法（`GameTemplate`）、策略模式（`Zero` / `Single` / `Double` / `Sector` / `Circle`）、工厂模式（`EnemyFactory` / `PropSimpleFactory`）、单例模式（`HeroAircraft`）、观察者模式（`PropObserver`）。
- **实验三（页面导航与音频管理）**：极简黑白难度选择首页（LV.1～LV.5）、全局音乐开关、低耦合 `MusicPlayerManager`（`MediaPlayer` 管理主 BGM 与 Boss BGM 切换）与 `SoundPoolManager`（`SoundPool` 管理击中/爆炸/补给/结束音效）、Activity 生命周期暂停/恢复同步。
- **实验四（排行榜与 SQLite 持久化）**：基于 `SQLiteOpenHelper`（`RankDbHelper`）与 `GradeDao` / `GradeDaoSqliteImpl` 的本地数据库存储，支持按难度筛选、第一名高亮、新增/删除记录实时刷新。

## 运行方式
使用 Android Studio 打开本工程目录，等待 Gradle Sync 完成后直接在模拟器或真机（API 30+）运行即可。
