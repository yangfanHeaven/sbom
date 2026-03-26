# SBOM 供应链管理平台 - 项目规格说明书

## 1. 项目概述

**项目名称**: SBOM Supply Chain Management Platform  
**项目类型**: Web 应用 (前后端分离)  
**核心功能**: 管理软件物料清单 (SBOM) 数据，支持多种格式导入导出，漏洞分析，依赖可视化  
**目标用户**: 开发团队、安全工程师、项目经理

---

## 2. 技术架构

### 2.1 技术栈

| 层级 | 技术选型 |
|------|---------|
| 前端 | Vue 3 + Element Plus + ECharts |
| 后端 | Spring Boot 3.x + Spring Security |
| 数据库 | MySQL 8.0 |
| 构建工具 | Maven + Vite |

### 2.2 系统架构

```
┌─────────────────────────────────────────────────────────┐
│                    Vue.js Frontend                      │
│  (SPA - Dashboard, SBOM Manager, Analysis, Settings)   │
└────────────────────────┬────────────────────────────────┘
                         │ REST API (JSON)
┌────────────────────────┴────────────────────────────────┐
│                  Spring Boot Backend                    │
│  - SBOM Controller (CRUD)                               │
│  - Import/Export Service (SPDX, CycloneDX, SWID)        │
│  - Vulnerability Service                                 │
│  - Dependency Visualization Service                     │
│  - Authentication & Authorization                       │
└────────────────────────┬────────────────────────────────┘
                         │
┌────────────────────────┴────────────────────────────────┐
│                      MySQL Database                      │
│  - users, sbom_records, components, vulnerabilities      │
└─────────────────────────────────────────────────────────┘
```

---

## 3. 功能模块

### 3.1 用户认证与权限

- **用户注册/登录**: JWT Token 认证
- **角色管理**: ADMIN, USER, VIEWER
- **权限控制**: 基于角色的 API 访问控制

### 3.2 SBOM 数据管理

- **创建 SBOM**: 手动填写或导入文件
- **查看 SBOM**: 列表展示 + 详情查看
- **编辑 SBOM**: 修改元数据和组件
- **删除 SBOM**: 软删除 + 彻底删除
- **版本管理**: 支持历史版本

### 3.3 导入/导出功能

| 格式 | 导入 | 导出 |
|------|------|------|
| SPDX | ✅ | ✅ |
| CycloneDX | ✅ | ✅ |
| SWID | ✅ | ✅ |
| JSON | ✅ | ✅ |

### 3.4 漏洞关联分析

- **CVE 查询**: 关联组件版本与已知漏洞
- **漏洞报告**: 生成漏洞分析报告
- **风险评分**: 基于 CVSS 评分

### 3.5 依赖关系可视化

- **树形视图**: 展示依赖层级结构
- **关系图**: 使用 ECharts 绘制依赖关系图
- **路径追踪**: 追踪组件依赖路径

---

## 4. 数据库设计

### 4.1 核心表结构

```sql
-- 用户表
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    role VARCHAR(20) DEFAULT 'USER',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- SBOM 记录表
CREATE TABLE sbom_records (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    version VARCHAR(50),
    format VARCHAR(20), -- SPDX, CycloneDX, SWID
    description TEXT,
    creator_id BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (creator_id) REFERENCES users(id)
);

-- 组件表
CREATE TABLE components (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sbom_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    version VARCHAR(100),
    supplier VARCHAR(255),
    license VARCHAR(100),
    description TEXT,
    purl VARCHAR(255), -- Package URL
    cpe VARCHAR(255),  -- Common Platform Enumeration
    FOREIGN KEY (sbom_id) REFERENCES sbom_records(id) ON DELETE CASCADE
);

-- 依赖关系表
CREATE TABLE dependencies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sbom_id BIGINT NOT NULL,
    source_component_id BIGINT,
    target_component_id BIGINT,
    dependency_type VARCHAR(50),
    FOREIGN KEY (sbom_id) REFERENCES sbom_records(id) ON DELETE CASCADE,
    FOREIGN KEY (source_component_id) REFERENCES components(id),
    FOREIGN KEY (target_component_id) REFERENCES components(id)
);

-- 漏洞表
CREATE TABLE vulnerabilities (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    component_id BIGINT NOT NULL,
    cve_id VARCHAR(50),
    cvss_score DECIMAL(3,1),
    severity VARCHAR(20),
    description TEXT,
    fixed_version VARCHAR(50),
    FOREIGN KEY (component_id) REFERENCES components(id) ON DELETE CASCADE
);
```

---

## 5. API 接口设计

### 5.1 认证接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/auth/register | 用户注册 |
| POST | /api/auth/login | 用户登录 |
| GET | /api/auth/me | 获取当前用户信息 |

### 5.2 SBOM 接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/sbom | 获取 SBOM 列表 |
| POST | /api/sbom | 创建 SBOM |
| GET | /api/sbom/{id} | 获取 SBOM 详情 |
| PUT | /api/sbom/{id} | 更新 SBOM |
| DELETE | /api/sbom/{id} | 删除 SBOM |

### 5.3 导入/导出接口

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /api/sbom/import | 导入 SBOM 文件 |
| GET | /api/sbom/{id}/export?format={format} | 导出 SBOM |

### 5.4 漏洞分析接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/sbom/{id}/vulnerabilities | 获取 SBOM 漏洞列表 |
| GET | /api/components/{id}/vulnerabilities | 获取组件漏洞列表 |

### 5.5 可视化接口

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/sbom/{id}/dependency-tree | 获取依赖树数据 |
| GET | /api/sbom/{id}/dependency-graph | 获取依赖图数据 |

---

## 6. 前端页面设计

### 6.1 页面结构

```
├── 登录/注册页
├── 主布局
│   ├── 侧边栏导航
│   │   ├── 仪表盘
│   │   ├── SBOM 管理
│   │   ├── 漏洞分析
│   │   ├── 依赖可视化
│   │   └── 系统设置
│   └── 主内容区
```

### 6.2 核心页面

1. **登录页**: 用户登录表单
2. **仪表盘**: 统计数据、图表展示
3. **SBOM 列表**: 表格展示 + 操作按钮
4. **SBOM 详情**: 元数据 + 组件列表
5. **漏洞分析**: 漏洞列表 + 风险评分
6. **依赖可视化**: 树形/图形式依赖展示
7. **用户管理**: 用户列表 + 权限设置

---

## 7. 验收标准

### 7.1 功能验收

- [ ] 用户可以注册、登录、登出
- [ ] 用户可以创建、查看、编辑、删除 SBOM
- [ ] 支持 SPDX、CycloneDX、SWID 格式导入导出
- [ ] 可以查看组件关联的漏洞信息
- [ ] 依赖关系以可视化方式展示

### 7.2 性能要求

- 页面加载时间 < 3秒
- API 响应时间 < 500ms
- 支持 1000+ 条记录分页查询

### 7.3 安全要求

- 密码加密存储
- JWT Token 过期机制
- API 权限控制

---

## 8. 项目目录结构

```
sbom-platform/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/
│   │   └── com/sbom/
│   │       ├── controller/ # 控制器
│   │       ├── service/    # 业务逻辑
│   │       ├── repository/ # 数据访问
│   │       ├── entity/     # 实体类
│   │       └── config/     # 配置类
│   └── pom.xml
├── frontend/               # Vue.js 前端
│   ├── src/
│   │   ├── components/    # 组件
│   │   ├── views/         # 页面
│   │   ├── router/        # 路由
│   │   ├── api/           # API 调用
│   │   └── stores/        # 状态管理
│   └── package.json
└── README.md
```