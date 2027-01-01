# 小游戏

## 1. 当前范围

一个服务实例对应一个私人楼层，预置 413、417、419 三间四人寝，共 12 个床位，楼长占其中一个。允许空床。楼名和寝室名可改，业务逻辑使用房间 ID、房间顺序和床号。没有公开注册入口。

画面采用 Three.js 正交相机，呈现可旋转的 2.5D 像素风宿舍。浏览器负责绘制和动画，Java 服务只处理规则、存档和联机，不依赖服务器显卡。现阶段保留默认方块人，按账号 ID 从 6 种造型和 4 种肤色中确定外观，名片里有 8 种衣服颜色。捏脸已暂缓。六人间、多楼层和对外部署留待后续讨论。

## 2. 本机启动与入住

使用 PowerShell 7、JDK 17、Maven 和满足 Vite 7 要求的 Node.js 与 npm。以下是给项目主人使用的启动入口。智能体代为执行时，先核对本次授权。

~~~powershell
pwsh.exe -File "$HOME\Desktop\xiaoyouxi\start.ps1"
~~~

1. 首次运行按提示设置楼长密码，要求 8 至 64 个字符，UTF-8 编码最多 72 字节。等服务启动后打开 `http://127.0.0.1:8080/`，默认用户名为 `admin`。脚本只监听本机，按 Ctrl+C 停止。
2. 点右上角皇冠，进入「管理后台」，点空床创建住户，分配用户名、昵称和初始密码。普通住户首次登录或密码被重置后，需要改密并重新登录。停用账号仍保留原床位。
3. 同机体验两个人时，分别用普通窗口和无痕窗口登录。相同浏览器环境下的普通标签页会共享会话。
4. 启动脚本在系统临时目录构建并缓存应用。源码更新后通常会自动重建，必要时给脚本追加 `-Rebuild`。默认存档在 `%LOCALAPPDATA%\xiaoyouxi\xiaoyouxi.db`，可用 `GAME_DATABASE` 指定库文件，用 `GAME_PORT` 指定端口。初始楼名、房间和楼长信息只在建楼时生效，修改 `GAME_ADMIN_PASSWORD` 无法重置已有账号密码。

## 3. 室友怎么玩

1. 点房号切镜头，点地板让人物走过去。左键拖动平移，右键拖动或按住 Shift 拖动旋转，滚轮缩放。「全景」恢复楼层视角。镜头按账号 ID 存在当前浏览器的 `localStorage`，互不影响。
2. 点「坐下」回自己桌前。可选「只坐着」，也可选「工作」或「休闲」，写一句话，选 15、30、60 分钟或自定义时长，再点「开始计时」。工作时人物面向电脑打字，休闲时往后靠。点「睡觉」会爬梯上床。
3. 点朋友名牌，可选「去陪 TA」「占 TA 的座」或「写张便签」。一把椅子只能坐一个人，主人离座后才能借坐，主人回座时借坐者移到旁边。
4. 「聊天与便签」区分全楼、寝室和便签。寝室频道按常住寝室划分，只展示本次入住后的寝室消息。串门不改变频道。便签只有收发双方可见，楼长没有额外阅读权限。
5. 楼长点皇冠可熄灯、下雨、召唤猫咪、发布或撤下广播。点左上角「小游戏」查看「楼层日报」。

## 4. 工位与在线状态

服务端 `GameWorld` 决定谁坐在哪里、何时结束状态。前端先发 `SIT`，成功后打开面板。只有坐在自己工位上才能向 `POST /api/actions` 提交以下请求。

~~~json
{"type":"ACTIVITY","kind":"WORK","text":"赶论文初稿","minutes":45}
~~~

- `kind` 取 `WORK` 或 `LEISURE`。文字去除首尾空白后限 1 至 30 个 Unicode 码点，禁止换行和控制字符。时长为 1 至 480 的整数分钟。
- 全楼都能看见事项和剩余时间。名牌放不下时点开名片看全文。服务端返回 `WorldVO.serverTime` 和可为空的 `PlayerVO.activity`，其中 `endsAt` 与服务器时间均为毫秒时间戳。客户端校准倒计时，服务端每秒检查到期。
- 再点「坐下」可修改或提前结束。打开面板保留原状态，更新后重新计时。到期或收到 `END_ACTIVITY` 时清除事项并保持坐姿。离座、睡觉、串门、换到别人的座位或最后一条连接断开会清除事项。聊天、换色和挥手保留事项。
- 初次自动落座或走到地板上停留约 2 分钟没有游戏动作，角色会自动闲逛，约每 22 秒换个位置。主动坐下后保持坐姿。计时只依据游戏内动作。

## 5. 代码入口

网页标题取自 `web/index.html`，登录页和游戏左上角共用这个标题。楼长在管理后台设置的社区名称单独显示，与项目名相同时省略。

Java 基包为 `src/main/java/com/xiaoyouxi`。后端使用 Spring Boot 4.2.1、Spring AI 2.1.1、MyBatis-Plus 3.5.19、Spring Security、Lombok 和 SQLite。前端使用 Vue 3、TypeScript、Vite 和 Three.js。

| 要改的内容 | 先读这些文件 |
| --- | --- |
| 首次建楼、账号和分床 | `config/Bootstrap.java`、`service/impl/CommunityServiceImpl.java`、`MemberServiceImpl.java`、`web/src/AdminPanel.vue` |
| 登录、权限和会话 | `config/SecurityConfig.java`、`security/SessionGuard.java`、`controller/SessionController.java`、`web/src/App.vue`、`api.ts` |
| 动作、占座与计时 | `game/GameWorld.java`、`domain/dto/ActionDTO.java`、`domain/vo/ActivityVO.java`、`web/src/types.ts`、`Game.vue`、`DeskStatus.vue`、`activity.ts` |
| 场景、相机与人物 | `game/RoomLayout.java`、`web/src/scene/diorama.ts`、`WorldView.vue`、`actors.ts` |
| 消息可见范围 | `service/impl/ChatServiceImpl.java`、`web/src/GameChat.vue` |
| 楼报与配置 | `ai/FloorDigest.java`、`src/main/resources/application.yml`、`schema.sql` |

`domain` 是数据对象的上级包。`entity` 映射数据库记录，`dto` 接收请求，`vo` 定义返回前端的数据。接口放在 `controller`，业务放在 `service` 和 `service/impl`，数据库访问放在 `mapper`。保留 MyBatis-Plus 的 `IService`、`ServiceImpl` 和 Lombok 构造器注入。楼报目前使用 Spring AI 的 `PromptTemplate` 在本地填入公开统计，未调用外部模型。

## 6. 联机与存档

1. 先请求 `GET /api/session` 取得 CSRF 令牌，写请求使用 `X-CSRF-TOKEN` 请求头。`POST /api/login` 使用表单，登录后重新读取会话。`POST /api/password` 修改密码后重新登录。管理接口为 `/api/admin/members` 和 `/api/admin/building`。
2. `/ws` 只发送更新通知。每个客户端收到通知后请求 `GET /api/world`，由服务端按当前身份过滤消息。不要把包含便签的个人快照广播给全楼。
3. SQLite 保存楼名、寝室、账号、床位、衣色和消息。在线连接、动作、工位状态、灯光、天气、猫咪和广播保存在当前进程内，重启后重置。单实例内由 `GameWorld` 同步处理动作和快照，多进程部署前要另行设计状态共享。

## 7. 修改房型时的坐标约定

当前房型为 `DORM_4`。每间宽 12、深 9，走廊深 3。房间起点为 `room.index * 12`，下表的 X 坐标相对于房间起点。服务端床号从 1 起，前端绘制家具的索引从 0 起。

| 床号 | X | 床中心 Z | 椅子 Z |
| --- | --- | --- | --- |
| 1、2 | 2.25、9.75 | 1.67 | 3.12 |
| 3、4 | 2.25、9.75 | 5.86 | 7.31 |

上铺沿 X 轴摆放，枕头朝外墙，床垫接触面高 2.50，椅面高 0.48。移动家具时一起核对 `RoomLayout` 的落点和可走范围、`GameWorld` 的串门和闲逛位置、`diorama.ts` 的模型、`WorldView.vue` 的梯子路径与坐姿判定，以及 `actors.ts` 的姿势。以后增加六人间还要检查分床校验、管理页面和现有存档兼容性。

## 8. 开发与验证

1. 按用户全局协作约定，先读相关源码。多模块联动、公共接口或存档结构变更，先说明方案、范围与验收条件，确认后执行。Java 源码修改、Java 或 Maven 命令、构建、测试、启动和配置修改均以当次授权为准。保留现有版本号。
2. 授权验证时使用系统临时目录内的项目副本、独立端口和全新 `GAME_DATABASE`。在副本的 `web` 下依次执行 `npm ci`、`npm run build`，再到副本根目录执行 `mvn -B -ntp -DskipTests package`。Maven 会把 `web/dist` 打入 JAR。此命令跳过 Java 测试，打包成功只说明构建通过。
3. 按改动范围选验收项。工位改动用两个独立会话检查文字同步、动作、提前结束、离座清除和实际等满 1 分钟后仍坐着。房型改动检查四个位置、上下梯、跨房移动、旋转遮挡和窄屏操作。修改账号或消息时检查换寝后的历史边界及第三人看不到便签。
4. 只停止本次启动的进程，按全局约定把本次废弃的临时文件移入指定垃圾桶。保留用户存档，不把密码、数据库、日志、依赖目录或构建产物放入源码目录。远程同步和部署按用户明确要求执行。
