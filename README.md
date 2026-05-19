# 天气庄园服务平台

《服务开发技术》课程实验项目。系统围绕“城市天气资源服务”完成资源 URI 设计、REST 接口实现、MySQL 持久化、Vue 客户端访问、Postman 验证和汇报材料。

系统支持中国地图省级点击、省内城市选择、实时天气与 48 小时/7 天预报展示、周边景点推荐、用户注册登录、城市收藏、个人主页和城市二级评论。

## 技术栈

- 后端: Spring Boot 3、Spring Security、JWT、Spring Data JPA、Maven、Java 17
- 前端: Vue 3、TypeScript、Vite、Axios、ECharts
- 数据库: MySQL 8
- 外部数据: 中央气象台天气页面、DataV 行政区划 GeoJSON、高德 POI

## 本地配置

本地敏感配置不提交。首次启动后端前复制模板:

```powershell
Copy-Item backend/src/main/resources/application-local.example.yml backend/src/main/resources/application-local.yml
```

然后在 `application-local.yml` 中填写本地 MySQL 密码、JWT secret、OSS 配置和高德 Web 服务 Key。

默认端口:

- MySQL: `localhost:3306`
- 后端: `8080`
- 前端: `5173`

## 初始化数据库

```powershell
mysql -u root -p < sql/init.sql
```

脚本会重建 `service-design` 数据库，并初始化省份、城市、景点、地图缓存、用户、收藏和评论相关表。天气数据不落库，只进入后端 2 分钟 TTL 缓存；景点 POI 会按城市缓存到 `attractions` 表。

演示账号由后端启动时自动创建:

- 管理员: `admin / 123456`
- 普通用户: `why / 123456`

## 启动后端

```powershell
cd backend
mvn spring-boot:run
```

常用接口:

- `GET /api/provinces`: 查询省份列表
- `GET /api/cities?provinceCode=ABJ`: 查询省份下的候选城市
- `GET /api/cities/{code}`: 查询城市详情
- `GET /api/maps/china`: 查询中国省级 GeoJSON 地图
- `GET /api/maps/provinces/{provinceCode}`: 查询省内城市/区县 GeoJSON 地图
- `GET /api/weather/cities/Wqsps`: 按城市编码查询天气聚合资源
- `GET /api/weather/cities/{code}/comments`: 查询城市评论
- `POST /api/auth/register`: 注册普通用户
- `POST /api/auth/login`: 登录并返回 JWT
- `GET /api/users/me`: 查询个人主页
- `PUT /api/users/me/profile`: 修改昵称和邮箱
- `POST /api/users/me/avatar`: 上传头像到 OSS
- `PUT /api/users/me/password`: 修改登录密码
- `POST /api/users/me/favorites`: 收藏城市
- `PUT /api/users/me/favorites/{cityCode}/priority`: 修改收藏优先级
- `DELETE /api/users/me/favorites/{cityCode}`: 取消收藏
- `POST /api/weather/cities/{code}/comments`: 发布评论
- `POST /api/weather/cities/{code}/sync`: 管理员刷新天气缓存

## 启动前端

```powershell
cd frontend
npm install --cache .npm-cache
npm run dev
```

浏览器打开 `http://localhost:5173`。Vite 会将 `/api` 代理到 `http://localhost:8080`。

连接非默认后端端口:

```powershell
$env:VITE_API_TARGET="http://localhost:18080"
npm run dev -- --port 15173
```

## 前端功能

- 中国地图: 点击省份进入省内地图
- 省内地图: 点击城市/区县后加载城市天气
- 城市详情: 展示实时天气、体感温度、湿度、风力、48 小时预报、7 天趋势和周边景点
- 用户入口: 支持登录、注册、退出
- 收藏城市: 登录后可以收藏、取消收藏和调整优先级
- 个人主页: 查看个人信息、收藏城市和个人评论
- 城市评论: 支持评论、回复和按评论跳转定位

## 验证命令

```powershell
cd backend
mvn test

cd ../frontend
npm install --cache .npm-cache
npm run build
```

## 交付物

- `backend/`: 后端资源服务
- `frontend/`: 前端客户端
- `sql/init.sql`: 数据库建表和初始化脚本
- `docs/`: 需求、资源、API、数据库、测试和贡献说明
- `postman/collection.json`: Postman 测试集合
- `openapi.yaml`: OpenAPI 接口文档
