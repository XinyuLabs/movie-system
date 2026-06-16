HANDOFF CONTEXT
===============

USER REQUESTS (AS-IS)
---------------------
- 一步一步来，接下来时间不多，能做的不多
- 思考为什么用Long不用long，这个地方本来就应该非空
- 解释整个项目的参数类型选择（long vs Long），大厂项目用的什么
- 修复AuthService.register()的原子性问题
- 分析SeatService.lockSeats()的代码质量
- 解释为什么要提示哪些座位冲突
- 为什么选择异常而不是主动返回错误
- SeatVO为什么命名不适用DTO规范
- Null type safety警告怎么处理
- 整个项目的long问题都改
- 先git，同步codegraph，保存上下文

GOAL
----
Continue Module 7 (Seat Selection) with frontend work: SeatMap.vue component and SeatSelection.vue page.

WORK COMPLETED
--------------
- Designed and implemented Seat entity (seat definition per hall) and ShowSeat entity (per-showtime seat status) with @Version optimistic locking
- Created SeatRepository (findByHallId, findByHallIdAndRowLabelAndColLabel) and ShowSeatRepository (findByShowtimeId, findByShowtimeIdAndSeatIdIn, batchReleaseExpired @Modifying query)
- Implemented SeatService with 5 methods: getSeatMap, lockSeats (lazy cleanup for expired locks), releaseSeats, releaseExpiredLocks (for scheduled task), initShowSeats (called when creating a showtime)
- Created SeatLockCleanupTask with @Scheduled(fixedRate = 30000) to release expired locks every 30s
- Created SeatVO → renamed to SeatDTO to follow existing naming convention (HallDTO, MovieDTO, ShowtimeDTO)
- Created SeatController with 3 endpoints: GET /api/showtimes/{id}/seats, POST /api/seats/lock, POST /api/seats/release
- Added getUserIdFromToken() to JwtUtil (extracts userId from JWT subject claim)
- Fixed AuthService.register() atomicity issue: replaced "check-then-insert" pattern (TOCTOU race condition) with @Transactional + try-catch DataIntegrityViolationException
- Standardized all Service layer method parameters from long to Long + Objects.requireNonNull across HallService, ShowtimeService, MovieService, SeatService
- Added @EnableScheduling to MovieSystemApplication
- Modified ShowtimeService.create() to auto-initialize ShowSeat records when creating a showtime
- Added IllegalArgumentException handler to GlobalExceptionHandler
- Refactored lockSeats by extracting isConflict() and doLock() helper methods to flatten nested if-else
- Added .codegraph/ to .gitignore (local index should not be committed)
- Committed: 3761033 feat(module7): implement seat selection backend

CURRENT STATE
-------------
- Module 7 backend is fully complete (entities, repositories, service, controller, scheduled task)
- All 8 new files committed, git working tree clean
- codegraph index synced with all new files
- Next step is frontend work: SeatMap.vue and SeatSelection.vue
- The existing ShowtimeService.create() now auto-initializes ShowSeat records

PENDING TASKS
-------------
- Frontend: Create SeatMap.vue component to render seat grid from SeatDTO data
  - Map seat status to colors: green=AVAILABLE, yellow=LOCKED, gray=SOLD, blue=selected
  - Support clicking to select/deselect seats
  - Emit selected seats to parent component
- Frontend: Update SeatSelection.vue page with lock flow
  - Call GET /api/showtimes/{id}/seats to get seat map
  - Call POST /api/seats/lock when user clicks seats
  - Display 10-minute countdown timer (using expiresAt from lock response)
  - Handle 400 errors (seat conflict) with user-friendly toast
  - Call POST /api/seats/release when timer expires or user cancels
- Frontend: Wire up routing from MovieDetail.vue to SeatSelection.vue with showtimeId parameter
- Testing: Build and run the application to verify the backend compiles and endpoints work
- After Module 7: Module 8 (Orders & Payment), then Module 9 (Reviews), Module 11 (Profile), Module 10 (Dashboard), Module 12 (Polish)

KEY FILES
---------
- backend/src/main/java/com/movie/system/service/SeatService.java - Core seat business logic (getSeatMap, lockSeats, releaseSeats, releaseExpiredLocks, initShowSeats)
- backend/src/main/java/com/movie/system/controller/SeatController.java - REST API for seat selection (3 endpoints)
- backend/src/main/java/com/movie/system/entity/Seat.java - Physical seat definition (hallId, rowLabel, colLabel, type)
- backend/src/main/java/com/movie/system/entity/ShowSeat.java - Per-showtime seat status with @Version optimistic lock
- backend/src/main/java/com/movie/system/repository/ShowSeatRepository.java - Batch release query via @Modifying @Query
- backend/src/main/java/com/movie/system/task/SeatLockCleanupTask.java - 30s scheduled cleanup
- backend/src/main/java/com/movie/system/dto/response/SeatDTO.java - Seat + status merged response DTO
- backend/src/main/java/com/movie/system/service/AuthService.java - Registration atomicity fixed (@Transactional + DataIntegrityViolationException)

IMPORTANT DECISIONS
-------------------
- Long vs long: Industry standard for Spring Boot is Long (wrapper) for Service method parameters, consistent with JPA entity ID types. Added Objects.requireNonNull() at method start to satisfy Eclipse null analysis warnings. All services now use Long consistently (was a mix before this session).
- Error handling pattern: Service throws IllegalArgumentException for business conflicts (seat sold/locked), caught by GlobalExceptionHandler → returned as 400 error. Controller never checks "success" flags.
- Exception vs return value: Better separation of concerns - Service's return type is the actual data, not a wrapper; error handling centralized in one place.
- Seat locking approach: Three-layer protection - (1) frontend active release, (2) lazy cleanup on lock, (3) scheduled task every 30s.
- No Redis yet: Distributed locking is planned for future, currently @Version + @Transactional handles concurrency.
- Atomicity: AuthService.register() now uses try-catch around save() with DataIntegrityViolationException instead of pre-check + save (eliminated TOCTOU race condition).

EXPLICIT CONSTRAINT
-------------------
- 用Long，全部改成Long，然后Objects.requireNonNull()

CONTEXT FOR CONTINUATION
------------------------
- The backend for Module 7 is complete and committed. Next session should focus on SeatMap.vue (the core component) and SeatSelection.vue.
- When writing SeatMap.vue, the SeatDTO response from GET /api/showtimes/{id}/seats contains: showSeatId, seatId, rowLabel (String like "A"), colLabel (String like "1"), type (STANDARD/VIP), status (AVAILABLE/LOCKED/SOLD). Group by rowLabel for grid rendering.
- The lock endpoint POST /api/seats/lock requires Authorization Bearer token header (seat map endpoint does not require auth according to current SecurityConfig).
- Lock response on success: 200 with expiresAt (LocalDateTime). On conflict: 400 with message like "座位 A3 已被其他人锁定".
- Release endpoint POST /api/seats/release should be called when frontend timer expires.
- The existing MovieDetail.vue has a "选座" button that should navigate to SeatSelection.vue passing showtimeId.
- There is no Checkout.vue or Order module yet - that comes in Module 8. For now, after locking, the user just sees the confirmation with timer. The order creation flow will be added later.
- User prefers learning mode: explain concepts before writing code, let them write when they want to.
