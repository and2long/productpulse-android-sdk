# ProductPulse SDK · Android

Android library，API 23+，JDK 17，AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9。使用系统 HttpURLConnection，无运行时第三方依赖。

匿名 ID 保存在名为 `productpulse` 的 SharedPreferences 中，固定 Key 为 `activeReporter.distinctID`，不包含 Source Key。已有值时复用，没有值时生成 UUID；更换 Source Key 不会更换匿名 ID。

Android Studio 打开本目录。其他项目本地接入时，在宿主 `settings.gradle.kts` 添加：

```kotlin
include(":productpulse")
project(":productpulse").projectDir = file("<本目录绝对路径>/productpulse")
```

宿主模块添加 `implementation(project(":productpulse"))`。预留 Maven 发布坐标 `tech.and2long.productpulse:productpulse-sdk:0.1.0`，当前尚未发布到 Maven 仓库。

```kotlin
import tech.and2long.productpulse.sdk.ProductPulse
import tech.and2long.productpulse.sdk.ProductPulseException

// 初始化 SDK，自动上报一次日活；在 Application.onCreate 主线程中创建并持有实例。
val pulse = ProductPulse(context = applicationContext, sourceKey = "pp_live_your_android_key")

// 手动上报日活；初始化时已自动上报一次，回调在主线程执行。
pulse.reportActive { result ->
    result.onSuccess {
        println("活跃上报成功")
    }.onFailure { error ->
        if (error is ProductPulseException) {
            println("活跃上报失败：HTTP ${error.status}，${error.code}，${error.message}")
        } else {
            println("活跃上报失败：${error.message}")
        }
    }
}

// 提交用户反馈，可附加 App 版本等信息，并处理提交结果。
pulse.submitFeedback("希望支持深色模式", mapOf("App 版本" to "1.0.0")) { result ->
    result.onSuccess {
        println("提交成功")
    }.onFailure { error ->
        if (error is ProductPulseException) {
            println("提交失败：HTTP ${error.status}，${error.code}，${error.message}")
        } else {
            println("提交失败：${error.message}")
        }
    }
}
```

SDK 已解析响应，无需宿主解析 JSON。成功回调没有额外数据；服务端错误包含 HTTP 状态、错误码和错误信息，反馈内容校验失败和其他请求异常统一通过 onFailure 返回，不需要外层 try/catch。回调在主线程执行，实际使用时将 println 替换为界面提示。

初始化已自动上报一次活跃，无需紧接着调用 reportActive；示例中的手动调用仅用于需要额外上报的场景。

初始化直接调用，不添加 try/catch；手动上报和反馈提交通过 Result 回调处理请求结果。

所有公开操作在主线程调用；反馈校验和网络请求在独立工作线程执行，成功或失败均通过主线程回调返回。反馈不合法时不会发送网络请求。非主线程调用仍会触发线程使用错误。请仅在主进程 Application.onCreate 初始化并持有单个实例，默认在初始化时自动上报一次。不监听回到前台、不定时上报，也不自动重试。持续运行跨天时可按需手动调用 reportActive。

初始化接收 context 和 sourceKey，服务地址固定。SDK 使用 context.applicationContext 读写匿名 ID，不持有传入的 Activity，也不注册 ContentProvider。清单自动合并 INTERNET 权限，不申请广告 ID 或后台权限。完整示例见 `examples/AppAnalytics.kt`。

每次网络请求在独立工作线程执行，完成后线程自动退出，宿主无需调用 close 或清理线程池。

执行 `./scripts/lint.sh`，需要 ktlint 1.5.0 或 `KTLINT_JAR` 指向相应独立 JAR；不会执行 Gradle 编译。
