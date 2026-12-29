# 有序 Youxu 服务端 · youxu-server

JDK 17 / Spring Boot / Maven 多模块。负责建库、认证、权限和共用 API。Web 与 UniApp 都使用 `http://127.0.0.1:48080/admin-api`。

## 接手前先判断

- **AI 入口**：先读 [AGENTS.md](AGENTS.md) 或 [CLAUDE.md](CLAUDE.md)，再按[工程规范索引](.ai-spec/README.md)读必读项。只做文档或静态审查时，不启动服务、不操作数据库。
- **本地联调**：MySQL + Redis → `youxu-server:48080` → Web（`5666`）或 H5（`9000`）。三仓独立，两个前端互不依赖。用不同终端运行各服务，默认只监听回环地址。
- **已有环境**：先核对目录、分支、工作区和端口归属。默认用命令行和接口验证，不启动浏览器。服务已就绪就复用；不确定目标库、凭据来源或操作授权时先确认，不终止其他项目的进程，不重置他人的改动。

## 本地运行

### 1. 获取代码

仅首次检出时，在父目录把 `<SERVER_REPO_URL>` 替换为团队提供的仓库地址。已有代码直接进入仓库根目录，跳过 `clone`。不要把令牌拼进地址。

```sh
git clone "<SERVER_REPO_URL>" youxu-server
cd youxu-server
git status --short --branch
```

需要更新已有检出时，先确认正确的远端和目标分支；工作区干净且获准更新后才执行 `git pull --ff-only`。

以下命令均在 `youxu-server/` 运行。只需要启动后端时，不安装前端依赖。

### 2. 准备环境

需要 Git、JDK 17、Maven 3.9、MySQL 8（含客户端）和 Redis。先执行 `java -version`、`mvn -v`、`mysql --version`；以 Maven 输出的 Java 版本为编译依据。版本来源见 [pom.xml](pom.xml)。

先检查团队提供的本地环境、系统服务或 `docker ps`。有可复用实例时确认它属于当前项目。以下是[本地配置](youxu-server/src/main/resources/application-local.yaml)的默认值，不是每台机器的实际值。

| 变量 | 默认或要求 |
| --- | --- |
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `127.0.0.1` / `3306` / `youxu` |
| `DB_USER` / `DB_PASSWORD` | 默认用户 `root`；密码由运行环境提供。建库账号与运行账号可以不同 |
| `REDIS_HOST` / `REDIS_PORT` | `127.0.0.1` / `6379` |
| `SPRING_DATA_REDIS_DATABASE` / `SPRING_DATA_REDIS_PASSWORD` | 默认库 `0`；启用认证时注入密码 |

没有实例且已确认可创建时，可用 Docker 启动一套本机服务。先通过环境安全设置非空 `MYSQL_ROOT_PASSWORD`；容器会复用命名卷，只对新的空卷做首次初始化。已有同名容器或卷时先核实归属，不删除重建。

```sh
docker run -d --name youxu-mysql -p 127.0.0.1:3306:3306 -e MYSQL_ROOT_PASSWORD -v youxu-mysql-data:/var/lib/mysql mysql:8.0
docker run -d --name youxu-redis -p 127.0.0.1:6379:6379 redis:7-alpine
```

等待 MySQL 就绪，再核对连接和库名。下文示例用默认端口，非默认环境须同时调整命令和进程变量。Redis 使用已配置的认证方式，正常返回 `PONG`；没有本机 CLI 时可在对应容器内执行 `redis-cli ping`。

```sh
mysql -h 127.0.0.1 -P 3306 -u root -p -e "SELECT @@hostname, @@port, VERSION(); SHOW DATABASES LIKE 'youxu';"
redis-cli -h 127.0.0.1 -p 6379 ping
```

### 3. 初始化数据库：二选一

**新库**：确认目标实例、库名和创建授权后，只用有建库权限的账号执行一次 [sql/youxu.sql](sql/youxu.sql)。它创建并选中 `youxu`，建表、写入租户、管理员、角色、菜单、字典和文件配置，包含移动工作台和权限字典。**不预建库，不再执行增量脚本。**

```sh
# Bash、Zsh 或 Windows CMD
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < sql/youxu.sql
```

```powershell
# Windows PowerShell
cmd /c "mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < sql/youxu.sql"
if ($LASTEXITCODE -ne 0) { throw '初始化失败，请核对目标库和首个错误' }
```

自定义库名时同步修改脚本开头的 `CREATE DATABASE`、`USE` 和运行时 `DB_NAME`。同名库会报错停止；不要使用 `--force`。建表不能整份回滚，中途失败先核对已写入内容，不直接重跑或删库。

**已有库**：跳过全量脚本。仅在确认缺项、备份可恢复且获准迁移后，选中目标库，按需执行 [sql/upgrades](sql/upgrades) 中的对应文件，不批量跑目录。

- [移动功能](sql/upgrades/upgrade-mobile.sql)：旧版升级一次，扩展站内信正文、新增工作台偏好表，仅缺少主存储时补本地配置。
- [权限字典](sql/upgrades/upgrade-permission-dicts.sql)：按类型和键值补缺，可串行重复执行，保留已有标签、排序、停用状态和角色授权。执行后重新登录刷新字典。

回退应用可保留上述兼容项；如需回退数据，按备份恢复。以下为只读核对，新库应能查到工作台表，菜单类型 3 项、数据范围 5 项：

```sql
SHOW TABLES LIKE 'system_workspace_preference';
SELECT dict_type, COUNT(*) FROM system_dict_data
WHERE dict_type IN ('system_menu_type','system_data_scope') AND status = 0 AND deleted = 0
GROUP BY dict_type;
```

### 4. 启动服务

在**同一个终端**注入运行账号和密码。下例仅适用于默认实例。已有安全注入时跳过输入步骤；非默认端口用 Bash 的 `export DB_PORT=...` 或 PowerShell 的 `$env:DB_PORT='...'` 等方式设置。不要假设 Spring 会自动读取仓库里的 `.env`。

```bash
# Bash：交互输入密码，不写入命令历史
read -rs -p "DB password: " DB_PASSWORD
export DB_PASSWORD
bash scripts/dev.sh
```

```powershell
# PowerShell：已配置 DB_PASSWORD 时复用
if (-not $env:DB_PASSWORD) {
  $secret = Read-Host 'DB password' -AsSecureString
  $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
}
mvn package
if ($LASTEXITCODE -ne 0) { throw 'Maven 构建失败' }
java -jar youxu-server/target/youxu-server.jar --spring.profiles.active=local --server.address=127.0.0.1
```

[启动脚本](scripts/dev.sh)会先打包再启动。等到日志出现 `Started YouxuServerApplication`，另开终端验证。`local` 含开发调试配置，只允许本机使用；真机联调用专用开发环境，不直接开放本机调试端口。

## 联调验收

先检查租户接口。Bash 用 `curl`，Windows PowerShell 用 `curl.exe`：

```sh
curl -fsS --max-time 10 http://127.0.0.1:48080/admin-api/system/tenant/simple-list
```

HTTP 200 且 JSON 的 `code=0`、`data` 包含目标租户，才继续启动客户端。Web 走 `http://127.0.0.1:5666/admin-api`，移动 H5 默认直连后端，不经过 Web。

**账号联调**：新库默认租户为有序（`1`），管理账号为 `admin`。从团队安全配置取得初始密码，首次登录后按项目要求更换；已有库以实际租户和授权测试账号为准。缺凭据时可先完成匿名检查，明确记录未验证登录。以下路径均相对 `/admin-api`：

1. `POST /system/auth/login`：请求头 `tenant-id`，JSON 字段 `username`、`password`。若启用验证码，走正常验证流程。成功返回访问令牌和刷新令牌。
2. 带同一 `tenant-id` 和 `Authorization: Bearer <accessToken>` 请求 `GET /system/auth/get-permission-info`，核对本人、角色、菜单；`GET /system/dict-data/simple-list` 核对上述两类字典。
3. 用本次测试会话执行 `POST /system/auth/logout`。逐次检查业务码，不把令牌写入终端、文档或仓库。

## 开发定位与排障

| 现象或任务 | 从这里查 |
| --- | --- |
| 服务没启动、连接被拒绝 | 先读首个异常，核对 Maven 的 JDK、MySQL 实例与库名、Redis 端口及认证。端口被占用时先确认是否为已运行的本项目 |
| 登录后缺菜单、按钮或数据范围 | 先看当前租户、账号角色和字典，再查 [系统模块](youxu-module-system/src/main/java/com/youxu/module/system/controller/admin)；不要用全量初始化修旧库 |
| 新增接口或生成代码 | [系统模块](youxu-module-system) / [基础设施](youxu-module-infra) 的 Controller → Service → DAL；同步核对两端 `src/api` 和 SQL。Web 默认生成模板为 [41 标准模板](youxu-module-infra/src/main/resources/codegen/vue3_vben5_antd/general) |
| 头像上传成功但访问失败 | 本地默认存储在服务工作目录的 `.youxu/uploads`，默认域名 `http://localhost:48080`。固定工作目录并持久化；设备使用可达域名。历史绝对地址需保留映射，公开下载链接不用于私密附件 |
| 公告或推送异常 | 启用时同步至本租户启用账号；再次推送只补发，不重置已读；停用或删除时撤回。旧公告按需手动补发。先查 `GET /admin-api/infra/sse/get-config`；未启用通道返回业务码 400，发送成功不代表在线接收 |

## 验证与交付

确认没有服务占用本仓构建产物后，执行 `bash scripts/check.sh` 或 `mvn clean verify`。检查各模块实际执行、失败和跳过数，以及 `youxu-server/target/youxu-server.jar`。涉及初始化时另用隔离 MySQL 8 验证全量脚本，存量升级用可恢复的独立副本；单元测试不代替这两项。

AI 汇报时说明：实际目录和版本、启动或复用的服务、执行的检查及结果、未验证项。接口成功不代表页面已验收。不要回显凭据、令牌或完整请求头。只停止本次启动且确认应停止的进程（前台服务用 Ctrl+C）。

详细门禁见[验证要求](.ai-spec/verification.md)。

## 许可

Copyright (c) 2026 Youxu（有序）。本项目自有代码采用 [MIT License](LICENSE)。第三方代码和资源保留各自的许可，见 [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES) 及组件附带声明。
