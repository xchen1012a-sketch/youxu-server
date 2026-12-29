# 服务端架构

## 模块与依赖

- [聚合 POM](../pom.xml)定义模块、Java 基线和构建插件；公共依赖版本由[依赖管理模块](../youxu-dependencies/pom.xml)集中维护。新增依赖在使用模块声明，检查传递依赖和版本冲突。
- [启动模块](../youxu-server/pom.xml)负责启动与装配。[框架模块](../youxu-framework/pom.xml)承载可独立复用的基础能力，不反向依赖启动模块或具体应用实现。
- 模块间使用明确的公开接口和 Maven 依赖，不按文件路径引用其他模块、另一仓源码或本机 JAR。改动模块边界时核查上游、下游及启动装配。
- 新模块核对[启动类扫描范围](../youxu-server/src/main/java/com/youxu/server/YouxuServerApplication.java)、聚合关系和启动模块的实际依赖。框架自动装配与业务组件扫描分开核实，不能只看编译结果。

## 接口契约

- 管理端 HTTP 以[系统控制器](../youxu-module-system/src/main/java/com/youxu/module/system/controller/admin)、[基础设施控制器](../youxu-module-infra/src/main/java/com/youxu/module/infra/controller/admin)、请求与响应 VO、校验和实际绑定为准。路径还要看 [Web 前缀装配](../youxu-framework/youxu-spring-boot-starter-web/src/main/java/com/youxu/framework/web/config/YouxuWebAutoConfiguration.java)。派生文档和客户端类型不反向定义接口。
- 普通响应核对 [CommonResult](../youxu-framework/youxu-common/src/main/java/com/youxu/framework/common/pojo/CommonResult.java)、[全局异常](../youxu-framework/youxu-spring-boot-starter-web/src/main/java/com/youxu/framework/web/core/handler/GlobalExceptionHandler.java)与 [Jackson](../youxu-framework/youxu-spring-boot-starter-web/src/main/java/com/youxu/framework/jackson/config/YouxuJacksonAutoConfiguration.java)。区分 HTTP 状态、业务码和合法空结果。文件流、验证码、推送握手按各自实际返回处理。
- 变更 `/admin-api` 时按[契约先行](principles.md#契约先行)和[组合边界](principles.md#组合边界)核对选中且受影响的客户端：`youxu-admin:apps/web-antd/src/api` 与 `youxu-uniapp:src/api` 是各自的消费入口。检查调用方与回归用例，标出已核实的版本或工作区、受影响端及未核实部分。接口共用不要求页面、轮询和重试策略相同。

| 改动 | 先追踪的定义 | 还要核对 |
| --- | --- | --- |
| 账号、个人资料、工作台 | [认证](../youxu-module-system/src/main/java/com/youxu/module/system/controller/admin/auth/AuthController.java)、[个人资料](../youxu-module-system/src/main/java/com/youxu/module/system/controller/admin/user/UserProfileController.java)、[偏好映射](../youxu-module-system/src/main/java/com/youxu/module/system/dal/mysql/user/WorkspacePreferenceMapper.java) | 身份来自服务端上下文。区分登录租户和访问租户；偏好区分未提交字段、显式清空和首次无记录 |
| 公告、站内信、通道 | [公告服务](../youxu-module-system/src/main/java/com/youxu/module/system/service/notice/NoticeServiceImpl.java)、[本人消息](../youxu-module-system/src/main/java/com/youxu/module/system/dal/mysql/notify/NotifyMessageMapper.java)、[通道配置](../youxu-module-infra/src/main/java/com/youxu/module/infra/controller/admin/sse/SseController.java) | 保存投递、手动补发、撤回与实时信号分开；配置和[推送入口](../youxu-module-system/src/main/java/com/youxu/module/system/controller/admin/notice/NoticeController.java)依据实际发送器可用性，通道不可用时拒绝手动推送，不触发补发 |
| 生成代码 | [类型枚举](../youxu-module-infra/src/main/java/com/youxu/module/infra/enums/codegen/CodegenFrontTypeEnum.java)、[引擎](../youxu-module-infra/src/main/java/com/youxu/module/infra/service/codegen/inner/CodegenEngine.java)、[模板](../youxu-module-infra/src/main/resources/codegen) | 按改动覆盖对应模板的本仓渲染测试，选中的 Web 和移动端分别做消费验证。移动输出按归档内 `src/` 映射到移动仓，不能把归档顶层目录当 Git 仓名；组件需匹配该仓 `src/easycom.json` 的 `yx-*` 约定 |

## 数据库与迁移

- [全量脚本](../sql/youxu.sql)是新实例从无库到可开发的单一入口，包含建库、选库、建表、基础数据。按[运行说明](../README.md#快速启动)以遇错即停的方式执行。不得预建同名库、删库重建或把增量脚本当首次安装的后续步骤。
- 已有库只按实际缺项选用[升级脚本](../sql/upgrades)。改表或种子时同步核对全量结果、对应增量、Mapper 和实际消费端，写清前置版本、执行顺序、重复执行语义和恢复办法。保留已有自定义数据；新增脚本不等于获准执行。
- 调整菜单、字典或生成类型时核对权限码、组件路径、启停状态、键值类型和可选项；不能只检查表是否存在。
