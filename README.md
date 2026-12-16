# ProductPulse SDK · Android

Android library，API 23+，JDK 17，AGP 8.7.3 / Kotlin 2.0.21 / Gradle 8.9。使用系统 HttpURLConnection，无运行时第三方依赖。

匿名 ID 保存在名为 `productpulse` 的 SharedPreferences 中，固定 Key 为 `activeReporter.distinctID`，不包含 Source Key。已有值时复用，没有值时生成 UUID；更换 Source Key 不会更换匿名 ID。

Android Studio 打开本目录。通过 JitPack 远程接入时，在宿主 `settings.gradle.kts` 添加 JitPack 仓库：

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

宿主模块添加依赖：

```kotlin
implementation("com.github.and2long:productpulse-android-sdk:v1.1.0")
```

其他项目本地接入时，在宿主 `settings.gradle.kts` 添加：

```kotlin
include(":productpulse")
project(":productpulse").projectDir = file("<本目录绝对路径>/productpulse")
```

宿主模块添加 `implementation(project(":productpulse"))`。

```kotlin
import tech.and2long.productpulse.sdk.ProductPulse
import tech.and2long.productpulse.sdk.ProductPulseException

// 在 Application.onCreate 主线程创建并持有实例，Activity 恢复时按日期上报日活。
val pulse = ProductPulse(context = applicationContext, sourceKey = "pp_live_your_android_key")

// 按需强制上报日活，不受日期去重限制；回调在主线程执行。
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

日常日活由生命周期监听自动处理，无需初始化后紧接着调用 reportActive；示例中的手动调用仅用于需要额外上报的场景。

初始化直接调用，不添加 try/catch；手动上报和反馈提交通过 Result 回调处理请求结果。

所有公开操作在主线程调用；反馈校验和网络请求在独立工作线程执行，成功或失败均通过主线程回调返回。反馈不合法时不会发送网络请求。非主线程调用仍会触发线程使用错误。请仅在主进程 Application.onCreate 初始化。保留公开构造函数：Kotlin 使用 `ProductPulse(context, sourceKey)`，Java 使用 `new ProductPulse(context, sourceKey)`。相同 Source Key 重复构造时，各实例共享应用级自动上报监听与本地记录，不重复注册监听。同一进程固定使用一个 Source Key，传入不同值会报错。

SDK 使用系统 ActivityLifecycleCallbacks，在 Activity 的 onResume（冷启动或回到前台）时检查日活，不新增第三方依赖。页面切换也可能触发检查，但同日成功上报后会跳过。同一实例自动请求期间忽略重复事件。若在已经获得窗口焦点的 Activity 中初始化，也立即检查；使用 Application Context 时应在 Activity 首次恢复前完成初始化。

每个 App 使用一个数据源。成功后将请求发起时间保存到 `productpulse` SharedPreferences 的固定 Key `productpulse.lastActiveReport`，由宿主 App 自动隔离，更换 Source Key 沿用已有时间。日期固定按 `Asia/Shanghai`（UTC+8）比较，不随设备时区变化，与后端一致；已有时间戳无需迁移。同日激活或冷启动跳过，跨天激活重新上报。失败不更新时间，下次恢复时可再次尝试，不定时重试。手动 reportActive 始终发送请求，成功后同样更新时间。

持续活跃跨天不会触发生命周期事件，可按需手动调用 reportActive。请求跨午夜结束时保留请求发起日期，让次日恢复仍可上报。

初始化接收 context 和 sourceKey，服务地址固定。SDK 使用 context.applicationContext 读写匿名 ID，不持有传入的 Activity，也不注册 ContentProvider。清单自动合并 INTERNET 权限，不申请广告 ID 或后台权限。完整示例见 `examples/AppAnalytics.kt`。

每次网络请求在独立工作线程执行，完成后线程自动退出，无需清理线程池。SDK 持有首个实例与自动上报监听至进程退出，后续构造不增加监听，使用者无需调用 close，也无需在 Activity 销毁时取消监听。进程退出后由系统清理；切到后台时保留监听，以便下次恢复时检查日活。SDK 不持有 Activity。

执行 `./scripts/lint.sh`，需要 ktlint 1.5.0 或 `KTLINT_JAR` 指向相应独立 JAR；不会执行 Gradle 编译。
