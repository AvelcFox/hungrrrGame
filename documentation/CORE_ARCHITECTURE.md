# Competitive Game Core (CGC) — Архитектурная документация

## 1. Концепция и назначение
**Competitive Game Core (CGC)** — независимое, строго типизированное и модульное ядро для разработки, управления и наблюдения за соревновательными сетевыми игровыми режимами.

Ядро спроектировано в соответствии с принципами Clean Architecture и Domain-Driven Design:
- **Полная изоляция от игровой платформы**: доменные сущности (`GameSession`, `GameParticipant`, `GameTeam`, `GameEvent`, `GameStateSnapshot`, `TaskScheduler`) не имеют прямых зависимостей от классов конкретного игрового сервера (Minecraft/Fabric).
- **Многосессионность**: ядро способно параллельно обслуживать произвольное количество независимых игровых сессий (`GameSession`) без разделяемого статического состояния.
- **Модульность**: ядро предоставляет подключаемую компонентную модель (`CGCModule`, `ModuleManager`) с управляемым жизненным циклом.

---

## 2. Структура подсистем Core

### 2.1. Lifecycle Manager (`com.avelc.cgc.core.lifecycle`)
Управляет строгим конечным автоматом состояний игровой сессии:
- `CREATED`: сессия создана в памяти.
- `INITIALIZING`: привязка игрового режима, инициализация фаз.
- `WAITING`: ожидание набора игроков / готовности участников.
- `STARTING`: обратный отсчет, подготовка мира и тумб спавна.
- `RUNNING`: активный матч, тики игрового режима и фаз.
- `PAUSED`: временная пауза матча.
- `ENDING`: завершение матча, подсчет результатов.
- `FINISHED`: терминальное успешное состояние, очистка ресурсов.
- `FAILED`: терминальное аварийное состояние при критической ошибке.

Переходы между состояниями валидируются через `StateTransitionValidator`. Любой недопустимый переход (например, из `FINISHED` в `RUNNING`) отклоняется генерацией `IllegalStateTransitionException`.

### 2.2. Session Manager (`com.avelc.cgc.core.sessions`)
- Управляет изолированными сессиями `GameSession`.
- Каждая сессия имеет:
  - Уникальный `sessionId` (`IdGenerator.generateSessionId`).
  - Собственный `PlayerManager`, `TeamManager`, `GameState`, `SessionLifecycle`.
  - Локальную шину событий `sessionEventBus`, автоматически передающую события в глобальную шину ядра.
  - Список фаз `GamePhase` и их переключение.
  - Привязку к экземпляру `GameMode`.

### 2.3. Event System (`com.avelc.cgc.core.events`)
- Централизованная типизированная шина событий `EventBus`.
- Поддержка приоритетов: `LOWEST`, `LOW`, `NORMAL`, `HIGH`, `HIGHEST`, `MONITOR`.
- Поддержка отменяемых событий (`Cancellable`).
- Изоляция ошибок (`error isolation`): если один из подписчиков выбрасывает исключение, оно изолируется, логируется и не прерывает работу других обработчиков или системы реплеев.
- Стандартные события:
  - `MatchCreatedEvent`, `MatchStartingEvent`, `MatchStartedEvent`, `MatchPausedEvent`, `MatchResumedEvent`, `MatchEndedEvent`
  - `PlayerJoinedEvent`, `PlayerLeftEvent`, `PlayerDiedEvent`, `PlayerRespawnedEvent`, `PlayerEliminatedEvent`
  - `TeamCreatedEvent`, `TeamEliminatedEvent`, `GamePhaseChangedEvent`, `WorldChangedEvent`.

### 2.4. Player Manager (`com.avelc.cgc.core.players`)
- Модель участника `GameParticipant`:
  - `UUID id`, `name`, `state` (`WAITING`, `ALIVE`, `DEAD`, `RESPAWNING`, `SPECTATING`, `ELIMINATED`, `DISCONNECTED`).
  - Статистика `PlayerStats` (kills, deaths, score, placement, кастомные метрики).
  - Позиция `Vector3d` и метаданные.
- Четкое разделение между физическим присутствием на сервере и статусом участия в матче.

### 2.5. Team Manager (`com.avelc.cgc.core.teams`)
- Модель команды `GameTeam`:
  - Идентификатор, отображаемое имя, цвет `GameColor`, назначенный лидер (`leaderId`), список участников (`members`), состояние (`ACTIVE`, `ELIMINATED`), точки спавна (`spawnPoints`).

### 2.6. Game State & Snapshots (`com.avelc.cgc.core.state`)
- `GameState`: структурированное хранилище параметров матча.
- `GameStateSnapshot`: сериализуемый снимок полного состояния сессии на конкретный момент времени (состояния участников, позиции, статистика, команды, фаза, оставшиеся тики).
- Поддерживает метод восстановления `restoreFromSnapshot()`, используемый Replay-контроллером для мгновенной перемотки назад.

### 2.7. Task Scheduler (`com.avelc.cgc.core.scheduler`)
- Планировщик задач с задержкой (`runLater`) и периодических задач (`runPeriodic`).
- Поддержка задач, привязанных к сессии: при завершении сессии (`cancelSessionTasks(sessionId)`) все привязанные задачи автоматически и гарантированно отменяются, исключая утечки памяти и фоновые ошибки.

### 2.8. Module System (`com.avelc.cgc.core.module`)
- Интерфейс модуля `CGCModule` с жизненным циклом (`onRegister`, `onInitialize`, `onActivate`, `onStop`, `onUnload`).
- Контроль зависимостей (`ModuleDescriptor.getDependencies()`).
- Доступ к ядру через `ModuleContext`.
