# 资源分析与设计

## 资源列表

| 资源 | 说明 | 关键字段 |
|---|---|---|
| 用户资源 | 账号、角色、认证身份 | id、username、email、role、created_at |
| 省份资源 | 高德行政区划省份候选 | code、name、url |
| 城市资源 | 天气查询的核心定位资源，code 使用高德 adcode | code、province_code、city_name、url、summary |
| 景点资源 | 天气与出行建议联动 | city_code、name、description、tags |
| 收藏资源 | 用户对城市的收藏关系 | user_id、city_code、created_at |
| 评论资源 | 用户对城市天气的反馈 | user_id、city_code、content、created_at |
| 高德天气资源 | 用户点击候选城市后触发的天气查询 | adcode、live、forecast、cache_hit、ttl_seconds |
| 高德地图资源 | 后端代理行政区划边界，前端点击高亮 | scope_code、regions、polygons |

## URI 设计

| 方法 | URI | 说明 | 权限 |
|---|---|---|---|
| GET | `/api/provinces` | 查询省份列表 | 公开 |
| GET | `/api/cities?provinceCode=` | 查询候选城市 | 公开 |
| GET | `/api/cities/{code}` | 查询城市详情 | 公开 |
| GET | `/api/weather/cities/{code}` | 查询城市天气聚合资源 | 公开 |
| POST | `/api/auth/register` | 用户注册 | 公开 |
| POST | `/api/auth/login` | 用户登录 | 公开 |
| GET | `/api/users/me` | 查询个人中心 | 登录 |
| POST | `/api/users/me/favorites` | 收藏城市 | 登录 |
| DELETE | `/api/users/me/favorites/{cityCode}` | 取消收藏 | 登录 |
| POST | `/api/weather/cities/{code}/comments` | 发布评论 | 登录 |
| POST | `/api/weather/cities/{code}/sync` | 刷新天气缓存 | 管理员 |
| GET | `/api/amap/weather/city?adcode=` | 高德城市天气查询 | 公开 |
| GET | `/api/amap/map/regions?provinceCode=` | 高德行政区划边界代理 | 公开 |

## 资源推进关系

```text
首页 -> 省份候选 -> 城市候选 -> 城市天气主页 -> 景点推荐 / 评论
登录 -> 个人中心 -> 我的收藏 / 我的评论
管理员登录 -> 城市天气主页 -> 刷新高德天气缓存
首页 -> 后端代理高德行政区划边界 -> 前端渲染可点击区域 -> 点击城市切换天气
用户点击候选城市 -> 后端检查 2 分钟缓存 -> 缓存失效后调用高德接口 -> 返回天气与缓存状态
```

## 响应机制

统一响应格式：

```json
{
  "code": 200,
  "msg": "success",
  "data": {}
}
```

异常响应覆盖参数错误、未登录、权限不足、资源不存在、外部服务不可用和服务器内部错误。
