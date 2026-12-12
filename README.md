# AircraftWar2026

《飞机大战》从 Java Swing 迁移到 Android，界面使用 Kotlin 和 Jetpack Compose。项目包含单人对局、自定义难度、本地排行榜、双人联机和云排行榜。

## 实验 4 · 本地排行榜

- `RankScreen` 通过 `AndroidView` 嵌入 `ListView`，`RankAdapter` 继承 `BaseAdapter`，使用 `convertView` 复用行。切换难度、添加和删除成绩后，用 `notifyDataSetChanged()` 刷新。
- `GradeDaoSqliteImpl` 通过 `SQLiteOpenHelper` 在应用私有目录保存 `databases/rank.db`。按分数降序查询，首条高亮。删除使用记录主键，因此同名记录可单独删除。
- 验收时可在本地榜添加两条同名不同分成绩，核对排序和高亮，删除其中一条，然后重启应用确认保存结果。

## 实验 5 · 双人对战与云排行榜

### 启动客户端与服务端

使用 Android Studio 运行 `app` 模块，模拟器或真机需为 API 30 或以上。首次配置 Android SDK 后，也可从终端构建客户端。

```sh
./gradlew :app:assembleDebug
```

在本机启动独立 Java 服务端，推荐使用 JDK 17 或以上。默认对战端口为 `8888`，云榜端口为 `8080`，服务端 SQLite 数据保存在 `server/data/rank.db`。

```sh
./gradlew -p server run
```

也可构建独立运行目录，运行时依次传入 TCP 端口、HTTP 端口、数据库路径。

```sh
./gradlew -p server installDist
./server/build/install/aircraftwar-server/bin/aircraftwar-server 8888 8080 server/data/rank.db
```

Windows 可使用 `gradlew.bat` 和生成的 `aircraftwar-server.bat`。在两台 Android 设备上打开「联机大厅」。官方 Android 模拟器连接宿主机时填 `10.0.2.2`，真机填写服务端电脑的局域网 IP。用同一网络进行真机联调时，确保两台设备能访问服务端的 TCP 和 HTTP 端口。

### 双人联机

两位玩家点击「开始双人匹配」后，Java 服务端按加入顺序两两配对，统一以普通难度开局。双方各自操控自己的战机，右上实时显示对方的分数。先阵亡的一方进入等待状态，仍可看到另一方的分数。双方阵亡后，服务端按最终分数判定胜负或平局，并把同一组最终成绩发给两端。对方退出或连接关闭时，客户端提示重新匹配。

对战采用 UTF-8 单行 JSON。客户端发送 `JOIN`、`SCORE`、`DEAD`，服务端发送 `WAIT`、`START`、`UPDATE`、`FINISH`、`CANCELLED`。`BattleClient` 在 IO 协程中读写 Socket，通过 `StateFlow` 交给 Compose 显示。服务端按房间保存双方状态，负责配对、转发和最终结算。

### 云排行榜

可从「联机大厅 → 云排行榜」查看云榜，单人或双人结算时可选择「上传云榜」并确认提交。

| 接口 | 行为 |
| --- | --- |
| `GET /api/ranks` | 按分数降序返回前 20 条，包含姓名、分数、难度和服务器记录时间。 |
| `POST /api/ranks` | 接收 `id`、`name`、`score`、`difficulty`。`id` 为本次提交的 UUID，重试同一提交不会写入重复成绩。 |

云榜由 JDK `HttpServer` 提供，使用独立的 SQLite 数据库。Android 的 `CloudRankClient` 在 IO 协程中发起 HTTP 请求。停止并重新启动服务后，可使用原数据库文件读回此前的云榜成绩。云榜和联机比分使用客户端上报，用于课程局域网联调。

### 验收顺序

1. 先启动服务端，再让客户端 A 开始匹配，确认页面显示等待。让客户端 B 加入，确认两端开局。
2. 双方分别得分，核对对方 HUD 的变化。让 A 先阵亡，核对 A 仍能看到 B 得分；让 B 阵亡，核对双方最终分数及胜负。
3. 从结算上传成绩，在另一端打开云榜检查。重启服务并刷新，确认成绩持久化。
4. 中途退出一端，确认另一端收到取消提示并可重新匹配。

服务端集成测试使用实际 TCP 和 HTTP 连接，并验证 SQLite 重启持久化。

```sh
./gradlew -p server test
```

Java Swing 与 Android 的模块对应关系见[迁移说明](Java到Android迁移说明.md)。
