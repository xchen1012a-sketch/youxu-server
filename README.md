# 有序 Youxu 服务端

独立 Maven 多模块工程。使用 JDK 17、Maven 3.9、MySQL 8 和 Redis。命令从本仓库根目录执行，先用 `mvn -v` 确认 Java 版本。

## 本地运行

仅首次向新建的空库导入 `sql/youxu.sql`。已有数据时请跳过，这不是升级脚本。

```sh
mysql -h 127.0.0.1 -u root -p -e 'CREATE DATABASE youxu CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;'
mysql -h 127.0.0.1 -u root -p youxu < sql/youxu.sql
```

启动 Redis。在 Bash 或 Zsh 中输入数据库密码，按回车后启动：

```sh
read -rs DB_PASSWORD
export DB_PASSWORD
./scripts/dev.sh
```

可设置 `DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USER`、`REDIS_HOST`、`REDIS_PORT`、`SPRING_DATA_REDIS_DATABASE` 和 `SPRING_DATA_REDIS_PASSWORD`。默认连接本机 MySQL 3306 和 Redis 6379。服务监听 `127.0.0.1:48080`；按 Ctrl+C 停止。`local` 仅限本机，不向外暴露。

## 工程规范

开发和审查从[服务端工程规范索引](.ai-spec/README.md)开始。构建命令、测试范围与交付检查见[验证要求](.ai-spec/verification.md)。

第三方许可见 [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES)。
