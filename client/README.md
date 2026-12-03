# TripPlaner 桌面客户端

独立的 Kotlin / Compose Multiplatform 工程，和 FastAPI 后端、Vue 网页共用仓库，独立构建。当前直接打开一份成都三日样例，可按天查看、修改到达时间、移除活动、撤销最近一次修改。样例不联网，改动只保存在本次窗口会话中。

## 运行和验证

使用 JDK 17 或 21，把 `JAVA_HOME` 指向所用 JDK。不必安装全局 Gradle。以下命令从 `client/` 运行：

```bash
./gradlew :desktopApp:run
./gradlew :shared:jvmTest :desktopApp:assemble
```

Linux / WSL 运行桌面窗口需要一套可用的图形会话（例如 WSLg）、JDK 所需的桌面系统库和中文字体。窗口启动报 `libX11.so.6` 缺失时，应检查系统运行环境，而不是重新下载 Gradle 依赖。

原生 Windows（PowerShell）：

```powershell
.\gradlew.bat :desktopApp:run
.\gradlew.bat :shared:jvmTest :desktopApp:assemble
.\gradlew.bat :desktopApp:packageMsi
```

最后一条在 Windows 上执行，初次打包会下载 WiX 3。MSI 输出在 `desktopApp/build/compose/binaries/main/msi/`；只想验证免安装的应用镜像，可以用 `:desktopApp:createDistributable`。

## 代码边界

- `shared/src/commonMain`：行程数据、活动编辑规则、示例数据和可复用的 Compose 界面。
- `shared/src/commonTest`：验证局部修改、时间校验及被移除活动的交通段不会继续显示。
- `shared/src/jvmTest`：通过 Compose 测试框架点击切换日期、编辑时间和撤销，验证界面与状态连通。
- `desktopApp`：原生窗口入口、运行和打包配置。不在这里实现旅行规划规则。

版本集中在 `gradle/libs.versions.toml`，Gradle 版本由 Wrapper 固定。下一阶段按行程、每天、活动、路段定义结构化接口，再接 FastAPI 实现生成和保存；客户端不持有地图或模型服务密钥。Android 应用模块等桌面交互验证后再建。
