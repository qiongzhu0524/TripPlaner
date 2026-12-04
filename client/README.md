# TripPlaner 桌面客户端

独立的 Kotlin / Compose Multiplatform 工程，和 FastAPI 后端、Vue 网页共用仓库，独立构建。可输入目的地、日期和天数，由本地 FastAPI 生成真实行程，也可离线打开成都三日样例。两种行程都能按天查看、改时间、移除活动及撤销最近一次修改。改动只保存在本次窗口会话中。

## 运行和验证

使用 JDK 17 或 21，把 `JAVA_HOME` 指向所用 JDK。不必安装全局 Gradle。以下命令从 `client/` 运行：

```bash
./gradlew :desktopApp:run
./gradlew :shared:jvmTest :desktopApp:assemble
```

### 联调真实生成

游客规划默认关闭，也不需要启动 PostgreSQL。确认仓库根目录的 `.env` 配置好模型和高德密钥后，从仓库根目录启动只监听本机的后端：

```bash
podman build -t tripplaner-guest ./backend
podman run --rm --env-file .env -e GUEST_PLANNING_ENABLED=true \
  -p 127.0.0.1:8000:8000 tripplaner-guest
```

桌面端默认请求 `http://127.0.0.1:8000`，可用 `TRIPPLANER_API_URL` 指定其他本地测试地址。未启用后端时，「查看样例」仍可使用。游客接口不应开放到公网；它没有身份验证，也不读取或写入用户画像和记忆。

### 桌面环境和打包

Linux / WSL 运行桌面窗口需要一套可用的图形会话（例如 WSLg）、JDK 所需的桌面系统库和中文字体。窗口启动报 `libX11.so.6` 缺失时，应检查系统运行环境，而不是重新下载 Gradle 依赖。

原生 Windows（PowerShell）：

```powershell
.\gradlew.bat :desktopApp:run
.\gradlew.bat :shared:jvmTest :desktopApp:assemble
.\gradlew.bat :desktopApp:packageMsi
```

最后一条在 Windows 上执行，初次打包会下载 WiX 3。MSI 输出在 `desktopApp/build/compose/binaries/main/msi/`；只想验证免安装的应用镜像，可以用 `:desktopApp:createDistributable`。

## 代码边界

- `shared/src/commonMain`：`planning/` 管表单、生成状态、HTTP 和数据映射；`itinerary/` 管行程数据、编辑规则和编辑器。
- `shared/src/commonTest`：验证局部修改、时间校验及被移除活动的交通段不会继续显示。
- `shared/src/jvmTest`：验证请求映射、生成失败后重试，以及编辑操作与状态连通。
- `desktopApp`：原生窗口入口、运行和打包配置。不在这里实现旅行规划规则。

版本集中在 `gradle/libs.versions.toml`，Gradle 版本由 Wrapper 固定。客户端不持有地图或模型服务密钥。账号、持久保存和 Android 模块尚未接入。
