# 测试说明

## 后端测试

```powershell
cd backend
mvn test
```

测试使用 H2 内存数据库和 `test` profile，验证 Spring 容器、JPA、Security、JWT 配置可正常启动，并覆盖高德天气 2 分钟缓存命中逻辑。

## 前端构建

```powershell
cd frontend
npm install --cache .npm-cache
npm run build
```

## Postman 验证路径

1. 调用登录接口获取普通用户 token。
2. 查询城市列表和城市天气聚合资源。
3. 使用普通用户 token 收藏城市、发布评论。
4. 使用管理员 token 调用天气缓存刷新接口。
5. 调用 `GET /api/amap/weather/city?adcode=320100`，连续请求两次验证第二次返回 `cacheHit=true`。
6. 调用 `GET /api/amap/map/regions?provinceCode=320000`，验证返回城市边界候选。
7. 使用无 token 请求登录接口以外的用户接口，验证 `401`。

## 手工验收

- 前端打开后展示默认城市天气。
- 首页顶部展示后端代理的高德行政区划边界，默认高亮北京。
- 点击江苏省候选和南京、苏州、无锡城市区域，当前城市和天气详情同步切换。
- 只能从省/市候选项选择城市，不提供关键词天气查询。
- 登录后可以收藏、评论。
- 管理员登录后可以刷新当前城市天气缓存。
- 点击候选城市时才发起高德天气请求，并显示缓存命中状态和剩余 TTL。
