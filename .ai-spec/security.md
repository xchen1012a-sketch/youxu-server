# 服务端安全

- 敏感配置由运行环境注入。排查只核对键名、是否设置及脱敏结果，不读取或转贴真实密钥。核查[忽略配置](../.gitignore)，排除个人配置、密码、日志和构建产物。
- [本地启动脚本](../scripts/dev.sh)仅用于本地回环地址。调试开关和模拟能力不得随配置进入其他环境。变更配置绑定时核对实际生效的环境和缺失配置时的行为。
- 服务端负责输入校验和访问控制。检查新增入口和直接调用路径是否经过同等保护，不能依赖客户端隐藏、禁用或传入值作为授权依据。
- 数据查询使用参数绑定；无法绑定的动态标识符先按允许集合校验。异常响应和日志排除凭证、连接串、完整请求头以及未脱敏的敏感数据。保留必要定位信息。

## 身份与数据范围

- 沿[令牌过滤器](../youxu-framework/youxu-spring-boot-starter-security/src/main/java/com/youxu/framework/security/core/filter/TokenAuthenticationFilter.java)、[租户校验](../youxu-framework/youxu-spring-boot-starter-biz-tenant/src/main/java/com/youxu/framework/tenant/core/security/TenantSecurityWebFilter.java)、[访问租户切换](../youxu-framework/youxu-spring-boot-starter-biz-tenant/src/main/java/com/youxu/framework/tenant/core/web/TenantVisitContextInterceptor.java)核对授权。认证和个人资料有访问租户例外，按 [tenant 配置](../youxu-server/src/main/resources/application.yaml)核实；忽略切换不等于匿名。
- 本人消息的查询和读状态更新同时约束用户及用户类型，保留租户隔离。公告批量投递若放宽部门数据范围，不得顺带扩大租户范围。区分上传权限和文件下载可见性；默认公开链接不承载私密附件。
