# 服务端测试

行为变更附可复现的回归测试。先用失败断言证明原行为不满足目标，排除编译、环境和夹具错误，再实施并重跑。通过公开入口验证结果，勿用被测实现计算预期值。

- 模块测试按 Maven 的 `src/test/java` 布局放置，包路径与目标代码对应。选择模块已有测试依赖；缺少运行条件时明确缺口，不靠空测试代替。
- 纯逻辑覆盖正常、边界和失败输入。接口改动核对实际绑定、序列化和错误响应；持久化改动按影响验证提交、回滚以及重复执行的结果。
- 集成验证隔离数据库和缓存，先确认资源归属。使用可重复创建的夹具，只清理本次创建的数据。外部依赖的替身测试不能证明真实服务联通。
- 按模块核对实际执行数、失败、错误和跳过项。没有执行用例时单列构建结果和替代验证证据。执行方式见[验证要求](verification.md)。

## 选用回归用例

- 登录、租户和消息：按影响选 [认证服务](../youxu-module-system/src/test/java/com/youxu/module/system/service/auth/AdminAuthServiceImplTest.java)、[消息归属](../youxu-module-system/src/test/java/com/youxu/module/system/dal/mysql/notify/NotifyMessageMapperTest.java)和[公告推送](../youxu-module-system/src/test/java/com/youxu/module/system/controller/admin/notice/NoticeControllerTest.java)。关注非本人、重复操作、失效凭据，以及关闭通道时没有补发副作用。
- 偏好与种子：[工作台](../youxu-module-system/src/test/java/com/youxu/module/system/service/user/WorkspacePreferenceServiceTest.java)和[权限字典](../youxu-module-system/src/test/java/com/youxu/module/system/dal/mysql/dict/PermissionDictSeedTest.java)只证明各自夹具覆盖的行为；H2 局部 SQL 不验证整库建库、MySQL 方言或现场升级。
- [代码生成](../youxu-module-infra/src/test/java/com/youxu/module/infra/service/codegen/inner/CodegenEngineTest.java)用真实渲染结果检查目标组件与导入。按受影响模板覆盖单表、子表、日期和有无字典分支，字符串断言不代替消费端编译。
