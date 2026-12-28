# 车辆停放收费管理系统（Spring Boot + Vue 3 + MySQL）实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新建前后端分离的车辆停放收费管理系统：Spring Boot 3 + MyBatis-Plus + MySQL 后端，Vue 3 + Vite + Element Plus 前端，包含车位管理与停车收费功能。

**Architecture:** 后端 Controller → Service → Mapper → Entity，统一返回 `Result`；前端单页应用通过 Axios 调用 `/api` 接口。数据库两张表：parking_space、parking_record。

**Tech Stack:** JDK 25（编译目标 Java 17）、Spring Boot 3.5.4、MyBatis-Plus 3.5.7、MySQL 8、Vue 3、Vite 6、Element Plus、Axios。

**Spec:** `docs/superpowers/specs/2026-12-28-parking-system-v2-design.md`

## Global Constraints

- MySQL 连接 root/123456，数据库 `parking`，启动时执行 schema.sql 自动建表。
- 后端端口 8080，前端端口 5173，后端允许 http://localhost:5173 跨域。
- 同一车牌只能有一条“在场”记录；车位被占用时不能重复分配；出场后释放车位。
- 统一返回 `{code, message, data}`，code=200 成功、400 业务错误、500 服务器错误。
- 项目根目录 `parking-system-v2`，后端在 `backend/`，前端在 `frontend/`。

---

### Task 1: 后端工程骨架与数据库配置

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/src/main/resources/application.yml`
- Create: `backend/src/main/resources/db/schema.sql`
- Create: `backend/src/main/java/com/parking/ParkingApplication.java`
- Create: `backend/src/main/java/com/parking/common/Result.java`
- Create: `backend/src/main/java/com/parking/config/WebConfig.java`

**Interfaces:**
- Produces: `Result.ok(message, data)`、`Result.fail(message)`；应用入口 `ParkingApplication`。

- [ ] **Step 1: 安装 Maven 到 `.tools`（本机无 Maven，需要网络授权）**

```powershell
$mavenZip = 'C:\Users\wuxqq\Desktop\新建文件夹\parking-system-v2\.tools\maven.zip'
Invoke-WebRequest 'https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip' -OutFile $mavenZip
Expand-Archive $mavenZip 'C:\Users\wuxqq\Desktop\新建文件夹\parking-system-v2\.tools'
```

- [ ] **Step 2: 写入 pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.5.4</version>
        <relativePath/>
    </parent>
    <groupId>com.parking</groupId>
    <artifactId>parking-backend</artifactId>
    <version>1.0.0</version>
    <name>parking-backend</name>

    <properties>
        <java.version>17</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
            <version>3.5.7</version>
        </dependency>
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 3: 写入 application.yml**

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/parking?createDatabaseIfNotExist=true&useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: root
    password: "123456"
    driver-class-name: com.mysql.cj.jdbc.Driver
  sql:
    init:
      mode: always
      schema-locations: classpath:db/schema.sql

mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
```

- [ ] **Step 4: 写入 schema.sql**

```sql
CREATE TABLE IF NOT EXISTS parking_space (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    space_no VARCHAR(20) NOT NULL UNIQUE,
    status TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS parking_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plate_no VARCHAR(20) NOT NULL,
    space_id BIGINT NOT NULL,
    entry_time DATETIME NOT NULL,
    exit_time DATETIME NULL,
    duration_minutes INT NULL,
    unit_price DECIMAL(10,2) NULL,
    fee DECIMAL(10,2) NULL,
    status TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

- [ ] **Step 5: 写入启动类、Result、CORS 配置**

```java
package com.parking;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.parking.mapper")
public class ParkingApplication {
    public static void main(String[] args) {
        SpringApplication.run(ParkingApplication.class, args);
    }
}
```

```java
package com.parking.common;

public class Result {
    private int code;
    private String message;
    private Object data;

    public Result() {}

    public Result(int code, String message, Object data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static Result ok(String message, Object data) {
        return new Result(200, message, data);
    }

    public static Result fail(String message) {
        return new Result(400, message, null);
    }

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }
}
```

```java
package com.parking.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("http://localhost:5173")
                .allowedMethods("*");
    }
}
```

- [ ] **Step 6: 编译验证**

Run: `backend\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml -q -DskipTests package`
Expected: BUILD SUCCESS，退出码 0。

### Task 2: 实体类与 Mapper

**Files:**
- Create: `backend/src/main/java/com/parking/entity/ParkingSpace.java`
- Create: `backend/src/main/java/com/parking/entity/ParkingRecord.java`
- Create: `backend/src/main/java/com/parking/mapper/ParkingSpaceMapper.java`
- Create: `backend/src/main/java/com/parking/mapper/ParkingRecordMapper.java`

**Interfaces:**
- Produces: `ParkingSpaceMapper extends BaseMapper<ParkingSpace>`、`ParkingRecordMapper extends BaseMapper<ParkingRecord>`；`ParkingRecord` 含非持久化字段 `spaceNo`（`@TableField(exist = false)`）。

- [ ] **Step 1: 写入 ParkingSpace**

```java
package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("parking_space")
public class ParkingSpace {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String spaceNo;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSpaceNo() { return spaceNo; }
    public void setSpaceNo(String spaceNo) { this.spaceNo = spaceNo; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
```

- [ ] **Step 2: 写入 ParkingRecord**

```java
package com.parking.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("parking_record")
public class ParkingRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String plateNo;
    private Long spaceId;
    private String entryTime;
    private String exitTime;
    private Integer durationMinutes;
    private Double unitPrice;
    private Double fee;
    private Integer status;

    @TableField(exist = false)
    private String spaceNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPlateNo() { return plateNo; }
    public void setPlateNo(String plateNo) { this.plateNo = plateNo; }
    public Long getSpaceId() { return spaceId; }
    public void setSpaceId(Long spaceId) { this.spaceId = spaceId; }
    public String getEntryTime() { return entryTime; }
    public void setEntryTime(String entryTime) { this.entryTime = entryTime; }
    public String getExitTime() { return exitTime; }
    public void setExitTime(String exitTime) { this.exitTime = exitTime; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(Double unitPrice) { this.unitPrice = unitPrice; }
    public Double getFee() { return fee; }
    public void setFee(Double fee) { this.fee = fee; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getSpaceNo() { return spaceNo; }
    public void setSpaceNo(String spaceNo) { this.spaceNo = spaceNo; }
}
```

- [ ] **Step 3: 写入两个 Mapper**

```java
package com.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.parking.entity.ParkingSpace;

public interface ParkingSpaceMapper extends BaseMapper<ParkingSpace> {
}
```

```java
package com.parking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.parking.entity.ParkingRecord;

public interface ParkingRecordMapper extends BaseMapper<ParkingRecord> {
}
```

- [ ] **Step 4: 编译验证**

Run: `backend\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml -q -DskipTests package`
Expected: BUILD SUCCESS。

### Task 3: 业务层与全局异常处理

**Files:**
- Create: `backend/src/main/java/com/parking/service/ParkingService.java`
- Create: `backend/src/main/java/com/parking/common/GlobalExceptionHandler.java`

**Interfaces:**
- Produces: `ParkingService` 的方法 `listSpaces`、`addSpace`、`deleteSpace`、`entry`、`exit`、`listRecords`、`listInPark`、`sortedByDuration`、`deleteRecord`、`todayStats`。

- [ ] **Step 1: 写入 ParkingService**

```java
package com.parking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.parking.entity.ParkingRecord;
import com.parking.entity.ParkingSpace;
import com.parking.mapper.ParkingRecordMapper;
import com.parking.mapper.ParkingSpaceMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ParkingService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ParkingRecordMapper recordMapper;
    private final ParkingSpaceMapper spaceMapper;

    public ParkingService(ParkingRecordMapper recordMapper, ParkingSpaceMapper spaceMapper) {
        this.recordMapper = recordMapper;
        this.spaceMapper = spaceMapper;
    }

    public List<ParkingSpace> listSpaces() {
        return spaceMapper.selectList(null);
    }

    public ParkingSpace addSpace(String spaceNo) {
        String no = normalizeNo(spaceNo);
        if (no.isBlank()) {
            throw new IllegalArgumentException("车位号不能为空");
        }
        Long count = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>()
                .eq(ParkingSpace::getSpaceNo, no));
        if (count > 0) {
            throw new IllegalArgumentException("车位号已存在");
        }
        ParkingSpace space = new ParkingSpace();
        space.setSpaceNo(no);
        space.setStatus(0);
        spaceMapper.insert(space);
        return space;
    }

    public void deleteSpace(Long id) {
        ParkingSpace space = spaceMapper.selectById(id);
        if (space == null) {
            throw new IllegalArgumentException("车位不存在");
        }
        if (space.getStatus() == 1) {
            throw new IllegalArgumentException("车位被占用，不能删除");
        }
        spaceMapper.deleteById(id);
    }

    public ParkingRecord entry(String plateNo, Long spaceId, String entryTime) {
        String plate = normalizePlate(plateNo);
        if (!isValidPlate(plate)) {
            throw new IllegalArgumentException("车牌号格式不正确");
        }
        Long inPark = recordMapper.selectCount(new LambdaQueryWrapper<ParkingRecord>()
                .eq(ParkingRecord::getPlateNo, plate)
                .eq(ParkingRecord::getStatus, 0));
        if (inPark > 0) {
            throw new IllegalArgumentException("该车牌号的车辆已在场内");
        }
        ParkingSpace space = spaceMapper.selectById(spaceId);
        if (space == null || space.getStatus() == 1) {
            throw new IllegalArgumentException("车位不存在或已被占用");
        }
        String time = entryTime == null || entryTime.isBlank()
                ? LocalDateTime.now().format(FORMAT)
                : parseTime(entryTime);

        ParkingRecord record = new ParkingRecord();
        record.setPlateNo(plate);
        record.setSpaceId(spaceId);
        record.setEntryTime(time);
        record.setDurationMinutes(0);
        record.setUnitPrice(0.0);
        record.setFee(0.0);
        record.setStatus(0);
        recordMapper.insert(record);

        space.setStatus(1);
        spaceMapper.updateById(space);
        return record;
    }

    public ParkingRecord exit(Long recordId, double unitPrice) {
        if (unitPrice <= 0) {
            throw new IllegalArgumentException("单价必须大于0");
        }
        ParkingRecord record = recordMapper.selectById(recordId);
        if (record == null || record.getStatus() == 1) {
            throw new IllegalArgumentException("记录不存在或车辆已出场");
        }
        LocalDateTime start = LocalDateTime.parse(record.getEntryTime(), FORMAT);
        LocalDateTime end = LocalDateTime.now();
        long minutes = Math.max(1, ChronoUnit.MINUTES.between(start, end));
        int hours = (int) Math.ceil(minutes / 60.0);
        BigDecimal fee = BigDecimal.valueOf(unitPrice)
                .multiply(BigDecimal.valueOf(hours))
                .setScale(2, RoundingMode.HALF_UP);

        record.setExitTime(end.format(FORMAT));
        record.setDurationMinutes((int) minutes);
        record.setUnitPrice(round2(unitPrice));
        record.setFee(fee.doubleValue());
        record.setStatus(1);
        recordMapper.updateById(record);

        ParkingSpace space = spaceMapper.selectById(record.getSpaceId());
        if (space != null) {
            space.setStatus(0);
            spaceMapper.updateById(space);
        }
        return record;
    }

    public List<ParkingRecord> listRecords(String plateNo) {
        LambdaQueryWrapper<ParkingRecord> wrapper = new LambdaQueryWrapper<>();
        if (plateNo != null && !plateNo.isBlank()) {
            wrapper.like(ParkingRecord::getPlateNo, normalizePlate(plateNo));
        }
        wrapper.orderByDesc(ParkingRecord::getId);
        return fillSpaceNo(recordMapper.selectList(wrapper));
    }

    public List<ParkingRecord> listInPark() {
        List<ParkingRecord> list = recordMapper.selectList(new LambdaQueryWrapper<ParkingRecord>()
                .eq(ParkingRecord::getStatus, 0)
                .orderByDesc(ParkingRecord::getId));
        return fillSpaceNo(list);
    }

    public List<ParkingRecord> sortedByDuration() {
        List<ParkingRecord> list = recordMapper.selectList(null);
        list.sort(Comparator.comparingInt(r -> r.getDurationMinutes() == null ? 0 : r.getDurationMinutes()));
        java.util.Collections.reverse(list);
        return fillSpaceNo(list);
    }

    public void deleteRecord(Long id) {
        ParkingRecord record = recordMapper.selectById(id);
        if (record == null) {
            throw new IllegalArgumentException("记录不存在");
        }
        if (record.getStatus() == 0) {
            ParkingSpace space = spaceMapper.selectById(record.getSpaceId());
            if (space != null) {
                space.setStatus(0);
                spaceMapper.updateById(space);
            }
        }
        recordMapper.deleteById(id);
    }

    public Map<String, Object> todayStats() {
        String today = LocalDate.now().toString();
        double sum = 0;
        for (ParkingRecord r : recordMapper.selectList(null)) {
            if (r.getStatus() == 1 && r.getExitTime() != null && r.getExitTime().startsWith(today)) {
                sum += r.getFee() == null ? 0 : r.getFee();
            }
        }
        long total = spaceMapper.selectCount(null);
        long free = spaceMapper.selectCount(new LambdaQueryWrapper<ParkingSpace>().eq(ParkingSpace::getStatus, 0));
        long inPark = recordMapper.selectCount(new LambdaQueryWrapper<ParkingRecord>().eq(ParkingRecord::getStatus, 0));
        Map<String, Object> stats = new HashMap<>();
        stats.put("todaySum", round2(sum));
        stats.put("inParkCount", inPark);
        stats.put("freeCount", free);
        stats.put("totalCount", total);
        return stats;
    }

    private List<ParkingRecord> fillSpaceNo(List<ParkingRecord> list) {
        Map<Long, String> spaceNames = new HashMap<>();
        for (ParkingSpace s : spaceMapper.selectList(null)) {
            spaceNames.put(s.getId(), s.getSpaceNo());
        }
        for (ParkingRecord r : list) {
            r.setSpaceNo(spaceNames.getOrDefault(r.getSpaceId(), "-"));
        }
        return list;
    }

    private String normalizePlate(String plateNo) {
        return plateNo == null ? "" : plateNo.trim().toUpperCase();
    }

    private String normalizeNo(String spaceNo) {
        return spaceNo == null ? "" : spaceNo.trim().toUpperCase();
    }

    private boolean isValidPlate(String plate) {
        return plate.matches("[\\u4e00-\\u9fa5A-Z0-9]{5,8}");
    }

    private String parseTime(String time) {
        try {
            return LocalDateTime.parse(time.trim(), FORMAT).format(FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("入场时间格式应为 yyyy-MM-dd HH:mm");
        }
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
```

- [ ] **Step 2: 写入全局异常处理器**

```java
package com.parking.common;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public Result handleBadRequest(IllegalArgumentException e) {
        return Result.fail(e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public Result handleError(Exception e) {
        return new Result(500, "服务器错误：" + e.getMessage(), null);
    }
}
```

- [ ] **Step 3: 编译验证**

Run: `backend\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml -q -DskipTests package`
Expected: BUILD SUCCESS。

### Task 4: 控制层与接口

**Files:**
- Create: `backend/src/main/java/com/parking/controller/ParkingController.java`

- [ ] **Step 1: 写入 ParkingController**

```java
package com.parking.controller;

import com.parking.common.Result;
import com.parking.service.ParkingService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ParkingController {
    private final ParkingService service;

    public ParkingController(ParkingService service) {
        this.service = service;
    }

    @GetMapping("/spaces")
    public Result spaces() {
        return Result.ok("查询成功", service.listSpaces());
    }

    @PostMapping("/spaces")
    public Result addSpace(@RequestBody Map<String, String> body) {
        return Result.ok("新增成功", service.addSpace(body.get("spaceNo")));
    }

    @DeleteMapping("/spaces/{id}")
    public Result deleteSpace(@PathVariable Long id) {
        service.deleteSpace(id);
        return Result.ok("删除成功", null);
    }

    @PostMapping("/entry")
    public Result entry(@RequestBody Map<String, Object> body) {
        String plateNo = String.valueOf(body.get("plateNo"));
        Long spaceId = Long.valueOf(String.valueOf(body.get("spaceId")));
        String entryTime = body.get("entryTime") == null ? "" : String.valueOf(body.get("entryTime"));
        return Result.ok("入场登记成功", service.entry(plateNo, spaceId, entryTime));
    }

    @PostMapping("/exit")
    public Result exit(@RequestBody Map<String, Object> body) {
        Long recordId = Long.valueOf(String.valueOf(body.get("recordId")));
        double unitPrice = Double.parseDouble(String.valueOf(body.get("unitPrice")));
        return Result.ok("出场计费完成", service.exit(recordId, unitPrice));
    }

    @GetMapping("/records")
    public Result records(@RequestParam(required = false) String plateNo) {
        return Result.ok("查询成功", service.listRecords(plateNo));
    }

    @GetMapping("/records/in-park")
    public Result inPark() {
        return Result.ok("查询成功", service.listInPark());
    }

    @GetMapping("/records/sorted")
    public Result sorted() {
        return Result.ok("查询成功", service.sortedByDuration());
    }

    @DeleteMapping("/records/{id}")
    public Result deleteRecord(@PathVariable Long id) {
        service.deleteRecord(id);
        return Result.ok("删除成功", null);
    }

    @GetMapping("/stats/today")
    public Result stats() {
        return Result.ok("统计成功", service.todayStats());
    }
}
```

- [ ] **Step 2: 编译并启动验证接口**

Run: `backend\.tools\apache-maven-3.9.9\bin\mvn.cmd -f backend\pom.xml -q -DskipTests package`
Expected: BUILD SUCCESS。随后启动后端，用 curl 依次验证 `/api/spaces`、`/api/entry`、`/api/records/in-park`、`/api/exit`、`/api/stats/today` 返回 `code=200`。

### Task 5: 前端工程与页面

**Files:**
- Create: `frontend/package.json`
- Create: `frontend/vite.config.js`
- Create: `frontend/index.html`
- Create: `frontend/src/main.js`
- Create: `frontend/src/api.js`
- Create: `frontend/src/App.vue`

- [ ] **Step 1: 写入 package.json、vite.config.js、index.html、main.js、api.js**

```json
{
  "name": "parking-frontend",
  "private": true,
  "version": "1.0.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vite build",
    "preview": "vite preview"
  },
  "dependencies": {
    "axios": "^1.7.9",
    "element-plus": "^2.9.3",
    "vue": "^3.5.13"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.2.1",
    "vite": "^6.0.7"
  }
}
```

```js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
```

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>车辆停放收费管理系统</title>
</head>
<body>
  <div id="app"></div>
  <script type="module" src="/src/main.js"></script>
</body>
</html>
```

```js
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'

createApp(App).use(ElementPlus).mount('#app')
```

```js
import axios from 'axios'
import { ElMessage } from 'element-plus'

const api = axios.create({ baseURL: '/api', timeout: 10000 })

api.interceptors.response.use(
  (res) => res.data,
  (err) => {
    ElMessage.error(err.response?.data?.message || '请求失败')
    return Promise.reject(err)
  }
)

export default api
```

- [ ] **Step 2: 写入 App.vue**

```vue
<template>
  <el-container class="app">
    <el-header class="header">车辆停放收费管理系统</el-header>
    <el-main>
      <el-tabs v-model="tab">
        <el-tab-pane label="车辆入场" name="entry">
          <el-form :inline="true">
            <el-form-item label="空闲车位">
              <el-select v-model="entry.spaceId" placeholder="选择车位">
                <el-option v-for="s in freeSpaces" :key="s.id" :label="s.spaceNo" :value="s.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="车牌号">
              <el-input v-model="entry.plateNo" placeholder="赣A12345" style="width:160px" />
            </el-form-item>
            <el-form-item label="入场时间">
              <el-input v-model="entry.entryTime" placeholder="留空为当前时间" style="width:170px" />
            </el-form-item>
            <el-button type="primary" @click="doEntry">登记入场</el-button>
          </el-form>
          <el-table :data="inPark" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="车辆出场" name="exit">
          <el-form :inline="true">
            <el-form-item label="在场车辆">
              <el-select v-model="exit.recordId" placeholder="选择车辆" style="width:260px">
                <el-option v-for="r in inPark" :key="r.id" :label="`${r.plateNo}（${r.spaceNo}）`" :value="r.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="单价(元/小时)">
              <el-input-number v-model="exit.unitPrice" :min="0.1" :step="0.5" />
            </el-form-item>
            <el-button type="primary" @click="doExit">确认出场</el-button>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="记录查询" name="query">
          <el-form :inline="true">
            <el-form-item label="车牌号">
              <el-input v-model="query.plateNo" placeholder="模糊查询" style="width:180px" />
            </el-form-item>
            <el-button type="primary" @click="loadRecords">查询</el-button>
            <el-button @click="query.plateNo=''; loadRecords()">全部</el-button>
          </el-form>
          <el-table :data="records" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
            <el-table-column prop="exitTime" label="出场时间" />
            <el-table-column prop="durationMinutes" label="时长(分钟)" />
            <el-table-column prop="fee" label="费用(元)" />
            <el-table-column label="操作" width="90">
              <template #default="scope">
                <el-button link type="danger" @click="deleteRecord(scope.row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="统计与排序" name="stats">
          <el-descriptions :column="4" border style="margin-bottom:16px">
            <el-descriptions-item label="今日收费总额">{{ stats.todaySum }} 元</el-descriptions-item>
            <el-descriptions-item label="在场车辆">{{ stats.inParkCount }}</el-descriptions-item>
            <el-descriptions-item label="空闲车位">{{ stats.freeCount }}</el-descriptions-item>
            <el-descriptions-item label="总车位数">{{ stats.totalCount }}</el-descriptions-item>
          </el-descriptions>
          <el-button type="primary" @click="loadSorted">按停放时长排序</el-button>
          <el-table :data="sorted" border>
            <el-table-column prop="plateNo" label="车牌号" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column prop="entryTime" label="入场时间" />
            <el-table-column prop="exitTime" label="出场时间" />
            <el-table-column prop="durationMinutes" label="时长(分钟)" />
            <el-table-column prop="fee" label="费用(元)" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="车位管理" name="space">
          <el-form :inline="true">
            <el-form-item label="车位号">
              <el-input v-model="spaceNo" placeholder="如 A01" style="width:140px" />
            </el-form-item>
            <el-button type="primary" @click="addSpace">新增车位</el-button>
          </el-form>
          <el-table :data="spaces" border>
            <el-table-column prop="id" label="编号" width="70" />
            <el-table-column prop="spaceNo" label="车位号" />
            <el-table-column label="状态">
              <template #default="scope">{{ scope.row.status === 0 ? '空闲' : '占用' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="scope">
                <el-button link type="danger" :disabled="scope.row.status === 1" @click="deleteSpace(scope.row.id)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-main>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from './api'

const tab = ref('entry')
const spaces = ref([])
const inPark = ref([])
const records = ref([])
const sorted = ref([])
const stats = ref({ todaySum: 0, inParkCount: 0, freeCount: 0, totalCount: 0 })
const spaceNo = ref('')
const entry = ref({ spaceId: null, plateNo: '', entryTime: '' })
const exit = ref({ recordId: null, unitPrice: 5 })
const query = ref({ plateNo: '' })

const freeSpaces = computed(() => spaces.value.filter(s => s.status === 0))

async function loadSpaces() { spaces.value = (await api.get('/spaces')).data }
async function loadInPark() { inPark.value = (await api.get('/records/in-park')).data }
async function loadRecords() { records.value = (await api.get('/records', { params: { plateNo: query.value.plateNo || undefined } })).data }
async function loadSorted() { sorted.value = (await api.get('/records/sorted')).data }
async function loadStats() { stats.value = (await api.get('/stats/today')).data }

async function doEntry() {
  if (!entry.value.spaceId || !entry.value.plateNo) return ElMessage.warning('请选择车位并填写车牌号')
  await api.post('/entry', entry.value)
  ElMessage.success('入场登记成功')
  entry.value.plateNo = ''
  await Promise.all([loadSpaces(), loadInPark()])
}

async function doExit() {
  if (!exit.value.recordId) return ElMessage.warning('请选择在场车辆')
  const data = await api.post('/exit', exit.value)
  ElMessage.success(`计费完成：停放 ${data.data.durationMinutes} 分钟，费用 ${data.data.fee} 元`)
  await Promise.all([loadSpaces(), loadInPark(), loadStats()])
}

async function deleteRecord(id) {
  await ElMessageBox.confirm('确认删除该记录吗？', '提示')
  await api.delete(`/records/${id}`)
  ElMessage.success('删除成功')
  await Promise.all([loadRecords(), loadInPark(), loadSpaces(), loadStats()])
}

async function addSpace() {
  if (!spaceNo.value.trim()) return ElMessage.warning('请输入车位号')
  await api.post('/spaces', { spaceNo: spaceNo.value })
  ElMessage.success('新增成功')
  spaceNo.value = ''
  await loadSpaces()
}

async function deleteSpace(id) {
  await ElMessageBox.confirm('确认删除该车位吗？', '提示')
  await api.delete(`/spaces/${id}`)
  ElMessage.success('删除成功')
  await Promise.all([loadSpaces(), loadStats()])
}

onMounted(async () => {
  await Promise.all([loadSpaces(), loadInPark(), loadRecords(), loadStats()])
})
</script>

<style>
.app { max-width: 1080px; margin: 0 auto; }
.header { font-size: 20px; font-weight: bold; line-height: 60px; color: #1f4e9c; }
</style>
```

- [ ] **Step 3: 安装依赖并构建验证**

Run: `cd frontend && npm install`
Run: `npm run build`
Expected: 构建成功，无报错。

### Task 6: 启动脚本与 README

**Files:**
- Create: `start-backend.bat`
- Create: `start-frontend.bat`
- Create: `README.md`

- [ ] **Step 1: 写入 start-backend.bat**

```bat
@echo off
setlocal
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Java\jdk-25.0.5.1"
set "PATH=%JAVA_HOME%\bin;%~dp0.tools\apache-maven-3.9.9\bin;%PATH%"
cd backend
mvn spring-boot:run
pause
```

- [ ] **Step 2: 写入 start-frontend.bat**

```bat
@echo off
setlocal
cd /d "%~dp0frontend"
if not exist node_modules call npm install
call npm run dev
pause
```

- [ ] **Step 3: 写入 README.md**

```markdown
# 车辆停放收费管理系统

Spring Boot 3 + MyBatis-Plus + MySQL 后端，Vue 3 + Vite + Element Plus 前端。

## 运行

1. 确保本机 MySQL 已启动，账号 root/123456。
2. 双击 `start-backend.bat` 启动后端（8080）。
3. 双击 `start-frontend.bat` 启动前端（5173）。
4. 浏览器访问 http://localhost:5173/。

## 功能

车辆入场、出场计费、车牌查询、删除记录、在场车辆、当日统计、时长排序、同车牌防重复、车位管理。
```

- [ ] **Step 4: 端到端联调验证**

同时启动前后端，浏览器或接口工具走完整流程：新增车位 → 入场占用车位 → 同车牌重复入场被拒 → 出场算费并释放车位 → 统计与排序正确 → 删除空闲车位。
