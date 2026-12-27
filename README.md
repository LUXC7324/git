# 考研择校与备考辅助系统（学生端）

本科毕业设计项目。当前阶段完成 **学生端登录模块** 与 **个人中心与档案管理模块**：账号注册、账号密码登录、JWT 登录态、自动登录、退出登录；个人资料/头像/密码维护；考研档案与择校目标（保留历史版本）。

- 正式载体：微信小程序（uni-app + Vue3 编译到 `mp-weixin`）
- 联调/演示：H5（同一套 Vue3 代码）
- 后端：Spring Boot 3 + MyBatis-Plus + Spring Security + JWT
- 数据库：本地开发默认 MySQL；H2 仅用于自动化测试

> 当前实现“登录/注册 + 首页 + 个人中心与档案管理”。择校推荐、AI 学习计划、题库、课程信息、社区等模块将在后续迭代中实现。

## 一、项目结构

```text
毕业设计/
├─ kaoyan-backend/                  Spring Boot 后端
│  ├─ src/main/java/com/kaoyan/
│  │  ├─ auth/                      登录、注册、JWT、过滤器
│  │  ├─ config/                    Spring Security、种子账号
│  │  ├─ common/                    统一返回、业务异常、全局异常处理
│  │  ├─ profile/                   个人资料、修改密码、头像上传
│  │  ├─ archive/                   考研档案、择校目标与历史版本
│  │  └─ user/                      用户实体、Mapper、DTO
│  ├─ src/main/resources/
│  │  ├─ application.yml            公共配置（端口 8080、JWT 等）
│  │  ├─ application-dev.yml        H2 备用配置
│  │  ├─ application-mysql.yml      MySQL 配置（默认激活）
│  │  ├─ application-test.yml       测试配置
│  │  └─ schema.sql                 建表脚本
│  ├─ src/test/.../AuthIntegrationTest.java
│  └─ pom.xml
├─ kaoyan-student/                  uni-app Vue3 学生端
│  ├─ src/pages/login/login.vue     登录页
│  ├─ src/pages/register/register.vue 注册页
│  ├─ src/pages/index/index.vue     登录后首页
│  ├─ src/pages/profile/profile.vue 个人中心（昵称、头像、密码）
│  ├─ src/pages/archive/archive.vue 考研档案
│  ├─ src/pages/goal/goal.vue       择校目标与历史版本
│  ├─ src/api/auth.js               认证接口
│  ├─ src/api/profile.js            个人中心接口
│  ├─ src/api/archive.js            档案与目标接口
│  ├─ src/utils/request.js          统一请求封装
│  ├─ src/utils/auth.js             登录态存储
│  ├─ src/utils/format.js           日期、时长、档案完整度格式化
│  ├─ src/config.js                 后端地址
│  ├─ src/pages.json                页面路由
│  └─ package.json
└─ 考研择校与备考辅助系统功能文档.docx / .txt
```

## 二、已实现功能

### 学生端

| 功能 | 说明 |
| --- | --- |
| 注册 | 用户名 3–20 位、密码至少 6 位、昵称选填；注册成功自动登录 |
| 登录 | 用户名 + 密码登录；错误密码给出提示 |
| 登录态 | JWT 存本地，自动携带 `Authorization: Bearer <token>` |
| 自动登录 | 重新打开页面时校验 token 并刷新用户信息 |
| 路由保护 | 未登录访问首页自动回到登录页 |
| 首页 | 显示昵称、账号、角色、服务在线状态，以及后续功能占位 |
| 退出登录 | 二次确认后清理本地登录态，返回登录页 |
| 个人中心 | 修改昵称、头像（JPG/PNG/WEBP，≤2MB）、修改密码 |
| 考研档案 | 本科背景、英语/数学基础、目标专业与地区、备考日期、学习时长、是否跨考；实时显示完整度 |
| 择校目标 | 目标院校/专业/考试年份/分数/科目/每日时长；修改保留历史版本，展示当前版本和完整度 |

### 后端

- `POST /api/auth/register`：注册（只创建 `USER` 角色）
- `POST /api/auth/login`：登录，返回 JWT 和用户信息
- `GET /api/auth/me`：获取当前登录用户（需要 Bearer token）
- `POST /api/auth/logout`：退出（前端负责清理 token）
- `GET /api/profile`：获取当前用户资料
- `PUT /api/profile`：更新昵称
- `PUT /api/profile/password`：校验原密码并修改密码
- `POST /api/profile/avatar`：上传头像（multipart 字段名 `file`）
- `GET /api/archive`：获取档案、当前目标、目标历史及两个完整度
- `PUT /api/archive/profile`：保存考研档案
- `PUT /api/archive/goal`：保存择校目标（内容变化时生成新版本）
- 统一响应：`{ "code": 0, "message": "success", "data": ... }`
- 错误响应：同样结构，`code` 等于 HTTP 状态码
- 密码使用 BCrypt 加密；JWT 默认 168 小时过期
- 未登录访问受保护接口返回 401；密码错误返回 401；重复用户名返回 409

## 三、启动后端

要求：JDK 17+、Maven 3.9+、MySQL 8+。

默认连接本机 `kaoyan` 库（用户名默认 `root`，密码通过 `MYSQL_PASSWORD` 环境变量传入，仓库中不保存密码）。第一次运行前需要先创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS kaoyan CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

```powershell
cd kaoyan-backend

# 仓库不保存数据库密码，启动前先在当前终端设置（换成自己的本地密码）
$env:MYSQL_USERNAME = 'root'
$env:MYSQL_PASSWORD = '<你的本地 MySQL 密码>'

# 运行自动化测试
mvn test

# 打包（推荐启动方式）
mvn clean package -DskipTests

# 启动
java -jar target/kaoyan-backend-0.1.0.jar
```

后端地址：`http://localhost:8080`。

默认使用 MySQL（profile 为 `mysql`），启动时会自动执行 `schema.sql`，在不存在时创建 `sys_user` 表并写入演示账号。

H2 仅用于自动化测试；如需临时回退到 H2，可加 `--spring.profiles.active=dev` 启动（H2 数据文件为 `kaoyan-backend/kaoyan_dev.mv.db`）。

### 演示账号

| 角色 | 用户名 | 密码 |
| --- | --- | --- |
| 学生 | `student` | `123456` |
| 管理员（预留） | `admin` | `admin123` |

> 种子账号仅用于开发演示。生产环境应关闭 `app.auth.seed-admin` 并更换 `JWT_SECRET`。

### MySQL 配置说明

- 默认连接：`jdbc:mysql://localhost:3306/kaoyan?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true`
- 账号密码通过 `MYSQL_USERNAME`、`MYSQL_PASSWORD` 环境变量传入；本地开发可用自己的 MySQL 账号，部署环境应使用专用账号和强密码。
- 换一台机器运行时，需要先在 MySQL 中创建 `kaoyan` 库；`sys_user` 表和演示账号由应用启动时自动创建。

## 四、启动学生端

要求：Node.js 18+、npm。

```powershell
cd kaoyan-student

npm install

# H5 联调，默认 http://localhost:5173
npm run dev:h5

# 微信小程序开发
npm run dev:mp-weixin

# 构建微信小程序
npm run build:mp-weixin
```

构建产物：

- H5：`kaoyan-student/dist/build/h5`
- 微信小程序：`kaoyan-student/dist/build/mp-weixin`

### 微信开发者工具导入

1. 执行 `npm run build:mp-weixin`。
2. 打开微信开发者工具，导入 `kaoyan-student/dist/build/mp-weixin`。
3. 在 `src/manifest.json` 的 `mp-weixin.appid` 填入自己的小程序 AppID（没有可先用测试号）。
4. 本地联调时，在开发者工具中勾选“不校验合法域名、web-view（业务域名）、TLS 版本以及 HTTPS 证书”。

`src/config.js` 默认指向 `http://localhost:8080`。

- 微信开发者工具模拟器：一般可直接使用 localhost。
- 真机调试：把 `API_BASE_URL` 改成电脑的局域网 IP（如 `http://192.168.1.100:8080`），并确保手机和电脑在同一网络。
- 小程序正式上线时，后端接口必须使用 HTTPS 并配置合法域名。

## 五、接口调用示例

```powershell
# 登录
$body = '{"username":"student","password":"123456"}'
$res = Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/auth/login' `
  -ContentType 'application/json' -Body $body

# 获取当前用户
Invoke-RestMethod -Method Get -Uri 'http://localhost:8080/api/auth/me' `
  -Headers @{ Authorization = "Bearer $($res.data.token)" }
```

## 六、验证记录

- 后端 `AuthIntegrationTest`（3 个）与 `ProfileArchiveIntegrationTest`（3 个）共 6 个用例全部通过。
- 后端打包并实际启动成功，H2 种子账号创建成功。
- MySQL 9.3 已接入：创建 `kaoyan` 库，使用默认 `mysql` profile 启动成功，`sys_user` 表与演示账号自动创建，登录接口返回 JWT。
- H5 浏览器端到端实测通过：
  - 演示账号 `student / 123456` 登录 → 首页 → 退出登录 → 回到登录页
  - 未登录直接访问首页会被拦截并跳转登录页
  - 新用户注册 → 自动登录进入首页
  - 错误密码提示“用户名或密码错误”
  - 新用户退出后重新登录成功
- `npm run build:h5` 与 `npm run build:mp-weixin` 构建通过。
- 个人中心与档案模块 MySQL 联调通过：昵称/头像/密码修改、考研档案保存、择校目标保存与 v1/v2 历史版本均正常。
- 微信开发者工具内的真机预览尚未执行，需本机安装开发者工具后导入验证。

## 七、常见问题

### 1. `mvn spring-boot:run` 启动失败

在开发机上曾遇到 `ClassNotFoundException: com.kaoyan.KaoyanApplication`，改用“先 package 再 `java -jar`”的方式已验证可以启动。Windows PowerShell 中建议写成：

```powershell
java '-Dfile.encoding=UTF-8' -jar 'target\kaoyan-backend-0.1.0.jar'
```

### 2. H5 开发服务器提示文件监听 `EBUSY`

Windows 上 Vite 监听文件时偶尔会因临时文件被占用退出。重新执行 `npm run dev:h5` 即可；也可以先 `npm run build:h5`，再用任意静态服务器托管 `dist/build/h5`。

### 3. 访问接口提示“网络异常，请确认后端服务已启动”

先确认 `http://localhost:8080` 能访问，再检查 `kaoyan-student/src/config.js` 的 `API_BASE_URL`。真机调试不能使用 `localhost`。

## 八、后续计划

1. 学生端：考研画像 → 院校与专业数据 → AI 择校推荐 → AI 学习计划 → 题库与模考 → 学习资料与网络课程 → 社区 → 消息中心。
2. 管理员端 Web 后台：用户管理、院校数据、题库、课程资源、内容审核、AI 资源、系统权限与用户反馈。
3. 上线前：运行环境改用专用 MySQL 账号并更换强密码、替换默认 JWT 密钥、关闭演示账号、补齐 HTTPS/域名备案、隐私政策与内容审核。
