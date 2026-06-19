# Session: 订单/支付/退款 + 个人空间 — 2026-06-19

> 本阶段实现了订单+支付核心流程、退款申请审核流、个人空间页面。

---

## 一、已完成功能

### 订单+支付系统（Wave 1-3，从 handoff 继续）
- **订单实体**：`Order.java` + `OrderItem.java`（JOIN 表），状态 PENDING / PAID / CANCELLED
- **后端服务**：`OrderService.createOrder/payOrder/cancelOrder/adminRefund/cancelExpiredOrders`
- **3 阶段支付**：事务外校验 → mockPay sleep(2s) → 事务内 confirmPayment（batchMarkSold → markPaid）
- **自动退款**：markSold 失败或 sleep 期间订单被取消 → 自动取消 + 释放座位 + 通知
- **前端 API**：`api/order.ts` 7 个接口
- **SeatDialog 简化**：创建订单后 emit order-created，不再处理支付
- **PaymentPage.vue**：独立支付页面，含倒计时、支付结果展示
- **Orders.vue**：订单列表，支持支付/取消
- **OrderManage.vue**：管理端订单管理，支持退款

### 本轮改动

#### 1. 支付回单清理
- 移除支付成功后的「申请退款」按钮和所有提示文案

#### 2. 个人空间（Profile.vue）
- 重写为 tab 页面：**个人资料** / **历史订单** / **我的评论**（预留）
- 个人资料：昵称首字母头像（hash 选色）+ 昵称/用户名/角色展示
- 历史订单：完整订单列表，支持支付/取消/查看详情

#### 3. 头部头像
- UserLayout 文字用户名 → 圆形首字母头像（36px，hash 选色）
- 与 Profile 页头像颜色一致
- 下拉菜单：移除「我的订单」快捷入口，保留「个人空间」和「退出登录」

#### 4. 退款申请审核流
**状态机**：`PAID → REFUNDING → CANCELLED（同意）或 PAID（拒绝）`
- **用户侧**：PAID 订单显示「申请退款」按钮 → 提交后状态变为 REFUNDING
- **管理侧**：REFUNDING 订单显示「同意退款」/「拒绝」按钮
  - 同意：释放 SOLD 座位 + 删除 order_item + 状态 CANCELLED
  - 拒绝：状态恢复 PAID，remark 清空
- 座位在审核期间保持 SOLD，不释放

**后端新增**：
| 文件 | 改动 |
|------|------|
| OrderRepository.java | 新增 `markRefunding()` / `rejectRefund()`，`cancelPaid()` 支持 PAID+REFUNDING |
| OrderService.java | 新增 `requestRefund()` / `rejectRefund()` |
| OrderController.java | 新增 `POST /api/orders/{id}/refund-request` + `POST /api/admin/orders/{id}/reject-refund` |

**前端新增**：
| 文件 | 改动 |
|------|------|
| order.ts | OrderDTO.status 增加 `REFUNDING`，新增 `requestRefund` / `adminRejectRefund` |
| Orders.vue | PAID 增加「申请退款」按钮，REFUNDING 显示「退款中」标签 |
| Profile.vue | 同上 |
| OrderManage.vue | 筛选增加「退款中」，REFUNDING 显示「同意退款」/「拒绝」按钮 |
| PaymentPage.vue | REFUNDING 状态显示「退款审核中」 |

#### 5. Bug 修复
- 修复 `Iterable<Long>` null type safety 警告

---

## 二、关键设计决策

### 1. REFUNDING 中间状态
**选择**：新增字符串状态 `REFUNDING`，不增加布尔字段。
**理由**：status 已经是字符串，扩展新状态不需要改表结构、建索引，查询直观（`WHERE status = 'REFUNDING'`）。
**替代方案**：增加 `refund_requested` 布尔字段 → 查询时需要组合条件，复杂且容易遗漏索引。

### 2. 审核期间座位保持 SOLD
**决策**：用户申请退款后座位不释放，管理员同意退款时才释放。
**理由**：如果申请退款就释放座位，用户反悔或管理员拒绝退款时，座位可能已被他人买走，产生数据不一致。

### 3. 头像颜色 hash 算法
**算法**：`username` 的 DJB2 hash → 10 色调色板取模
**共享**：UserLayout.vue 和 Profile.vue 各自独立计算，公式一致 → 同用户始终同色

---

## 三、数据库表结构

### orders 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增 |
| order_no | VARCHAR(32) UNIQUE | 格式: MS + yyyyMMddHHmmss + 3位随机 |
| user_id | BIGINT | 用户 ID |
| showtime_id | BIGINT | 场次 ID |
| total_price | DOUBLE | 总价 |
| status | VARCHAR(20) | PENDING / PAID / REFUNDING / CANCELLED |
| paid_at | DATETIME | 支付时间（PAID 时） |
| remark | VARCHAR(255) | 取消/退款原因 |
| create_time | DATETIME | 创建时间 |
| update_time | DATETIME | 更新时间 |

### order_item 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增 |
| order_id | BIGINT FK | 关联 orders.id |
| show_seat_id | BIGINT UNIQUE | 关联 show_seat.id（唯一约束防重） |
| price | DOUBLE | 座位单价 |

### 状态迁移
```
PENDING ──支付──→ PAID ──申请退款──→ REFUNDING ──同意──→ CANCELLED
                              │                   
                              └──拒绝──→ PAID
PENDING ──取消/超时──→ CANCELLED
```

---

## 四、已知问题 & 后续

### 未完成
- 评论模块（Profile.vue 已预留 tab 占位）
- 后端重启需要手动编译（无 DevTools）

### 经验教训
1. **修改外部文件必须手动触发生成** — VSCode Java 扩展不会自动检测 edit 工具写入的变更。之后改 Java 文件后应在 VSCode 中 Ctrl+S 保存触发重编译。
2. **测试时先查 class 时间戳** — `target/classes/.../*.class` 的 `LastWriteTime` 是判断代码是否生效的第一手证据。
3. **前端 `.omo` 记录** — `.omo/` 目录是项目开发日志的正确位置。

---

## 五、当前状态

| 组件 | 状态 | 说明 |
|------|------|------|
| 订单创建/支付 | ✅ | 3 阶段 + 自动退款/座位释放 |
| 退款审核流 | ✅ | 用户申请 → 管理端同意/拒绝 |
| 个人空间 | ✅ | 资料 + 订单 + 评论占位 |
| 头像系统 | ✅ | hash 选色，首字母头像 |
| 支付回单 | ✅ | 无退款入口，干净展示 |
| 评论模块 | ⏳ 预留 | Profile.vue 第三个 tab |
