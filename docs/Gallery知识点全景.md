# Gallery（相册 / 图库）涉及的知识点全景

> 一个看似简单的「相册」应用，其实把 Android 客户端开发的大部分核心能力都串了起来：
> 媒体访问、权限、列表性能、图片加载/解码、缓存、手势缩放、架构与异步。
> 本文按「数据 → 加载 → 展示 → 交互 → 工程」的链路梳理，可作为学习路线图。

---

## 0. 一张图看懂链路

```
存储介质(相册/SD/网络)
   │  ① 媒体数据访问 (MediaStore / SAF / 网络)
   ▼
原始图片字节 (jpg/png/heif/webp...)
   │  ② 解码 + 采样 (BitmapFactory / inSampleSize)
   ▼
Bitmap / Drawable
   │  ③ 缓存 (内存 LruCache + 磁盘 DiskLruCache)
   ▼
列表/网格展示 (RecyclerView + 多级缓存复用)
   │  ④ 交互 (点击大图、双指缩放、滑动切换)
   ▼
图片浏览器 (ViewPager2 + 手势 / 共享元素动画)
```

---

## 1. 媒体数据访问（数据来源）

相册的第一步是「从哪里拿到图片列表」。

- **MediaStore**：系统媒体数据库，查询本地图片/视频
  - `MediaStore.Images.Media.EXTERNAL_CONTENT_URI`
  - 通过 `ContentResolver.query()` + `Cursor` 读取路径、尺寸、拍摄时间、相册名
  - 常用列：`_ID` / `DATA` / `DISPLAY_NAME` / `DATE_TAKEN` / `BUCKET_DISPLAY_NAME`（相册分组）
- **Scoped Storage（分区存储，Android 10+ 重点）**
  - Android 10 (Q) 起 `DATA` 绝对路径不再可靠，应使用 `content://` URI
  - `MediaStore.setRequireOriginal()`、`ContentResolver.openFileDescriptor()`
  - Android 13 (Tiramisu) 起细分媒体权限
- **SAF（Storage Access Framework）**：`ACTION_OPEN_DOCUMENT` 让用户授权选择文件/目录
- **网络图片**：Retrofit/OkHttp 拉取列表 + URL，常见于「在线相册/图床」场景
- **EXIF 信息**：`ExifInterface` 读取拍摄方向、GPS、机型，**修正图片旋转方向**是高频坑

---

## 2. 权限（绕不过的一关）

- **运行时权限**（Android 6.0+ 动态申请）
  - `READ_EXTERNAL_STORAGE`（旧）
  - Android 13+：`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO`
  - Android 14+：`READ_MEDIA_VISUAL_USER_SELECTED`（部分照片访问）
- **权限请求框架**：`ActivityResultContracts.RequestPermission`（替代已废弃的 `onRequestPermissionsResult`）
- **Photo Picker**：Android 13+ 官方推荐，**无需任何权限**即可让用户选图（`PickVisualMedia`）
- 权限被拒 / 「不再询问」的兜底交互（引导去设置页）

---

## 3. 图片解码与内存（性能核心）

这是相册区别于普通列表的关键，**图片大、内存敏感**。

- **Bitmap 基础**
  - 一张图占用内存 = 宽 × 高 × 每像素字节数（`ARGB_8888`=4B，`RGB_565`=2B）
  - 4000×3000 的照片解码成原图约 **45MB**，直接 OOM
- **采样压缩**：`BitmapFactory.Options`
  - `inJustDecodeBounds=true` 先只读尺寸
  - 计算 `inSampleSize`（2 的幂）按需缩放，再真正解码
- **像素格式**：`inPreferredConfig`（`RGB_565` 省内存，无透明通道时可用）
- **复用**：`inBitmap` 复用已有 Bitmap 内存，减少 GC
- **回收**：`Bitmap.recycle()`、Java 堆 vs Native 堆（8.0+ Bitmap 放 Native）
- **图片格式**：JPEG / PNG / WebP / HEIF / GIF / AVIF 的差异与适用场景
- **OOM 排查**：`OutOfMemoryError`、内存抖动、`StrictMode` 检测

---

## 4. 缓存（流畅滚动的关键）

经典 **三级缓存** 模型：

| 层级 | 实现 | 说明 |
|------|------|------|
| 内存 | `LruCache` | 最近使用的 Bitmap，按内存大小限制（通常 1/8 应用最大内存） |
| 磁盘 | `DiskLruCache` | 网络图片落盘，避免重复下载/解码 |
| 网络/原文件 | OkHttp / MediaStore | 最终数据源 |

- `LruCache` 的 `sizeOf()` 计算单元、命中率
- 缓存 Key 设计（URL / 路径 + 目标尺寸）
- 网络层缓存：OkHttp `Cache`、HTTP 缓存头

---

## 5. 列表与网格展示（UI 性能）

- **RecyclerView**（核心）
  - `GridLayoutManager` / `StaggeredGridLayoutManager`（瀑布流）
  - ViewHolder 复用、`RecyclerViewPool`、4 级缓存机制
  - `DiffUtil` / `ListAdapter` 做局部刷新
  - 滑动时停止加载、滑动停止后加载（结合 `OnScrollListener`）
  - 预加载（preload）、占位图与渐显动画
- **分页加载**：Paging 3（`PagingSource` + `RemoteMediator`）
- **图片宽高比 / 占位**：避免加载后跳动（layout shift）
- **Jetpack Compose 版本**：`LazyVerticalGrid`、`AsyncImage`（Coil）、`Modifier` 性能

---

## 6. 图片浏览 / 大图交互

点进一张图后的体验，手势是重点。

- **ViewPager2**：左右滑动切换图片
- **双指缩放 / 双击放大**
  - `ScaleGestureDetector` + `Matrix` 变换
  - 或直接用 `PhotoView` 这类库
- **共享元素转场动画**（缩略图 → 大图）：`ActivityOptions.makeSceneTransitionAnimation` / Transition API
- **超大图加载**：`BitmapRegionDecoder` 分块加载长图（如 `subsampling-scale-image-view`）
- **手势冲突**：缩放态下的滑动拦截、`requestDisallowInterceptTouchEvent`
- 保存/分享/删除/旋转等操作（`ContentResolver` 删除需处理 `RecoverableSecurityException`）

---

## 7. 异步与线程

- 图片加载必须在子线程，UI 更新回主线程
- **协程 + Flow**（现代首选）：`Dispatchers.IO` 解码、`viewModelScope`
- 历史方案：`AsyncTask`（已废弃）、`HandlerThread`、`Executor`、`RxJava`
- 取消机制：列表项复用时取消上一次加载（避免错位/闪图）

---

## 8. 架构

- **分层**：UI ←→ ViewModel ←→ Repository ←→ DataSource(MediaStore/Network)
- **架构模式**：MVVM / MVI；`ViewModel` + `LiveData`/`StateFlow`
- **Jetpack**：Lifecycle、Navigation、Room（缓存元数据/收藏夹）、Paging、Hilt(DI)
- 状态管理：Loading / Empty / Error / Success 的统一表达

---

## 9. 图片加载库（实战必看）

| 库 | 特点 |
|----|------|
| **Glide** | 功能全、生命周期感知、缩略图/转场，Android 最常用 |
| **Coil** | Kotlin 协程优先、轻量，Compose 首选 |
| **Picasso** | 简洁、Square 出品 |
| **Fresco** | Native 内存管理、超大图/渐进式，内存敏感场景 |

> 学习建议：先手写一个「最小图片加载器」（解码+采样+LruCache+异步+复用），再读 Glide 源码，收获最大。

---

## 10. 进阶 / 加分项

- **图片处理**：裁剪、滤镜、马赛克、加水印（`Canvas` / `RenderScript`(废弃) / OpenGL ES / GPUImage）
- **手势框架**：自定义 `View` 的 `onTouchEvent`、事件分发机制
- **视频缩略图**：`ThumbnailUtils` / `MediaMetadataRetriever`
- **拍摄/选择**：调系统相机、Photo Picker
- **国际化 / 深色模式 / 无障碍（TalkAlk contentDescription）**
- **性能监控**：内存、过度绘制、卡顿（Systrace / Profiler / LeakCanary 排查 Bitmap 泄漏）

---

## 11. 推荐学习顺序

1. 用 `MediaStore` + `RecyclerView` 把本地图片列出来（先不优化）
2. 加 `inSampleSize` 采样，解决 OOM
3. 加 `LruCache` 内存缓存 + 子线程异步加载，列表滑顺
4. 加大图浏览 `ViewPager2` + 双指缩放
5. 接入 Glide/Coil，对比自己实现
6. 加权限适配（13/14）、Photo Picker
7. 用 MVVM + 协程 + Paging 重构

---

## 12. 高频面试 / 易错点速查

- Bitmap 内存怎么算？怎么避免 OOM？（采样 + 格式 + 复用）
- `inSampleSize` 为什么取 2 的幂？
- LruCache 原理（LinkedHashMap + 访问顺序）
- 三级缓存的命中流程
- RecyclerView 为什么比 ListView 强？复用与缓存机制
- 列表图片错位（复用导致）的原因与解决（绑定 tag / 取消任务）
- Scoped Storage 对相册的影响、Android 13/14 权限变化
- EXIF 方向导致图片旋转怎么修
- 共享元素动画原理
- 协程如何取消、`Dispatchers` 选择
