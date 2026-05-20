# 测试说明

## 后端测试

```powershell
cd backend
mvn test
```

测试使用 H2 内存数据库和 `test` profile，验证 Spring 容器、JPA、Security、JWT 配置可以启动，并覆盖中央气象台天气缓存、DataV 地图缓存和高德景点 POI 缓存逻辑。

## 前端构建

```powershell
cd frontend
npm install --cache .npm-cache
npm run build
```

`.npm-cache` 是本地安装缓存目录，已加入 `.gitignore`，不需要提交。

## WAR 打包验证

```powershell
cd backend
mvn clean package
```

成功后生成 `backend/target/weather-manor-0.0.1-SNAPSHOT.war`。打包配置会排除本地 `application-local.yml`，避免数据库密码、JWT secret、OSS 密钥和高德 Key 进入 WAR。

## Postman 验证路径

1. 调用登录接口获取普通用户 token。
2. 查询省份、城市列表和城市天气聚合资源。
3. 查询中国地图和省内地图资源。
4. 使用普通用户 token 收藏城市、调整收藏优先级、发布评论。
5. 使用管理员 token 调用天气缓存刷新接口。
6. 使用无 token 请求登录接口以外的用户接口，验证返回 `401`。

## 手工验收

- 前端打开后展示默认城市天气。
- 首页顶部展示后端代理的 DataV 地图，默认高亮北京。
- 点击省份和城市区域时，当前城市和天气详情同步切换。
- 城市详情展示实时天气、48 小时预报、7 天趋势、周边景点和评论。
- 登录后可以收藏、取消收藏、调整收藏优先级和评论。
- 管理员登录后可以刷新当前城市天气缓存。
