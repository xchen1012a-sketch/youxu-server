# 有序 Youxu · 服务端

## 项目简介

Spring Boot + Maven 多模块脚手架，提供认证、租户、权限、通知、文件和代码生成。
既可单独提供 API，也可对接 Web、UniApp 或两者。编译、测试和启动都不要求前端源码。

## 快速启动

需要 JDK 17、Maven 3.9、MySQL 8（含客户端）和 Redis。已有检出直接进入仓根。

```sh
git clone https://github.com/xchen1012a-sketch/youxu-server.git
cd youxu-server
mvn -v
```

### 准备数据库

先确认目标实例。可复用已有服务；没有时可用 Docker（先安全注入非空 `MYSQL_ROOT_PASSWORD`）：

```sh
docker run -d --name youxu-mysql -p 127.0.0.1:3306:3306 -e MYSQL_ROOT_PASSWORD -v youxu-mysql-data:/var/lib/mysql mysql:8.0
docker run -d --name youxu-redis -p 127.0.0.1:6379:6379 redis:7-alpine
```

**新项目**：确认实例就绪、没有同名库并获准建库后，只执行一次 [sql/youxu.sql](sql/youxu.sql)。
它会建库、建表并写入基础数据。不要预建库、加 `--force` 或再跑升级脚本。

```sh
# Bash / Windows CMD
mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < sql/youxu.sql
```

PowerShell：`cmd /c "mysql -h 127.0.0.1 -P 3306 -u root -p --default-character-set=utf8mb4 < sql/youxu.sql"`。

**已有库**：跳过全量脚本。备份后按缺项选用[权限字典](sql/upgrades/upgrade-permission-dicts.sql)
或[移动功能](sql/upgrades/upgrade-mobile.sql)，在指定库执行。中途失败先查已有数据，不删库重跑。

### 运行

按[本地配置](youxu-server/src/main/resources/application-local.yaml)在启动终端设置环境变量。
默认连接下表实例，已有项目以实际端口为准，不把密码写入仓库。

| 服务 | 变量与默认值 |
| --- | --- |
| MySQL | `DB_HOST=127.0.0.1`、`DB_PORT=3306`、`DB_NAME=youxu`、`DB_USER=root`；注入 `DB_PASSWORD` |
| Redis | `REDIS_HOST=127.0.0.1`、`REDIS_PORT=6379`；按需设置 `SPRING_DATA_REDIS_DATABASE` 和 `SPRING_DATA_REDIS_PASSWORD` |

```bash
# Bash，已注入密码时只运行最后一行
read -rs -p 'DB password: ' DB_PASSWORD
export DB_PASSWORD
bash scripts/dev.sh
```

```powershell
# PowerShell
if (-not $env:DB_PASSWORD) {
  $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'DB password' -AsSecureString)).Password
}
mvn package
if ($LASTEXITCODE -ne 0) { throw '构建失败' }
java -jar youxu-server/target/youxu-server.jar --spring.profiles.active=local --server.address=127.0.0.1
```

### 联调验收

另开终端请求 `GET http://127.0.0.1:48080/admin-api/system/tenant/simple-list`。
应返回 `code=0` 和目标租户。新库默认租户为有序（1），管理员 `admin`，初始凭据从团队安全渠道取得。
以 `/admin-api` 为基址，携带 `tenant-id` 请求 `POST /system/auth/login`，再携带访问令牌核对 `GET /system/auth/get-permission-info`，最后 `POST /system/auth/logout`。
`local` 只供本机调试，不直接对外开放。

## 新项目初始化（AI）

1. 先确认选用端。未指定时建议后端 + Web，确认后再执行；支持仅后端、后端 + UniApp 或三端。未选端不拉取、不配置、不验收。
2. 收集项目名、英文标识、Java 包名、数据库名、服务地址及目标仓库。在独立副本操作，先列出替换范围。
3. 分开处理 Java 包和 Maven 坐标。同步源码与测试目录、导入、Mapper XML、自动装配、配置中的包扫描、SQL 内持久化类名和生成模板。不要全局替换 `youxu`。
4. 更新 [POM](pom.xml)、[应用配置](youxu-server/src/main/resources/application.yaml) 和建库脚本的 `CREATE DATABASE`、`USE`、`DB_NAME`。若改模块或 JAR 名，同步脚本、Dockerfile、CI 及文档。
5. 确认上传目录和公开文件域名；本地默认 `.youxu/uploads`，真机须使用可达地址。保留既有数据映射、许可和第三方声明。
6. 验收新库、启动、认证及选中客户端的接口。Git 初始化、迁移或推送前核对目标和授权，不推回模板仓库。

## 测试与构建

- `bash scripts/check.sh` 或 `mvn clean verify`：运行测试并生成 `youxu-server/target/youxu-server.jar`。先确认旧包未被占用。
- `bash scripts/check-db.sh`：Linux 上用本机 MySQL 8 二进制创建一次性实例，验证初始化和重复执行保护，不连接业务库。
- [GitHub](.github/workflows/ci.yml) / [Gitea](.gitea/workflows/ci.yml)：检查本仓，主分支成功后归档 JAR，不自动部署。

## 开发规范

AI 从 [AGENTS.md](AGENTS.md) 或 [CLAUDE.md](CLAUDE.md) 进入[工程规范](.ai-spec/README.md)。
Copyright (c) 2026 Youxu（有序） · [MIT](LICENSE) · [第三方声明](THIRD_PARTY_NOTICES)
