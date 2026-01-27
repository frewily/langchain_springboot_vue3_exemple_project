# 通用后台管理系统

基于 **Vue3 + Element Plus + Spring Boot + MyBatis** 的前后端分离后台管理系统模板。

## 项目结构

```
zhognxiaoxue/
├── backend/                      # 后端项目 (Spring Boot)
│   ├── src/main/java/com/admin/
│   │   ├── config/              # 配置类 (CORS等)
│   │   ├── controller/          # REST控制器
│   │   ├── dto/                 # 数据传输对象
│   │   ├── entity/              # 实体类
│   │   ├── mapper/              # MyBatis Mapper接口
│   │   ├── service/             # 业务逻辑层
│   │   └── util/                # 工具类 (JWT等)
│   └── src/main/resources/
│       ├── application.yml      # 应用配置
│       ├── schema.sql           # 数据库表结构
│       └── data.sql             # 初始化数据
│
├── frontend/                     # 前端项目 (Vue3)
│   ├── src/
│   │   ├── api/                 # API接口封装
│   │   ├── assets/              # 静态资源
│   │   ├── layout/              # 布局组件
│   │   ├── router/              # 路由配置
│   │   ├── stores/              # Pinia状态管理
│   │   ├── styles/              # 全局样式
│   │   └── views/               # 页面组件
│   ├── package.json
│   └── vite.config.js
│
├── .gitignore                    # Git忽略配置
└── README.md                     # 项目说明
```

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| **前端框架** | Vue 3 | 组合式API (Composition API) |
| **UI组件库** | Element Plus | Vue 3专用UI库 |
| **构建工具** | Vite 5 | 快速热更新 |
| **路由** | Vue Router 4 | 路由守卫、动态路由 |
| **状态管理** | Pinia | 轻量级状态管理 |
| **HTTP客户端** | Axios | 请求/响应拦截器 |
| **CSS预处理** | Sass | 嵌套样式、变量 |
| **后端框架** | Spring Boot 3.2 | Java 17+ |
| **ORM框架** | MyBatis | 注解式SQL |
| **数据库** | H2 / MySQL | 开发用H2，生产用MySQL |
| **认证** | JWT | 无状态Token认证 |

## 快速开始

### 环境要求

- **Node.js** >= 18
- **Java** >= 17
- **Maven** >= 3.8

### 1. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务: http://localhost:8080

### 2. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端服务: http://localhost:3000

### 演示账号

| 用户名 | 密码 | 角色 |
|--------|------|------|
| admin | admin123 | 超级管理员 |
| user | user123 | 普通用户 |

## 功能模块

### 已实现

| 模块 | 功能 |
|------|------|
| **登录认证** | JWT登录、Token刷新、登出 |
| **首页** | 欢迎面板、时段问候语 |
| **用户管理** | 列表、搜索、新增、编辑、删除 |
| **角色管理** | 列表、新增、编辑、删除 |
| **菜单管理** | 树形列表、新增、编辑、删除 |
| **布局** | 可折叠侧边栏、面包屑导航、用户下拉菜单 |

### 待扩展

- [ ] 权限控制 (RBAC)
- [ ] 数据字典
- [ ] 操作日志
- [ ] 文件上传
- [ ] 数据导出

## 配置说明

### 数据库配置

**开发环境 (H2内存库)**：默认配置，无需修改

**生产环境 (MySQL)**：修改 `backend/src/main/resources/application.yml`

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/admin_db?useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: your_password
  sql:
    init:
      mode: never  # 关闭自动初始化
```

### JWT配置

```yaml
jwt:
  secret: your_base64_encoded_secret_key  # 至少32字节
  expiration: 86400000                     # 过期时间(毫秒)，默认24小时
```

### 前端代理配置

`frontend/vite.config.js` 中配置API代理：

```javascript
server: {
  port: 3000,
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

## API接口

| 模块 | 方法 | 路径 | 说明 |
|------|------|------|------|
| 认证 | POST | /api/auth/login | 登录 |
| 认证 | GET | /api/auth/info | 获取用户信息 |
| 认证 | POST | /api/auth/logout | 登出 |
| 用户 | GET | /api/user/list | 用户列表 |
| 用户 | POST | /api/user | 新增用户 |
| 用户 | PUT | /api/user | 更新用户 |
| 用户 | DELETE | /api/user/{id} | 删除用户 |
| 角色 | GET | /api/role/list | 角色列表 |
| 菜单 | GET | /api/menu/tree | 菜单树 |

## 界面风格

- **侧边栏**：深蓝色 (#304156)
- **主内容区**：浅灰白 (#f0f2f5)
- **主题色**：Element Plus默认蓝 (#409EFF)
- **布局**：左侧固定菜单 + 顶部导航栏 + 主内容区

## License

MIT
