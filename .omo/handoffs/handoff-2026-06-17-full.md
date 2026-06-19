HANDOFF CONTEXT
===============

USER REQUESTS (AS-IS)
---------------------
- 查看当前项目，handoff，plan，可以使用codegraph

GOAL
----
Create a complete project handoff after Module 7 completion, with codegraph index ready and Module 8 (Orders + Mock Payment) as the next implementation target.

WORK COMPLETED
--------------
- Modules 1-7 are fully complete. The system has authentication (register/login with JWT), movie browsing (homepage with banner carousel, movie cards, detail page), admin CRUD (movies, halls, showtimes), and seat selection (backend lock/release mechanism with 30s scheduled cleanup + frontend SeatMap.vue + SeatDialog.vue popup flow).
- Backend: 40 Java files across 14 packages (entity, repository, service, controller, dto, config, security, exception, common, task). Entities: User, Movie, Hall, Showtime, Seat, ShowSeat. All services use Long parameters with Objects.requireNonNull() following industry standard. SQLite database with Hibernate 6 community dialect.
- Frontend: 19 Vue files (12 views, 4 components, 2 layouts, 1 App.vue), 13 TypeScript files (router, 5 API modules, 1 Pinia store, types, utils, main.ts). Element Plus UI framework, Pinia state management, Axios HTTP client with interceptor. SeatMap.vue renders seat grid from SeatDTO data with status colors (white=available, gray=sold/locked, yellow=selected). SeatDialog.vue provides popup modal with legend, 10-minute lock countdown, and release on close.
- Scraper: 7 Python files using Playwright for Douban movie data scraping with 5 modules (spider, parser, config, utils, main, import).
- Tests: 4 Python pytest files for admin login, hall management, showtime management E2E tests.
- Latest commit: 6247834 - "module7: 可视化选座前端 SeatMap + SeatDialog + 弹窗式选座流程"
- 191 total project files (excluding node_modules, target, .git, __pycache__, dist, .vscode)
- codegraph index: 1.7MB at .codegraph/codegraph.db, fully synced with all commits

CURRENT STATE
-------------
- Git working tree is clean except for this handoff file being newly created
- Backend: Spring Boot 3.5.14 + Java 17 + JPA + Security + Validation + SQLite. Compiles and runs on port 8080.
- Frontend: Vue 3 + TypeScript + Vite 8 + Element Plus 2.14 + Pinia 3 + vue-router 4.2 + ECharts 6.1. Runs on port 5173 with proxy to backend.
- All 12 commits since project initialization. No uncommitted code changes.
- .omo/ directory has 8 handoffs, 7 plans, 2 drafts, 1 retrospective, evidence logs
- Learning document at C:\Users\ASUS\Documents\Markdown\movie-system.md (2990 lines, 24 mermaid diagrams)
- Module 7 seat selection frontend is complete but could use final polish: SeatMap.vue renders grid from API data, SeatDialog.vue provides popup with timer, MovieDetail.vue has "选座" button navigating to the seat popup flow

PENDING TASKS
-------------
- Module 8 (Orders + Mock Payment) is the next implementation target. Order entity + OrderItem entity, OrderService (create, pay, cancel), OrderController, frontend OrderCheckout.vue page after seat locking, Orders.vue page update, admin OrderManage.vue data display.
- Module 9 (Reviews) - Movie review/rating system.
- Module 10 (Data Dashboard) - ECharts statistics for admin - depends on Module 8 order data.
- Module 11 (Profile) - User profile edit, password change, watch history.
- Module 12 (Polish) - Dark mode, QR codes, responsive design, resume preparation.

KEY FILES
---------
- backend/src/main/java/com/movie/system/entity/ - 6 JPA entities: User, Movie, Hall, Showtime, Seat, ShowSeat with @Version optimistic locking
- backend/src/main/java/com/movie/system/service/SeatService.java - Core seat business logic: lockSeats with conflict check, releaseSeats, releaseExpiredLocks (30s scheduled), initShowSeats
- backend/src/main/java/com/movie/system/controller/SeatController.java - 3 REST endpoints: GET /api/showtimes/{id}/seats, POST /api/seats/lock, POST /api/seats/release
- backend/src/main/java/com/movie/system/task/SeatLockCleanupTask.java - @Scheduled(fixedRate = 30000) cleanup for expired seat locks
- frontend/src/components/SeatMap.vue - Seat grid component: groups seats by rowLabel, silver screen header, status colors, click selection
- frontend/src/components/SeatDialog.vue - Popup modal: shows SeatMap + legend + countdown timer + confirm/cancel buttons
- frontend/src/api/seat.ts - 3 API functions: getSeatMap, lockSeats, releaseSeats with Auth header
- frontend/src/views/user/MovieDetail.vue - Movie detail page with "选座" button wired to SeatDialog popup
- frontend/src/router/index.ts - All routes defined: auth, user (Home, MovieDetail, Orders, Profile), admin (Dashboard, movies, halls, showtimes, orders, users)
- .omo/plans/module-plans.md - Complete execution plan for all 12 modules with dependency graph

IMPORTANT DECISIONS
-------------------
- Long vs long: All Service layer parameters use Long + Objects.requireNonNull() to match JPA entity ID types and satisfy Eclipse null analysis. Industry standard for Spring Boot projects.
- Seat locking: Three-layer protection - frontend active release (on dialog close/timer expire), lazy cleanup on each new lock request, 30s @Scheduled task for orphaned locks.
- Error handling: Service throws IllegalArgumentException for business conflicts, GlobalExceptionHandler catches and returns 400 with user-friendly Chinese message (e.g. "座位 A3 已被其他人锁定").
- No Redis yet: Distributed locking planned for future, currently @Version + @Transactional handles concurrency.
- SeatMap status colors simplified: white=AVAILABLE, gray=LOCKED+SOLD (not distinguished visually), yellow=user selected. Legend only shows "可选" and "已售" (locked/sold merged).
- Seat entity uses String for rowLabel/colLabel (e.g. "A", "1") instead of numeric row/col - more flexible for different hall layouts.
- ShowtimeService.create() auto-initializes ShowSeat records when a new showtime is created.

EXPLICIT CONSTRAINTS
--------------------
None

CONTEXT FOR CONTINUATION
------------------------
- This is the most complete handoff - it covers the entire project state after Module 7. Use this to start a fresh session.
- Module 8 is the clear next step: create Order entity (userId, showtimeId, totalPrice, status, createdAt), OrderItem entity (orderId, showSeatId, price), OrderService (createOrder after lock, processPayment mock, cancelOrder), OrderController (create, list, detail), frontend Checkout page after seat confirmation in SeatDialog, update Orders.vue and admin OrderManage.vue.
- The order flow: SeatDialog locks seats -> user confirms -> POST /api/orders (create with PENDING status) -> mock payment -> PUT /api/orders/{id}/pay (change to PAID) -> update ShowSeat status to SOLD. If user cancels after lock, POST /api/seats/release.
- codegraph at .codegraph/codegraph.db (1.7MB, SQLite format) has full project index. Can query via ast-grep or direct SQLite queries.
- Previous handoffs exist at .omo/handoffs/ for targeted context: handoff-2026-06-16-module7.md (seat selection backend), handoff-2026-06-13-module4.md (admin CRUD), etc.
- The learning document at C:\Users\ASUS\Documents\Markdown\movie-system.md contains detailed code explanations with mermaid diagrams for all modules.
- User prefers learning mode: explain concepts before writing code, let them drive the implementation.
