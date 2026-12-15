## Конфигурация

- UI-тесты на Playwright Java: классы помечаются `@UiTest` (`jupiter/annotation`; внутри `@Tag("ui")`, `@UsePlaywright(PlaywrightOptions.class)` и `BrowserTimeoutExtension` — тайм-ауты Playwright: действий `rfr.action.timeout`, 5 с, и переходов `rfr.navigation.timeout`, 30 с; `TraceExtension` — трасса Playwright со скриншотами, снапшотами и исходниками из `PLAYWRIGHT_JAVA_SRC`, который задаёт таска `e2e`, для каждого контекста браузера теста, которая сохраняется в `rfr.trace.dir`, по умолчанию `build/traces/<пакет.Класс>.<метод>-<хеш>-<метка>.zip`, и прикладывается к Allure вложением `<метка>.zip` только у упавших тестов, но не у прерванных; метка контекста `@UsePlaywright` — `test`, контекста сессии — `session-<индекс параметра>`; старые трассы не удаляются; открыть — `./gradlew :rfr-e2e:showTrace -Ptrace=<путь от rfr-e2e>`), `Page` приходит параметром теста. Таска `e2e` запускает только классы с тегом `ui`: без `@UiTest` UI-тест в `e2e` не попадёт.
- Настройки — `config/TestConfig`:system property `rfr.<key>` → env `RFR_<KEY>` → default; из Gradle — `-Prfr.<key>=…`. Подробности — `rfr-e2e/README.md`.

## Тема страницы

- Задавайте тему на классе или методе через `@Theme(Theme.Mode.DARK)` или `@Theme(Theme.Mode.LIGHT)`. Аннотация метода имеет приоритет над аннотацией класса. Тесты в `@Nested` наследуют тему внешнего класса, если не задали свою. Без `@Theme` страница открывается в светлой теме.
- `@UiTest` уже подключает `ThemeExtension`. Тема действует на основную страницу, новые вкладки и все сессии `@Session`. Если тесту нужна только сессия, не добавляйте параметр `Page` ради настройки темы.
- При изменении `ThemeExtension` или `SessionExtension` проверяйте отдельно оформление страницы и эмуляцию `prefers-color-scheme` (см. `jupiter/probe/ThemeExtensionTest`). Приложение читает `mui-mode` из `localStorage`, поэтому цвет фона сам по себе не подтверждает работу эмуляции.

## Скриншотные тесты

- В пакете `visual` класс `BaselineStore` хранит эталоны отдельно для каждой пары ОС и браузера, а `ScreenshotAssertions` сравнивает скриншоты с эталонами.
- `@UiTest` подключает `ScreenshotDiffExtension`. При `ScreenshotMismatchError` расширение прикладывает ImageDiff к отчёту Allure.
- Создавайте и обновляйте эталоны с флагом `-Prfr.updateScreenshots=true` только по явному запросу пользователя.

## Создание Page Objects

Используйте навык [rfr-page-objects](../.agents/skills/rfr-page-objects/SKILL.md) для создания Page Objects.

## Тестовые данные

Используйте навык [rfr-test-data](../.agents/skills/rfr-test-data/SKILL.md) для пользователей, связей, новых предусловий `@User` и SQL-клиентов.

## Ревью тестов

Для ревью тестовых данных, Page Objects, ARIA-снимков и скриншотных тестов используйте навык [rfr-test-review](../.agents/skills/rfr-test-review/SKILL.md) или агента `test-reviewer`.

Правила `rfr-test-review` не распространяются на пробы в `jupiter/probe`. При ревью расширений используйте пробы для подтверждения поведения.

## Архитектура проекта

- Структура пакетов — `rfr-e2e/README.md`, раздел «Архитектура»: `config`, `jupiter`, `data`, `stand`, `session`, `domain`, `network`, `utils`, `ui`, `visual`, `test`. Новые классы кладутся в существующие пакеты.
- Готовый пользователь — параметр `@User TestUser user` (аннотация в `jupiter/annotation` сама подключает `jupiter/extension/UserExtension`); связи — атрибуты `friends`, `incomeInvitations`, `outcomeInvitations`, связанные пользователи — в одноимённых списках `TestUser`.
- Пользователь из пула заранее заведённых — параметр `@StaticUser TestUser user` (`UsersQueueExtension`, `StaticUserFixture`): берётся из общей очереди с таймаутом и возвращается в неё после теста; в БД ничего не создаётся и не удаляется.
- Дополнительная сессия браузера — параметр `@Session @User UserSession` (пользователь из `@User` уже вошёл через UI в своём контексте, `openMyTravels()`) или `@Session GuestSession` (контекст без входа, `welcomePage()`). `Page page` теста остаётся за `@UsePlaywright`. Пользователя сессии создаёт и удаляет `UserExtension`, а контекст — фикстура из `session/fixture`, которую `SessionExtension` создаёт в `beforeTestExecution` и кладёт в Store. Трассу контекста сессии `SessionExtension` запускает через `TraceExtension.startTraceAndSaveToStore()` сразу после создания контекста, до входа, — только если у теста подключён `TraceExtension` (`@UiTest`), без него трасс сессий нет, — и останавливает через `TraceExtension.stopTraceAndAttachToReport()` в `afterTestExecution`; Store трасс принадлежит только `TraceExtension`.
- Второй участник связи из предусловия отдельной сессии не получает и входит в `Page` теста: `@Session @User(friends = 1) UserSession bob` и `PeopleLogin.open(page, bob.user().friends().getFirst())` (см. `FriendshipBetweenSessionsTest`). Одна аннотация `@User` — один параметр, связанные пользователи берутся из `TestUser`.
- `UserExtension` кладёт `UserFixture` в `ExtensionContext.Store` до `create()`, и JUnit сам закрывает её после теста, даже упавшего или с ошибкой в `beforeEach`; `AfterEachCallback` не нужен.
- Случайного пользователя даёт `TestUser.unique()`. Пользователя, которого регистрирует сам тест через UI, удаляют так: поле `TestUser user = TestUser.unique()` и `new SingleUserFixture(user).close()` в `@AfterEach`, без `create()` (см. `RegistrationTest`).
- Принятые исключения из правил корневого `AGENTS.md` (без статических методов, служебных классов и методов доступа) — не нарушения, ревью их не «исправляет»: `UserExtension.user(context, index)`, `BrowserTimeoutExtension.configure(context)`, `ThemeExtension.mode(context)`, `TraceExtension.startTraceAndSaveToStore()` и `TraceExtension.stopTraceAndAttachToReport()` статические по образцу `BrowserContextExtension.getOrCreateBrowserContext()` из Playwright, чтобы `SessionExtension` брал пользователя, тайм-ауты, тему и трассы у тех же extension'ов; `test/people/PeopleLogin` и `test/travels/TravelsLogin` — статические хелперы входа тестов People и My Travels; enum `PeopleAction` и `Notification` из `domain` отдают текст через `toString()`, а `FriendStatus` — кнопки и плашку через `actions()` и `waiting()`; enum `data/MockPhoto` отдаёт описание, страну и признак своего фото mock-ленты через `description()`, `country()` и `own()`, чтобы Page Objects принимали строки и не зависели от моков.

## Подводные камни

- Успешный snackbar или обновлённая карточка на фронте не доказывают сохранение: Apollo обновляет кэш из ответа мутации. Проверяй независимым чтением: `reload()` страницы, который сбрасывает кэш Apollo, или чтение другим пользователем свежим входом или переходом в его браузере (см. `FriendshipBetweenSessionsTest`).
- Таблицы People до прихода данных показывают индикатор загрузки (`progressbar` «Loading users»), а «There are no users yet» — только после ответа или при ошибке запроса: проверка пустой вкладки сначала ждёт это сообщение и только потом требует отсутствия `alert`, иначе пропустит ошибку, пришедшую позже.
- Page Objects не ждут ответов API: перед `reload()`, переходом или сменой вкладки тест проверяет видимый результат действия (сообщение об успехе, новое состояние строки).
- Скрипт `.claude/hooks/compile.sh` читает JSON хука из stdin: вручную не запускать, компилировать через `./gradlew -q :rfr-e2e:compileTestJava`.
- Проба, которая запускает образцы с `@UsePlaywright` через EngineTestKit, оборачивает прогон в `jupiter/probe/IsolatedRun`: Playwright 1.63 оставляет закрытый экземпляр в `ThreadLocal`, и второй вложенный прогон в том же потоке падает с «Playwright connection closed».
