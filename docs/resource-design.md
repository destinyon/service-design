# 资源分析与设计

## 资源列表

| 资源 | 说明 | 关键字段 |
|---|---|---|
| 用户资源 | 账号、角色、认证身份 | `id`、`username`、`email`、`role`、`created_at` |
| 省份资源 | 中央气象台省份候选 | `code`、`name`、`url` |
| 城市资源 | 天气查询的核心定位资源 | `code`、`province_code`、`city_name`、`adcode`、`url` |
| 地图资源 | DataV GeoJSON 缓存 | `scope_code`、`scope_name`、`scope_level`、`geo_json`、`source_url` |
| 景点资源 | 基于城市 `adcode` 拉取的高德景点 POI 缓存 | `city_code`、`amap_id`、`name`、`type`、`location`、`photos_json` |
| 收藏资源 | 用户对城市的收藏关系 | `user_id`、`city_code`、`priority`、`created_at` |
| 评论资源 | 用户对城市天气的反馈 | `user_id`、`city_code`、`content`、`parent_id`、`created_at` |

## URI 设计

| 方法 | URI | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/provinces` | 查询省份列表 | 公开 |
| GET | `/api/cities?provinceCode=` | 查询候选城市 | 公开 |
| GET | `/api/cities/{code}` | 查询城市详情 | 公开 |
| GET | `/api/maps/china` | 查询中国省级地图 GeoJSON | 公开 |
| GET | `/api/maps/provinces/{provinceCode}` | 查询省内地图 GeoJSON | 公开 |
| GET | `/api/weather/cities/{code}` | 查询城市天气聚合资源 | 公开 |
| GET | `/api/weather/cities/{code}/comments` | 查询城市评论 | 公开 |
| POST | `/api/auth/register` | 用户注册 | 公开 |
| POST | `/api/auth/login` | 用户登录 | 公开 |
| GET | `/api/users/me` | 查询个人中心 | 登录 |
| PUT | `/api/users/me/profile` | 修改个人信息 | 登录 |
| POST | `/api/users/me/avatar` | 上传头像 | 登录 |
| PUT | `/api/users/me/password` | 修改密码 | 登录 |
| POST | `/api/users/me/favorites` | 收藏城市 | 登录 |
| PUT | `/api/users/me/favorites/{cityCode}/priority` | 修改收藏优先级 | 登录 |
| DELETE | `/api/users/me/favorites/{cityCode}` | 取消收藏 | 登录 |
| POST | `/api/weather/cities/{code}/comments` | 发布评论 | 登录 |
| POST | `/api/weather/cities/{code}/sync` | 刷新天气缓存 | 管理员 |

## 资源推进关系

```text
首页 -> 省份候选 -> 城市候选 -> 城市天气主页 -> 景点推荐 / 评论
首页 -> DataV 中国地图 -> 省内 DataV 地图 -> 点击城市切换天气
登录 -> 个人中心 -> 我的收藏 / 我的评论
管理员登录 -> 城市天气主页 -> 刷新中央气象台天气缓存
城市天气主页 -> 高德景点 POI 缓存缺失 -> 后端拉取并写入 attractions
```

## 响应机制

统一响应格式:

```json
{
  "code": 200,
  "msg": "success",
  "data": {}
}
```

异常响应覆盖参数错误、未登录、权限不足、资源不存在、外部服务不可用和服务器内部错误。外部服务错误只返回业务化错误消息，不暴露堆栈和敏感配置。
