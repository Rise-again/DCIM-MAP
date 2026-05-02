# 留迹 / MapPhotoApp

## 阶段验收文档

- 阶段 1：账号系统后端本地跑通：[docs/STAGE_1_ACCEPTANCE.md](docs/STAGE_1_ACCEPTANCE.md)
- 阶段 2：Android 对接后端登录：[docs/STAGE_2_ACCEPTANCE.md](docs/STAGE_2_ACCEPTANCE.md)

一个面向 Android 13+ 的地图相册 MVP，支持：

- `CameraX` 拍照并保存到系统相册
- 获取当前位置并与照片一起写入 `Room`
- 地图页展示照片打点，点击查看照片详情
- 为微信登录、时间轴、云同步预留扩展空间

## 当前技术路线

- UI: Jetpack Compose + Material 3
- 地图: OpenStreetMap (`osmdroid`)
- 相机: CameraX
- 定位: Fused Location Provider
- 数据库: Room
- 图片加载: Coil

## 为什么首版不用高德 / Google Maps

首版先使用免密钥的开源地图把主流程做通，避免一开始就被地图 key、包名签名、地区可用性卡住。
等拍照 + 定位 + 落库 + 打点验证稳定后，再切换到高德地图 SDK 会更顺。

## 后续推荐迭代

1. 接入高德地图 SDK，适配国内安卓机体验
2. 新增相册导入与时间轴视图
3. 接入微信登录与用户中心
4. 增加云同步与旅行轨迹线
