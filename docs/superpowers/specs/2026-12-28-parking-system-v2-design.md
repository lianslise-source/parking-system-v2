# 车辆停放收费管理系统（Spring Boot + Vue 3 + MySQL）设计文档

日期：2026-12-28
状态：已与用户确认，待评审

## 1. 目标

重写车辆停放收费管理系统的前后端，采用 Spring Boot 3 + MyBatis-Plus + MySQL 后端和 Vue 3 + Vite + Element Plus 前端，实现标准前后端分离。功能包含：车辆入场登记、出场自动计费、按车牌查询、删除记录、在场车辆列表、当日收费统计、按停放时长排序、同车牌防重复入场，以及车位管理（车位新增、删除、空闲/占用状态）。

## 2. 技术栈与运行环境

- 后端：JDK 17+（本机 JDK 25），Spring Boot 3，MyBatis-Plus，MySQL 8
- 前端：Vue 3，Vite，Element Plus，Axios
- 数据库：本机 MySQL，root/123456，数据库名 `parking`
- 后端端口 8080，前端开发端口 5173
- Maven：本机尚未安装，实现阶段配置 Maven（或 Maven Wrapper）

## 3. 架构与目录结构

后端分层：Controller → Service → Mapper → Entity，统一返回 `Result`。

```
parking-system-v2/
├── backend/                    Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/parking/
│       │   ├── ParkingApplication.java
│       │   ├── common/Result.java
│       │   ├── config/WebConfig.java
│       │   ├── controller/ParkingController.java
│       │   ├── entity/ParkingRecord.java
│       │   ├── entity/ParkingSpace.java
│       │   ├── mapper/ParkingRecordMapper.java
│       │   ├── mapper/ParkingSpaceMapper.java
│       │   └── service/ParkingService.java
│       └── resources/
│           ├── application.yml
│           └── db/schema.sql
├── frontend/                   Vue 3 前端
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   └── src/
│       ├── main.js
│       ├── App.vue
│       └── api.js
├── start-backend.bat
├── start-frontend.bat
└── README.md
```

## 4. 数据模型

### parking_space（车位表）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | 主键，自增 | 车位编号 |
| space_no | VARCHAR(20) | 非空，唯一 | 车位号，如 A01 |
| status | TINYINT | 非空，默认 0 | 0 空闲，1 占用 |

### parking_record（停车记录表）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | BIGINT | 主键，自增 | 记录编号 |
| plate_no | VARCHAR(20) | 非空 | 车牌号 |
| space_id | BIGINT | 非空 | 占用车位 id |
| entry_time | DATETIME | 非空 | 入场时间 |
| exit_time | DATETIME | 可空 | 出场时间 |
| duration_minutes | INT | 可空 | 停放时长（分钟） |
| unit_price | DECIMAL(10,2) | 可空 | 单价（元/小时） |
| fee | DECIMAL(10,2) | 可空 | 应收费用（元） |
| status | TINYINT | 非空，默认 0 | 0 在场，1 已出场 |

### 业务规则

- 车牌号统一转大写；格式为 5-8 位汉字/大写字母/数字。
- 车位号不能重复；新增车位时若车位号已存在返回业务错误。
- 同一车牌号只能有一条 status=0 的记录，防止重复入场。
- 入场时必须选择一个空闲车位，入场后该车位 status 置为 1。
- 出场时记录必须 status=0；停放时长按分钟向上取整到小时：`hours = ceil(minutes / 60)`，不足 1 小时按 1 小时；`fee = unitPrice * hours`，保留两位小数；出场后该车位 status 置为 0。
- 删除在场记录时，同时释放对应车位。
- 车位只能被删除：该车位空闲。删除车位时不级联删除历史记录，记录列表用左连接显示车位号，车位已删除则显示“-”。

## 5. 后端接口

统一返回 `{code, message, data}`，code=200 成功，400 业务错误，500 服务器错误。

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | /api/spaces | 无 | 车位列表 |
| POST | /api/spaces | spaceNo | 新增车位 |
| DELETE | /api/spaces/{id} | 路径 id | 删除空闲车位 |
| POST | /api/entry | plateNo, spaceId, entryTime? | 入场登记 |
| POST | /api/exit | recordId, unitPrice | 出场计费 |
| GET | /api/records | plateNo? | 查询记录，支持车牌模糊查询 |
| GET | /api/records/in-park | 无 | 在场车辆 |
| GET | /api/records/sorted | 无 | 按停放时长降序 |
| DELETE | /api/records/{id} | 路径 id | 删除记录 |
| GET | /api/stats/today | 无 | 今日收费总额、在场数、空闲数、总车位数 |

## 6. 前端页面

单页应用，顶部标签页：

- 车辆入场：选择空闲车位、输入车牌号（时间默认当前），提交后刷新在场列表。
- 车辆出场：选择在场记录、输入单价，预览费用后确认出场。
- 记录查询：车牌关键词查询、全部记录、删除按钮（二次确认）。
- 统计与排序：今日收费总额、在场数、空闲车位；按停放时长降序表格。
- 车位管理：车位列表，新增车位、删除空闲车位。

Axios 统一设置 baseURL 和错误提示，后端返回非 200 时用 Element Plus 的 ElMessage 提示。

## 7. 错误处理

- 后端全局异常处理器把 IllegalArgumentException 转为 code=400 的 Result。
- 前端 axios 拦截器统一弹出错误 message。
- 常见校验：车牌格式、重复入场、车位已被占用、出场时记录不在场、删除非空车位、单价必须大于 0。

## 8. 测试方案

- 后端：`mvn clean package` 编译通过；启动后逐接口验证（入场占用车位、重复入场被拒、出场算费并释放车位、查询/删除/统计/排序、车位新增删除）。
- 前端：`npm install` 后 `npm run build` 构建通过；浏览器联调完整流程。
- 验证同车牌防重复、车位占用与释放两个关键回归场景。

## 9. 运行方式

- 数据库：连接本机 MySQL root/123456，启动时执行 `schema.sql` 自动建库建表。
- 后端：`start-backend.bat` 配置 Maven/JAVA_HOME 后运行 `mvn spring-boot:run`，端口 8080。
- 前端：`start-frontend.bat` 运行 `npm install && npm run dev`，端口 5173。
- 后端配置 CORS 允许 http://localhost:5173。

## 10. 范围外

登录鉴权、多停车场、支付、报表导出等功能不在本次范围内。
