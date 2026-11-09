# MCFeast MiniGame Engine & Hunger Games (Fabric 1.21.x)

**MCFeast** — модульное серверное ядро для мини-игр и полноценный порт Hunger Games на **Fabric Minecraft 1.21.x**, созданный взамен устаревшего Skript (`hg.sk`) и Paper-плагинов.

---

## 🌟 Архитектура MCFeast

Движок разделен на абстрактное ядро и подключаемые модули/игры:

```
src/main/java/com/avelc/mcfeast/
├── core/                  # Универсальное ядро мини-игр
│   ├── game/              # Жизненный цикл (Game, AbstractGame, GameManager, GameState)
│   ├── phase/             # Машина фаз и обратного отсчета (PhaseManager, TimedPhase)
│   ├── team/              # Система команд, назначение лидеров, Scoreboard синхронизация
│   ├── arena/             # WorldBorder, спавны и контроль измерений (Арена)
│   ├── hud/               # BossBar, Title, Sound, Chat менеджер
│   └── module/            # Модульная система ядра (GameModule, ModuleManager)
├── modules/               # Внешние интеграции
│   ├── replay/            # ServerReplay интеграция (авто-запись и сохранение)
│   └── polymer/           # Polymer интеграция (отключена по умолчанию)
├── game/hg/               # Модуль Голодных Игр (Hunger Games)
│   ├── phases/            # Фазы: Countdown -> Grace -> Nether -> SuddenDeath
│   └── mechanics/         # Механика лидера (5с респавн), трекер-компас, порталы
├── command/               # Brigadier команды (/hg, /mcfeast, /hgstart, /hgstop)
└── config/                # Конфигурация (JSON через Gson)
```

---

## 🔌 Модули ядра

### 🎥 ServerReplay (`ServerReplayModule`)
* Интеграция с [ServerReplay](https://github.com/senseiwells/ServerReplay/tree/1.21).
* При старте матча автоматически запускается запись (`/replay start players @a`).
* При окончании матча запись останавливается и сохраняется (`/replay stop players @a true`).
* Включается/выключается флагом `serverReplayModuleEnabled` в конфиге.

### 📦 Polymer (`PolymerModule`)
* Заготовка под [Polymer](https://github.com/Patbox/polymer).
* По умолчанию **отключена** (`polymerModuleEnabled: false`). Готова к активации при необходимости серверных кастомных моделек.

---

## 🎮 Механики игры (Hunger Games)

* **Лидер команды**: Пока жив лидер — павшие союзники через 5 секунд возрождаются прямо возле него. Если лидер погибает — гремит гром, и для команды отключаются все возрождения.
* **Компас-трекер**: Правый клик наводит компас на живого лидера вашей команды (`LodestoneTrackerComponent`). Если лидер мертв — компас ведет в центр арены `[0, 0]`.
* **Фазы**:
  1. *Подготовка (15с)*: фиксация на командных тумбах, правила в чат, отсчет 3-2-1.
  2. *Развитие (5 мин / 10с в debug)*: мирное время, PvP отключено, сохранение инвентаря.
  3. *PvP фаза*: включение урона, выключение `keepInventory`.
  4. *Открытие Незера*: порталы активны, граница ада настроена.
  5. *Закрытие Незера*: порталы блокируются, оставшиеся внутри игроки погибают.
  6. *Судная ночь*: респавны отключены, динамическое сужение границы мира до 50 блоков.

---

## 💻 Команды

Доступны как через `/hg`, так и через пространство ядра `/mcfeast`:

* `/hg start` (или `/hgstart`, `/mcfeast start`) — запуск матча.
* `/hg stop` (или `/hgstop`, `/mcfeast stop`) — экстренная остановка матча.
* `/hg autosetup` — авто-распределение онлайна по командам и выбор лидеров.
* `/hg join <игрок> <команда>` — добавление игрока в команду (`red`, `blue`, `green`, `yellow`).
* `/hg leave [игрок]` — исключение игрока в спектаторы.
* `/hg leader <игрок>` — назначение игрока лидером.
* `/hg setspawn <команда> <слот 1-4>` — установка спавна команды.
* `/hg debug [true|false]` — режим быстрых таймеров (по 10 сек).
* `/hg status` (или `/mcfeast status`) — статистика игры, фазы и статус команд.
* `/hg reload` (или `/mcfeast reload`) — перезагрузка `config/mcfeast/hungergames.json`.

---

## 🔨 Сборка

```bash
./gradlew build
```
Готовый мод: `build/libs/mcfeast-1.0.0.jar`.
