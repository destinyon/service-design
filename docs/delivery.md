# 课程实验交付说明

## 交付物

| 交付物 | 路径 | 说明 |
|---|---|---|
| 后端 WAR 包 | `deliverables/weather-manor.war` | Spring Boot 后端服务，可通过 `java -jar` 启动，也可部署到兼容 Jakarta Servlet 的容器。 |
| 数据库初始化 SQL | `deliverables/init.sql` | 从 `sql/init.sql` 复制而来，用于重建 `service-design` 数据库并初始化演示数据。 |
| 演示 PPT | `deliverables/weather-manor-service-design.pptx` | 展示服务设计、实现过程、结果和成员贡献，白蓝简约风格，截图页保留图片占位。 |
| 接口集合 | `postman/collection.json` | Postman 接口验证集合。 |
| OpenAPI 文档 | `openapi.yaml` | REST API 设计说明。 |
| 项目文档 | `docs/` | 需求、资源设计、数据库、接口、测试、贡献和交付说明。 |

## 打包命令

后端 WAR：

```powershell
cd backend
mvn clean package
```

生成文件：

```text
backend/target/weather-manor-0.0.1-SNAPSHOT.war
```

前端构建：

```powershell
cd frontend
npm install --cache .npm-cache
npm run build
```

## 数据库初始化

```powershell
mysql -u root -p < sql/init.sql
```

脚本会重建 `service-design` 数据库，并初始化省份、城市、用户、收藏、评论、景点和地图缓存相关表。天气数据不落库，只使用后端 2 分钟 TTL 内存缓存。

## 部署与运行

本地运行 WAR：

```powershell
java -jar deliverables/weather-manor.war
```

后端启动前需要准备本地配置：

```powershell
Copy-Item backend/src/main/resources/application-local.example.yml backend/src/main/resources/application-local.yml
```

再填写本地 MySQL、JWT、OSS 和高德 Key。`application-local.yml` 已被 `.gitignore` 忽略，并在 Maven 打包时排除，避免本地密钥进入 WAR。

## 提交注意事项

- 不提交 `frontend/node_modules/`、`.npm-cache/`、`frontend/dist/`、`backend/target/` 等依赖或构建缓存目录。
- 不提交本地 `application-local.yml`、数据库密码、OSS 密钥、高德 Key、JWT secret 等敏感配置。
- 课程提交时至少包含 WAR 包、`init.sql`、演示 PPT 和必要文档。
