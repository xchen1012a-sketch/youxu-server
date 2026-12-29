# 服务端 Git 交付

1. 在本仓核对 `git rev-parse --show-toplevel`、`git status --short` 和 `git diff`。逐个检查未跟踪文件，保留其他任务的工作。
2. 获准提交时按文件选择同一目的的更改。复核 `git diff --cached` 和 `git diff --cached --check`，尤其检查 POM、配置和 SQL 差异。不得夹带编译输出、生成的扁平化 POM 或本机配置。
3. 完成[提交前验证](verification.md#代码质量检查)，说明改动目的、兼容范围、实际测试与未验证项。检查失败先修复，不通过关闭校验或跳过测试制造成功。
4. 独立维护本仓历史。配套交付核对两端目标提交、标签和兼容关系；执行权限见[依据与授权](principles.md#依据与授权)。

## 许可与交付范围

自有代码的许可与署名以本仓 [LICENSE](../LICENSE) 为准。第三方声明单列在 [THIRD_PARTY_NOTICES](../THIRD_PARTY_NOTICES)，保留依赖及资源自带的声明。核对[聚合 POM](../pom.xml)和[依赖 BOM](../youxu-dependencies/pom.xml)的许可元数据。交付数据库脚本须同时检查全量入口和适用的升级文件。本地构建或生成源码包不等于发布。
