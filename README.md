# IDEA EditStarters Plugin

这个插件让你在开发过程中也能方便添加修改spring boot starter.

图标来自 [icon-icons.com](https://icon-icons.com/icon/feather-pen-graphic-design/52939), 作者: FreeVectors.

* Cached: 国内请求速度慢, 请求一次后自动保留缓存(缓存不会过期, 需要更新点掉选项即可)
* OHub: 随着spring boot版本升级, spring官网并不会保留旧版本的依赖信息, 这个功能会使用[bootVersion](bootVersion)
  中保留下来的旧版本信息。数据源可在 `Settings > Tools > Edit Starters` 配置：GitHub 只是默认项，可以删除或替换成自己的 HTTP(S)
  地址 / 本地目录。
* Custom Versions: 在设置里自定义「名称 + 版本区间 + metadata JSON（上传文件或 HTTP 地址）」，优先于其他数据源匹配。


==============================================================

Edit Spring Boot Starters just like sts and vscode spring boot plugin.

Plugin icon from [icon-icons.com](https://icon-icons.com/icon/feather-pen-graphic-design/52939), by FreeVectors.

* Cached: Use cached data. If you want to update, don't select.
* OHub: Old spring boot versions depend on [bootVersion](bootVersion). Sources are configurable in
  `Settings > Tools > Edit Starters`; GitHub is only a default entry and can be removed or replaced with any HTTP(S)
  URL or local directory.
* Custom Versions: define a named version range backed by an uploaded or HTTP metadata JSON; it matches before other sources.

## Usage

![img loading...](https://user-images.githubusercontent.com/12962462/51593574-734e2000-1f2d-11e9-88a0-9d43f7877131.gif)

