# 接口文档

Base URL：`http://localhost:8080`

## 认证

### 注册

- `POST /api/auth/register`
- Body：`{ "username": "student", "password": "123456", "email": "student@example.com" }`

### 登录

- `POST /api/auth/login`
- Body：`{ "username": "why", "password": "123456" }`
- 返回：`data.token`，后续请求使用 `Authorization: Bearer <token>`。

## 天气资源

### 城市候选

- `GET /api/cities?provinceCode=320000`
- 返回指定省份下的候选城市；前端只能从省/市候选项选择，不提供关键词天气查询。

### 城市天气聚合

- `GET /api/weather/cities/{code}`
- `code` 为候选城市编码，例如北京 `Wqsps`。
- 返回城市、中央气象台实时天气、未来 48 小时预报、未来 7 天预报、缓存状态、前 12 个高德景点 POI 和评论。
- 景点字段包括：`id`、`name`、`type`、`typecode`、`address`、`location`、`pname`、`cityname`、`adname`、`adcode`、`tel`、`rating`、`photos`。

### 刷新天气缓存

- `POST /api/weather/cities/{code}/sync`
- 权限：管理员。
- 行为：按候选城市编码刷新中央气象台天气缓存，不写入数据库。

## 高德智能天气

### 城市天气查询

- `GET /api/amap/weather/city?adcode=320100`
- 权限：公开。
- 参数：`adcode` 必须来自候选城市。
- 行为：用户点击候选城市时调用高德天气接口；命中 2 分钟缓存时不重复调用外部天气接口。
- 返回：定位信息、实时天气、未来预报、`cacheHit`、`ttlSeconds` 和数据来源说明。

### 行政区划地图

- `GET /api/amap/map/regions?provinceCode=320000`
- 权限：公开。
- 参数：`provinceCode` 可选；不传时返回省级边界，传入省份 adcode 时返回该省城市边界。
- 行为：后端代理高德行政区划边界，前端渲染 SVG 区域并支持点击高亮城市。

## 用户资源

### 个人中心

- `GET /api/users/me`
- 权限：登录。
- 返回用户资料、收藏城市和评论记录。

### 收藏城市

- `POST /api/users/me/favorites`
- Body：`{ "cityCode": "Wqsps", "priority": 0 }`
- 权限：登录。

### 修改收藏优先级

- `PUT /api/users/me/favorites/{cityCode}/priority`
- Body：`{ "priority": 20 }`
- 权限：登录。
- 行为：登录默认城市按优先级倒序、收藏时间倒序选择；无收藏时默认北京。

### 取消收藏

- `DELETE /api/users/me/favorites/{cityCode}`
- 权限：登录。

### 发布评论

- `POST /api/weather/cities/{code}/comments`
- Body：`{ "content": "今天适合夜游秦淮河。", "parentId": null }`
- 权限：登录。
- 二级回复传根评论 `id` 到 `parentId`；不支持第三级评论和点赞。
