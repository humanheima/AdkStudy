# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概况

`GallaryStudy` 是一个**学习项目**:一个近乎空白的 Android 应用脚手架,目的是边学边逐步构建一个相册/图库应用。目前 `app/src/main/java/` 下**没有任何业务代码**——只有自动生成的测试桩(`ExampleUnitTest.kt`、`ExampleInstrumentedTest.kt`)。`AndroidManifest.xml` 还未声明任何 Activity。

项目的目标范围、架构与学习路径都记录在 `docs/Gallery知识点全景.md` 中——**实现功能前请先读它**。该文档梳理了完整链路(MediaStore/SAF 数据访问 → Bitmap 解码 + 采样 → LruCache/DiskLruCache 缓存 → RecyclerView 网格 → ViewPager2 大图手势浏览 → 协程/Flow → MVVM),并给出推荐的构建顺序。新增功能时应遵循该文档的分阶段推进,而非直接跳到成品设计。

## 构建与测试命令

标准 Gradle(Kotlin DSL)Android 项目,使用 wrapper:

```bash
./gradlew assembleDebug            # 构建 debug APK
./gradlew installDebug             # 构建并安装到已连接的设备/模拟器
./gradlew test                     # 运行 JVM 单元测试 (app/src/test)
./gradlew testDebugUnitTest        # 仅 debug 变体的单元测试
./gradlew connectedAndroidTest     # 运行插桩测试(需设备/模拟器)
./gradlew lint                     # Android Lint
./gradlew clean
```

运行单个单元测试:

```bash
./gradlew test --tests "com.example.gallarystudy.ExampleUnitTest.addition_isCorrect"
```

运行单个插桩测试:

```bash
./gradlew connectedAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.example.gallarystudy.ExampleInstrumentedTest
```

## 项目约定

- **依赖通过版本目录管理**,位于 `gradle/libs.versions.toml`。在那里增加/升级库,并在 `app/build.gradle.kts` 中用 `libs.*` 引用——不要在构建脚本里硬编码坐标。
- **UI 技术栈是 Views + AppCompat + Material**,而非 Jetpack Compose。文档提到了 Compose 替代方案(`LazyVerticalGrid`、Coil `AsyncImage`);若切换到 Compose,那是一次有意的改动,不是当前基线。
- `namespace` / `applicationId`:`com.example.gallarystudy`。`minSdk 24`,`targetSdk` / `compileSdk 36`,Java 11。
- `release` 构建类型当前**关闭**了优化(R8/minify)。

## 注意事项

- AGP 版本为 `9.2.1`(非常新的工具链)——`compileSdk` 使用了较新的 `release(36) { minorApiLevel = 1 }` DSL。若构建脚本语法看起来陌生,请沿用现有风格,不要回退到旧的 `compileSdk = 36` 写法。
- 权限:目前未申请任何权限。相册功能将需要运行时媒体权限(Android 13+ 的 `READ_MEDIA_IMAGES`、用于免权限选图的 Photo Picker)——见文档第 2 节。
