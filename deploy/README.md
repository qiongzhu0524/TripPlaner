# TripPlaner 后端部署

部署在 Ubuntu 上，以普通用户运行 Podman 和 systemd Quadlet。第一阶段使用游客规划，Windows 客户端经 SSH 隧道访问。该路径无需启动 PostgreSQL。

## 首次配置

1. 确认部署用户能运行 `podman info` 和 `systemctl --user status`。用 `loginctl show-user "$USER" -p Linger` 确认显示 `Linger=yes`，以便用户服务随服务器启动。需要首次启用时，由管理员运行 `loginctl enable-linger <部署用户名>`。
2. 以部署用户克隆仓库，保留 `origin` 指向项目的远端仓库。
3. 创建 `~/.config/tripplaner/backend.env`，只授予部署用户读写权限（`chmod 600`）。参考仓库根目录的 `.env.example`，在服务器填写 `DEFAULT_LLM_PROVIDER`、`LLM_OPENAI__BASE_URL`、`LLM_OPENAI__MODEL`、`LLM_OPENAI__API_KEY` 和 `AMAP__API_KEY`。每行使用 `变量名=值`。Quadlet 会开启游客规划，服务器只在本机回环地址发布端口。

## 发布与回滚

在服务器的仓库根目录操作。PR 合并后，同步部署脚本，再用要发布的完整 Git SHA 更新服务。

```bash
git switch main
git pull --ff-only origin main
./deploy/release.sh <main-中已合并的完整-Git-SHA>
```

脚本取指定提交中的后端文件和 Quadlet 模板构建、启动服务。镜像以提交 SHA 标记，相同 SHA 已有镜像时直接复用。依赖由 `backend/uv.lock` 固定，基础镜像和 uv 镜像由摘要固定。服务器构建需要能访问镜像仓库和锁文件指定的包源。

脚本检查 systemd 服务与 `/health`，新版本启动失败时恢复上次服务配置。手动回退到上一个通过启动检查的版本时，运行以下命令。

```bash
./deploy/release.sh rollback
```

每次切换完成后，`~/.config/tripplaner/release` 的两行分别记录当前版本和上一版本。维护镜像时保留这两个版本。可通过以下命令检查服务和日志。

```bash
systemctl --user status tripplaner.service
journalctl --user -u tripplaner.service -n 50 --no-pager
curl -fsS http://127.0.0.1:8000/health
```

## Windows 验收

在 Windows PowerShell 建立隧道，保持窗口开启。将 `user@your-server` 替换为你的 SSH 登录地址，或使用 Windows 上已配置的 SSH 别名。

```powershell
ssh -N -o ExitOnForwardFailure=yes -L 127.0.0.1:8000:127.0.0.1:8000 user@your-server
```

在另一个 PowerShell 窗口运行 `curl.exe -fsS http://127.0.0.1:8000/health`。看到 `status` 为 `ok` 后打开 TripPlaner。客户端默认使用该地址。如果之前设置过 `TRIPPLANER_API_URL`，请将其指向 `http://127.0.0.1:8000`，再从同一个 PowerShell 窗口启动客户端。

`/health` 检查 API 是否响应。用客户端生成一次真实行程，再确认上游服务调用、行程返回与界面展示。游客规划接口通过 SSH 隧道供自测使用。
