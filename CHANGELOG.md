# 更新记录

## 1.1.0

- 日活上报和用户反馈自动携带 5 个公共参数：`manufacturer`、`brand`、`model`、`os_version`、`app_version`。

## 1.0.0

- 日活日期固定使用 Asia/Shanghai（UTC+8），与后端对齐，不受设备时区影响。
- 严格校验布尔成功标记，异常响应保留 HTTP 状态与错误码。
- 反馈校验、网络及服务端错误统一通过 Result 回调返回。
- 匿名 ID 使用固定存储 Key `activeReporter.distinctID`，不随 Source Key 改变。
- 初始化接收 context 和 sourceKey，固定服务地址，无初始化 Provider。
- Activity 恢复时按统计日期自动上报，成功后以固定 Key 保存请求时间，同日跳过、跨天重报，失败后下次恢复可重试。
- 保留 Java / Kotlin 公开构造函数；重复构造共享应用级自动上报监听，自动请求期间防止重复发送，进程退出后由系统清理，无需手动释放。
- 文本反馈及可选附加信息、统一错误，请求完成后线程自动退出，无需清理线程池。
