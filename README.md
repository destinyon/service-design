# 天气庄园服务平台

《服务开发技术》课程实验项目。系统围绕“城市天气资源服务”完成服务场景设计、资源 URI 设计、REST 接口实现、MySQL 持久化、Vue 客户端访问、Postman 验证和汇报材料。

系统支持中国地图省级点击、省内城市选择、实时天气与 48 小时/7 天预报展示、用户注册登录、城市收藏、个人主页和城市二级评论。

## 技术栈

- 后端：Spring Boot 3、Spring Security、JWT、Spring Data JPA、Maven、Java 17
- 前端：Vue 3、TypeScript、Vite、Axios
- 数据库：MySQL 8
- 外部数据：中国天气网/中央气象台天气页面、DataV 行政区划 GeoJSON `https://geo.datav.aliyun.com/areas_v3/bound/`

## 本地配置

数据库使用本机 MySQL：

- 地址：`localhost:3306`
- 数据库：`service-design`
- 用户：`root`
- 后端端口：`8080`
- 前端端口：`5173`

真实数据库密码写在 `backend/src/main/resources/application-local.yml`，该文件已加入 `.gitignore`。仓库只提交 `application-local.example.yml` 作为模板。

地图边界由后端从 DataV 拉取并缓存到 `map_resources` 表。中国地图使用 `100000_full.json`，包含省级 GeoJSON 面，因此可以直接点击省份进入对应省内城市地图；省内地图使用对应省份的 `_full.json`，若个别地区没有 `_full` 数据会降级到省级边界。

天气数据由后端从中国天气网/中央气象台页面读取并做 2 分钟 TTL 内存缓存，不写入 MySQL。旧的 `weather.amap.key` 配置保留兼容本地配置文件，但当前主流程不需要前端暴露任何外部服务 Key。

## 初始化数据库

```powershell
mysql -u root -p < sql/init.sql
```

脚本会先删除并重建 `service-design` 数据库，初始化省份、城市、景点、地图缓存、用户、收藏和评论相关表。天气数据不落库，实时天气和预报只进入后端 2 分钟 TTL 缓存。

管理员和演示用户由后端启动时自动创建：

- 管理员：`admin / 123456`
- 普通用户：`why / 123456`

## 启动后端

```powershell
cd backend
mvn spring-boot:run
```

常用接口：

- `GET /api/provinces`：查询候选省份。
- `GET /api/cities?provinceCode=ABJ`：查询某省候选城市，只能从候选省/市选择。
- `GET /api/maps/china`：查询中国省级 GeoJSON 地图，可点击省份。
- `GET /api/maps/provinces/{provinceCode}`：查询省内城市/区县 GeoJSON 地图。
- `GET /api/weather/cities/Wqsps`：按城市编码查询天气聚合资源，北京示例为 `Wqsps`。
- `GET /api/weather/cities/{code}/comments`：查询城市评论。
- `POST /api/auth/register`：注册普通用户。
- `POST /api/auth/login`：登录并返回 JWT。
- `GET /api/users/me`：查询个人主页。
- `PUT /api/users/me/profile`：修改昵称和邮箱。
- `POST /api/users/me/avatar`：上传头像到 OSS，使用 `multipart/form-data` 的 `file` 字段。
- `PUT /api/users/me/password`：修改登录密码。
- `POST /api/users/me/favorites`：收藏城市，可传 `priority`。
- `PUT /api/users/me/favorites/{cityCode}/priority`：修改收藏优先级。
- `DELETE /api/users/me/favorites/{cityCode}`：取消收藏。
- `POST /api/weather/cities/{code}/comments`：发布评论，`parentId` 可指向主评论或子评论；子评论回复会归到主评论下并记录回复对象。

同一城市天气在缓存有效期内优先返回缓存，不写入 MySQL。

登录后默认展示收藏城市中优先级最高的一项；同优先级时展示最新收藏。没有收藏时默认展示北京。

## 启动前端

```powershell
cd frontend
npm install --cache .npm-cache
npm run dev
```

浏览器打开 `http://localhost:5173`。Vite 已将 `/api` 代理到 `http://localhost:8080`。

如需连接非默认后端端口：

```powershell
$env:VITE_API_TARGET="http://localhost:18080"
npm run dev -- --port 15173
```

## 前端功能

- 中国地图：点击省份进入省内地图；省级 GeoJSON 来自 `/api/maps/china`。
- 省内地图：点击城市/区县后加载对应城市天气。
- 城市详情：展示实时天气、体感温度、湿度、空气状态、48 小时预报和 7 天温度曲线。
- 用户入口：支持登录、注册、退出。
- 收藏城市：登录后可以收藏/取消收藏当前城市。
- 个人主页：查看个人信息、收藏城市、调整收藏优先级、移除收藏、查看个人评论。
- 城市评论：城市详情底部支持评论、回复和按评论跳转定位。

## 验证命令

```powershell
cd backend
mvn test

cd ../frontend
npm install --cache .npm-cache
npm run build
```

## 交付物

- `backend/`：后端资源服务
- `frontend/`：前端客户端
- `sql/init.sql`：数据库建表和初始化脚本
- `docs/`：需求、资源、API、数据库、测试和贡献说明
- `postman/collection.json`：Postman 测试集合
- `openapi.yaml`：OpenAPI 接口文档
