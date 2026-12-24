# 智企云 协同办公系统

## 界面预览

[查看审批演示（MP4，19 秒）](docs/preview/oa.mp4) · [直接打开视频](https://raw.githubusercontent.com/xuebaidada-bot/QA/main/docs/preview/oa.mp4)

以一笔差旅费报销为例，管理员从工作台进入待办列表，核对金额和事由，填写意见并通过审批，最后在审批记录中查看处理时间和意见。截图和视频来自项目的 Vue 前端，接口使用模拟数据。

![智企云工作台，包含快捷申请、待办统计和最新公告](docs/preview/dashboard.png)

| 待我审批 | 填写审批意见 | 查看流程记录 |
| :---: | :---: | :---: |
| [![待审批单据列表](docs/preview/pending.png)](docs/preview/pending.png) | [![差旅费报销审批详情](docs/preview/review.png)](docs/preview/review.png) | [![已通过的单据及审批意见](docs/preview/history.png)](docs/preview/history.png) |

## 本机演示

在项目根目录打开 PowerShell，运行 `.\start.ps1`，然后访问 [工作台](http://127.0.0.1:5173/)。当前机器已安装依赖，Maven 离线构建可用 `.\start.ps1 -Offline`。只运行数据服务和后端可用 `.\start.ps1 -ApiOnly`。

首次打开会自动登录演示管理员。点击左下角「退出登录」或右上角头像里的「切换账号 / 退出登录」可切换角色，也可直接打开[登录页](http://127.0.0.1:5173/?login)并在退出后选择演示账号。演示数据均为虚构，演示账号初始密码为 `Yunxu@2026`。

| 角色 | 账号 | 数据范围与操作 |
| --- | --- | --- |
| 员工 | employee | 提交请假和报销，查询个人单据，查看组织架构和公告 |
| 产品研发部主管 | manager | 另可查看本部门人员、审批本部门单据、查询本部门记录 |
| 管理员 | admin | 跨部门查看和审批，维护部门、员工、角色分配、账号状态，发布、置顶和撤下公告 |
| 第二管理员 | office | 可处理 admin 提交的单据 |

### 验收流程

1. 以员工身份选择「请假申请」，填写假期类型、起止日期和事由。请假天数包含首尾两个自然日。报销填写费用类型、人民币金额和事由，金额必须为正数且最多两位小数。
2. 进入「我的申请」查看状态及单据编号。切换到主管后打开「待我审批」，按申请人、事由或编号搜索，点击「审批」。通过时意见选填，驳回时必填。
3. 主管在「审批记录」查看处理结果。员工从「我的申请」打开详情，可见处理人、意见和时间。单据只允许从待审批转为已通过或已驳回。驳回后需要重新发起新单。
4. 以管理员身份在「组织架构」新增部门，再到「员工管理」新增员工并分配角色。已有员工可以调部门、改角色、重置密码或停用。保存后该用户旧令牌失效。管理员不能在此处编辑自己。存在下级部门、员工或历史单据引用时，部门不能删除。
5. 在「公告中心」发布并置顶公告。所有角色均可阅读，已读状态按账号分别保存。撤下会删除公告和关联已读记录。

审批采用单级流程。单据保留提交时的部门，主管仅能处理这个部门内其他人的待办，不自动包含下级部门。管理员可跨部门处理。所有角色均不能自审。若仅有一个管理员且没有同部门其他主管，该管理员提交的申请需要另配审批人。

## 项目结构和实现

- `frontend/` 使用 Vue 3、TypeScript、Element Plus、Pinia、Vue Router 和 Vite。登录后根据权限注册路由、控制菜单和按钮。请求与会话在 `src/store.ts`，共用表单、表格和分页在 `FormDialog.vue`、`DataTable.vue` 和 `SheetList.vue`。列表在后端限定数据范围后由前端筛选和分页。
- `backend/` 使用 Java 17+、Spring Boot、Spring Security、JJWT、MyBatis-Plus、JdbcTemplate、MySQL 和 Redis。数据库表在 `src/main/resources/schema.sql`，初始化逻辑在 `Bootstrap.java`。首次启动空库时建立角色、权限与管理员。
- `Security.java` 使用 BCrypt 校验密码，JWT 有效期 8 小时。每次请求检查用户状态、账号版本及当前角色权限。Redis 存储登录尝试计数和退出令牌的失效标记。每个员工分配一个角色，每个角色可关联多项权限。
- `Workflow.java` 在服务端检查数据范围和审批人。审批通过条件更新锁定待审批状态，同一事务内记录处理人、动作、时间和意见，重复提交审批返回 HTTP 409。

### 接口

除配置和登录外，接口均需 `Authorization: Bearer <JWT>`。请求体为 JSON，错误描述在 `message` 字段。

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | /api/config、/api/me | 演示开关、当前用户与权限 |
| POST | /api/login、/api/logout | 登录、注销 |
| GET、POST | /api/forms | 查询可见申请、提交申请 |
| GET | /api/forms/{id}/events | 查询流程日志 |
| POST | /api/forms/{id}/decision | 审批，字段为 action 和 note，动作取 APPROVED 或 REJECTED |
| GET、POST | /api/departments、/api/employees | 查询及新增部门、员工 |
| POST | /api/departments/{id}、/api/employees/{id} | 修改部门、员工 |
| DELETE | /api/departments/{id}、/api/notices/{id} | 删除空部门、撤下公告 |
| GET、POST | /api/notices | 查询、发布公告 |
| POST | /api/notices/{id}/read | 标为已读 |

## 构建和测试

本机脚本按 Windows、JDK 21、Maven 3.9、Node.js 24、MySQL 8.4 和 Redis 5 编写。MySQL 默认安装目录为 `C:\Program Files\MySQL\MySQL Server 8.4\bin`，可在 `services.ps1` 中调整。需要在 PATH 中提供 java、mvn、node、npm 和 redis-server。

```powershell
# 安装锁定版本并进行类型检查、生产构建
npm.cmd --prefix frontend ci
npm.cmd --prefix frontend run build
# 打包后端
mvn -f backend/pom.xml package
# 使用本机演示库和 Redis 运行四组集成测试
.\test.ps1
```

测试通过 MockMvc 调用真实过滤器和控制器，数据库中的测试修改在每个用例后回滚。依赖初始演示账号及部门关系。Redis 中的失效令牌按有效期自动过期。

本机脚本启动独立进程，重复运行会复用已启动的服务。前端 5173、后端 8086、MySQL 13316、Redis 16379 均绑定本机回环地址。进程号、日志、独立数据库和随机生成的凭据在 `.local/`，不要提交或共享该目录。前端支持热更新。修改 Java 代码后需停止本项目的后端进程再执行启动脚本。

## 独立部署

正式环境请使用全新空库及单独的 Redis。**不要运行演示脚本或沿用演示库**。关闭演示开关不会删除已有账号和数据。

1. 为应用准备 MySQL 数据库和应用用户。首次启动需具备建表和读写权限。配置 `OA_DB_HOST`、`OA_DB_PORT`、`OA_DB_NAME`、`OA_DB_USER`、`OA_DB_PASSWORD`，默认地址为 127.0.0.1，端口为 3306，库名和用户名默认为 yunxu。
2. 配置 `OA_REDIS_HOST`、`OA_REDIS_PORT`、`OA_REDIS_PASSWORD`，默认端口 6379。提供独立随机的 `OA_JWT_SECRET`，至少 32 字节。将 `OA_DEMO` 设为 false，空库首次启动前设置强密码 `OA_ADMIN_PASSWORD`，后续启动不会覆盖已有密码。
3. 运行 `java -jar backend/target/oa-1.0.0.jar`。可通过 `OA_BIND`、`OA_PORT` 调整监听地址及端口。将 `frontend/dist` 部署至站点根目录，同源反向代理 `/api/` 到后端，在入口启用 HTTPS。使用 admin 及初始化密码登录。
4. 正式接入前应结合企业实际规则复核角色和审批范围，配置数据库备份与日志管理，并按预计数据规模进行压力测试。
