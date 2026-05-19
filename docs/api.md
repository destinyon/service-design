# 接口文档

Base URL: `http://localhost:8080`

## 认证

### 注册

- Path: `POST /api/auth/register`
- Body: `{ "username": "student", "password": "123456", "email": "student@example.com" }`
- Response: `201`，返回登录用户信息和 JWT。

### 登录

- Path: `POST /api/auth/login`
- Body: `{ "username": "why", "password": "123456" }`
- Response: `200`，返回 `data.token`，后续请求使用 `Authorization: Bearer <token>`。

## 城市与天气资源

### 省份列表

- Path: `GET /api/provinces`
- Permission: 公开
- Response: 省份候选列表。

### 城市候选

- Path: `GET /api/cities?provinceCode=320000`
- Permission: 公开
- Response: 指定省份下的候选城市。

### 城市详情

- Path: `GET /api/cities/{code}`
- Permission: 公开
- Response: 单个候选城市信息。

### 城市天气聚合

- Path: `GET /api/weather/cities/{code}`
- Permission: 公开
- Response: 城市、中央气象台实时天气、未来 48 小时预报、未来 7 天预报、缓存状态、前 12 个高德景点 POI 和评论。
- 景点字段: `id`、`name`、`type`、`typecode`、`address`、`location`、`pname`、`cityname`、`adname`、`adcode`、`tel`、`rating`、`photos`。

### 城市评论

- Path: `GET /api/weather/cities/{code}/comments`
- Permission: 公开
- Response: 城市评论树。

### 发布评论

- Path: `POST /api/weather/cities/{code}/comments`
- Permission: 登录
- Body: `{ "content": "今天适合夜游秦淮河。", "parentId": null }`
- Error: 未登录返回 `401`；城市不存在返回 `404`；内容为空返回 `400`。

### 刷新天气缓存

- Path: `POST /api/weather/cities/{code}/sync`
- Permission: 管理员
- Behavior: 按候选城市编码刷新中央气象台天气缓存，不写入天气数据表。
- Error: 非管理员返回 `403`；城市不存在返回 `404`。

## 地图资源

### 中国地图

- Path: `GET /api/maps/china`
- Permission: 公开
- Response: 中国省级 GeoJSON，后端从 DataV 拉取并缓存到 `map_resources`。

### 省内地图

- Path: `GET /api/maps/provinces/{provinceCode}`
- Permission: 公开
- Response: 省内城市/区县 GeoJSON。台湾地区使用 DataV 的 `{adcode}.json`，其他省份使用 `{adcode}_full.json`。

## 用户资源

### 个人中心

- Path: `GET /api/users/me`
- Permission: 登录
- Response: 用户资料、收藏城市和评论记录。

### 修改个人信息

- Path: `PUT /api/users/me/profile`
- Permission: 登录
- Body: `{ "displayName": "新昵称", "email": "student@example.com" }`

### 上传头像

- Path: `POST /api/users/me/avatar`
- Permission: 登录
- Body: `multipart/form-data`，字段名 `file`。

### 修改密码

- Path: `PUT /api/users/me/password`
- Permission: 登录
- Body: `{ "oldPassword": "123456", "newPassword": "new-password" }`

### 收藏城市

- Path: `POST /api/users/me/favorites`
- Permission: 登录
- Body: `{ "cityCode": "Wqsps", "priority": 0 }`

### 修改收藏优先级

- Path: `PUT /api/users/me/favorites/{cityCode}/priority`
- Permission: 登录
- Body: `{ "priority": 20 }`

### 取消收藏

- Path: `DELETE /api/users/me/favorites/{cityCode}`
- Permission: 登录
