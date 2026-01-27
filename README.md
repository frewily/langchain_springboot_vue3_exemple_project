# Vue3 Element Admin 管理系统

一个基于 Vue3 + Element Plus + Spring Boot + MyBatis 的后台管理系统。

## 项目结构

```
├── backend/                  # 后端项目
│   ├── src/main/java/com/admin/
│   │   ├── config/          # 配置类
│   │   ├── controller/      # 控制器
│   │   ├── dto/             # 数据传输对象
│   │   ├── entity/          # 实体类
│   │   ├── mapper/          # MyBatis Mapper
│   │   ├── service/         # 服务层
│   │   └── util/            # 工具类
│   └── src/main/resources/
│       ├── application.yml  # 配置文件
│       ├── schema.sql       # 数据库结构
│       └── data.sql         # 初始数据
│
├── frontend/                 # 前端项目
│   ├── src/
│   │   ├── api/             # API接口
│   │   ├── assets/          # 静态资源
│   │   ├── layout/          # 布局组件
│   │   ├── router/          # 路由配置
│   │   ├── stores/          # Pinia状态管理
│   │   ├── styles/          # 全局样式
│   │   └── views/           # 页面组件
│   ├── package.json
│   └── vite.config.js
```

## 技术栈

### 前端
- **Vue 3** - 渐进式JavaScript框架
- **Element Plus** - Vue 3 UI组件库
- **Vite** - 下一代前端构建工具
- **Vue Router** - 官方路由管理器
- **Pinia** - Vue状态管理
- **Axios** - HTTP客户端
- **ECharts** - 图表库
- **Sass** - CSS预处理器

### 后端
- **Spring Boot 3.2** - Java快速开发框架
- **MyBatis** - 持久层框架
- **H2 Database** - 内存数据库（开发环境）
- **MySQL** - 生产数据库（可配置）
- **JWT** - 身份认证
- **Lombok** - 简化代码

## 快速开始

### 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端服务默认运行在 http://localhost:8080

### 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端服务默认运行在 http://localhost:3000

## 演示账号

- 用户名: `admin`
- 密码: `admin123`

## 功能模块

- ✅ 登录/登出
- ✅ 仪表盘首页
- ✅ 用户管理
- ✅ 角色管理
- ✅ 菜单管理
- ✅ JWT身份认证
- ✅ 响应式侧边栏
- ✅ 面包屑导航

## 界面预览

系统采用深蓝色侧边栏 + 浅灰白主内容区的经典后台管理系统配色方案，主题色为青蓝色，整体风格简洁大方。

## 配置说明

### 数据库配置

默认使用H2内存数据库，如需使用MySQL，请修改 `backend/src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/admin_db?useSSL=false&serverTimezone=Asia/Shanghai
    username: your_username
    password: your_password
```

### JWT配置

修改 `application.yml` 中的JWT密钥：

```yaml
jwt:
  secret: your_secret_key_base64_encoded
  expiration: 86400000  # 24小时
```

## License

MIT
