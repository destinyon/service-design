# 数据库设计

数据库名称：``service-design``。

## 表结构

| 表 | 说明 |
|---|---|
| users | 用户账号和角色 |
| provinces | 省份资源 |
| cities | 城市资源，`code` 为高德 adcode |
| attractions | 城市景点推荐 |
| favorites | 用户收藏城市关系，包含展示优先级 |
| comments | 用户评论，`parent_id` 支持二级回复 |

## 持久化策略

- 核心业务资源全部存入 MySQL。
- 外部天气接口数据不写入 MySQL，只保存在后端 2 分钟 TTL 内存缓存。
- `sql/init.sql` 会重建 `service-design` 数据库，适合课程项目直接清库后初始化。
- 课程提交时将 `sql/init.sql` 复制到 `deliverables/init.sql`，作为必要的数据库 SQL 导出/初始化文件一并提交。
- 后端 JPA 使用 `ddl-auto=update`，课程验收前仍建议先执行 `sql/init.sql`。
- 初始化账号为 `admin / 123456` 和 `why / 123456`；后端启动时也会自动补齐缺失账号。
