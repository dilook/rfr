# rfr-e2e

E2E-тесты Rangiffler: JUnit 6.1.3, Playwright Java 1.63 (`@UsePlaywright`), Allure 3, spring-jdbc `JdbcTemplate` для фикстур, JUnit Platform TestKit для тестов расширений.

## Запуск

```bash
./gradlew :rfr-e2e:installPlaywright                      # один раз: браузер Chromium
./gradlew e2e                                             # UI-тесты с тегом ui, со сверкой схем БД, при каждом вызове
./gradlew e2e -Prfr.headless=false                        # с видимым браузером
./gradlew :rfr-e2e:test --tests '*RegistrationTest'       # один класс, без сверки схем БД
./gradlew :rfr-e2e:test --tests '*.jupiter.probe.*'       # тесты расширений, нужны MySQL и Chromium из installPlaywright
./gradlew :rfr-e2e:allureReport                           # rfr-e2e/build/reports/allure-report/allureReport/index.html
./gradlew :rfr-e2e:showTrace -Ptrace=build/traces/<пакет.Класс>.<метод>-<хеш>-<метка>.zip   # трасса контекста упавшего UI-теста в TraceViewer: метка test — контекст @UsePlaywright, session-<индекс параметра> — сессия; путь от rfr-e2e
```

Стенд: MySQL `:3306`, `rfr-auth :9001`, `rfr-api :8081`, фронт `:3001` (см. корневой README).

Тесты выполняются параллельно в 3 потока (`src/test/resources/junit-platform.properties`).

Перед первым классом с тегом `ui` в прогоне таски `e2e` `StandReadinessExtension` ждёт, пока MySQL не выполнит `SELECT 1`, а `rfr-auth`, `rfr-api` и
фронт не ответят по тем же признакам, что `scripts/wait-for-stand.sh`: опрос раз в 2 с, каждая попытка не дольше 5 с и
не дольше остатка срока, сначала по имени хоста, затем, для `http`, по каждому его адресу (`localhost` — это и
`127.0.0.1`, и `::1`: Vite слушает только IPv6), всего не дольше `rfr.standTimeout`. Таймаут ограничивает соединение и
ожидание ответа, но не чтение тела, а у MySQL — каждое чтение, а не попытку целиком, поэтому сервис, замолчавший на теле
ответа, или база, отвечающая по байту, могут задержать проверку за срок. Если время вышло, тесты не запускаются, а
ошибка называет молчащие сервисы и команду, которая их поднимает. IDE запускает тесты через `e2e --tests …`, поэтому
UI-тест из IDE при выключенном фронте падает с этой ошибкой, а не по таймауту Playwright; чтобы узнать об этом быстрее
180 с, добавьте `-Prfr.standTimeout=10` в Gradle-конфигурацию запуска IDE. Таска `e2e` запускает только классы с тегом
`ui`; у проб `jupiter/probe` этого тега нет, поэтому и из IDE их запускают через `:rfr-e2e:test`, а не через `e2e`.
Таска `:rfr-e2e:test` и `./gradlew build` стенд не ждут, как и классы без тега `ui` в любой таске.

Затем `StandSchemaExtension` сверяет схемы `rangiffler-auth` и `rangiffler-api` локальной MySQL с
Flyway-миграциями бэкендов текущего checkout'а и при расхождении не запускает тесты, а печатает команду, которая его
устраняет: перезапуск бэкендов для неприменённых миграций или удаление разошедшейся схемы для остальных случаев.
Таска `:rfr-e2e:test` и `./gradlew build` эту сверку пропускают. Порядок проверок задают строки
`src/test/resources/META-INF/services/org.junit.jupiter.api.extension.Extension`: сверке схем нужна поднятая MySQL.

После любого прогона `AllureEnvironmentExtension` пишет `environment.properties` в каталог результатов Allure
(`allure.results.directory`, по умолчанию `rfr-e2e/build/allure-results`): `frontUrl`, `authUrl`, `apiUrl`, `browser` и
`headless` из `PlaywrightOptions`, `commit` и `authSchemaVersion`/`apiSchemaVersion` — текущие версии Flyway схем, для прогона с классом под тегом `ui` (при недоступной MySQL — `unavailable`). Для прогона без UI-классов обе версии равны `none`. Короткий хеш коммита передаёт Gradle свойством `rfr.commit` (`git rev-parse --short HEAD`), сам тест git не запускает. Файл пишется и после упавшей проверки стенда: JUnit не вызывает `beforeAll`
extension'ов, стоящих после упавшего, поэтому `AllureEnvironmentExtension` стоит в файле сервисов первой.

## Конфигурация

`TestConfig` ищет значение по порядку: system property `rfr.<ключ>` → переменная окружения `RFR_<КЛЮЧ>` (точки заменяются
на `_`, например `RFR_FRONT_URL`) → значение по умолчанию. Из Gradle ключ передается как `-Prfr.<ключ>=…`: задача `test`
пробрасывает все свойства проекта `rfr.*` в тестовую JVM.

| Ключ | По умолчанию |
|---|---|
| `rfr.front.url` | `http://localhost:3001` |
| `rfr.auth.url` | `http://localhost:9001` |
| `rfr.api.url` | `http://localhost:8081` |
| `rfr.auth.jdbc.url` | `jdbc:mysql://localhost:3306/rangiffler-auth?serverTimezone=UTC` |
| `rfr.api.jdbc.url` | `jdbc:mysql://localhost:3306/rangiffler-api?serverTimezone=UTC` |
| `rfr.db.jdbc.url` | `jdbc:mysql://localhost:3306/?serverTimezone=UTC` — сервер без схемы, для временных схем проб |
| `rfr.standCheck` | `false`; таска `e2e` выставляет `true` |
| `rfr.standTimeout` | `180` — секунд на ожидание стенда |
| `rfr.stand.schema.check` | `false`; таска `e2e` выставляет `true` |
| `rfr.commit` | `unknown`; Gradle выставляет короткий хеш `HEAD` |
| `rfr.auth.migrations` | `filesystem:../rfr-auth/src/main/resources/db/migration/rangiffler-auth` |
| `rfr.api.migrations` | `filesystem:../rfr-api/src/main/resources/db/migration/rangiffler-api` |
| `rfr.db.username` / `rfr.db.password` | `root` / `secret` |
| `rfr.headless` | `true` |
| `rfr.action.timeout` | `5` — секунд на одно действие Playwright: клик, ввод, ожидание элемента или ответа |
| `rfr.navigation.timeout` | `30` — секунд на переход Playwright: `navigate`, `reload`, `waitForURL` |
| `rfr.viewport.width` / `rfr.viewport.height` | `1920` / `1080` — размер окна браузера |
| `rfr.trace.dir` | `build/traces` — каталог трасс упавших UI-тестов, относительно `rfr-e2e`; старые трассы не удаляются |

Браузер всегда Chromium, атрибут для `getByTestId` — `data-test-id` (`jupiter/extension/PlaywrightOptions`).

## Архитектура

Один source set `src/test`, пакет `io.student.rangiffler`:

| Пакет | Что лежит |
|---|---|
| `config` | `TestConfig` — единственная точка чтения настроек |
| `jupiter` | всё про JUnit: `annotation` (`@UiTest` — UI-тест: тег `ui`, `@UsePlaywright` с `PlaywrightOptions`, `BrowserTimeoutExtension`, `TraceExtension` и `GqlStubsExtension`; `@User` с `friends`, `incomeInvitations` и `outcomeInvitations`, `@StaticUser`, `@Session` — дополнительная сессия браузера на параметре `UserSession` с `@User` или `GuestSession`, `@ProbeTarget`), `extension` (`PlaywrightOptions` — опции браузера для `@UsePlaywright`; `BrowserTimeoutExtension` — тайм-ауты действий и переходов Playwright на контексте браузера теста, их же `configure()` задаёт контекстам сессий; `TraceExtension` — трасса каждого контекста браузера теста, сохраняется в `rfr.trace.dir` и прикладывается к Allure только у упавших тестов, трассы сессий запускает и останавливает `SessionExtension` через `TraceExtension.startTraceAndSaveToStore()` и `TraceExtension.stopTraceAndAttachToReport()`, и только у теста с подключённым `TraceExtension`; `UserExtension` — создаёт пользователя для каждого параметра с `@User` и отдаёт его по индексу параметра через `user()`, `UsersQueueExtension`; `SessionExtension` — создаёт сессии `@Session` в `beforeTestExecution` из браузера `@UsePlaywright`, с трассой каждого контекста при подключённом `TraceExtension`; `SuiteExtension` — extension уровня всего прогона, его исполняет `SuiteRun` из корневого Store; `AllureEnvironmentExtension` — окружение прогона в отчёте Allure, `StandReadinessExtension` — ожидание стенда и `StandSchemaExtension` — сверка схем БД с миграциями бэкендов, все подключены через ServiceLoader именно в этом порядке), `condition` (`ProbeTargetCondition` — класс-образец выполняется только из EngineTestKit), `probe` (`UserExtensionTest`, `UsersQueueExtensionTest`, `SuiteExtensionTest`, `StandReadinessExtensionTest`, `AllureEnvironmentExtensionTest`, `TraceExtensionTest`, `SessionExtensionTest`, `GqlStubsExtensionTest` — тесты расширений через EngineTestKit; `MigrationDbClientTest` — сверка схемы на временной схеме MySQL) |
| `data` | тестовые данные и их владельцы: `TestUser`, `UserRequest` — описание пользователя из `@User`, собирает цепочку `UserFixture`, `MockPhoto` — фото mock-ленты rfr-api с описанием, страной и признаком своего фото, которые тесты ленты передают в Page Objects вместо литералов; `fixture` — `UserFixture` и её реализации: `SingleUserFixture` и декораторы `UserWithFriendsFixture`, `UserWithIncomeInvitationsFixture`, `UserWithOutcomeInvitationsFixture`, `StaticUserFixture` — пользователь из общего пула, берётся из очереди и возвращается в неё; `clients` — `AuthUserDbClient`, `ApiUserDbClient`, `MigrationDbClient` — Flyway validate одной схемы и команда исправления расхождения, `TemporarySchemaDbClient` — временная схема с каталогом миграций для проб |
| `stand` | стенд под тестами: `Stand` ждёт готовности всех сервисов стенда до общего срока, `StandService` — готовность одного сервиса: `JdbcStandService` (JDBC-подключение выполняет `SELECT 1`), `HttpStandService` (подходящий HTTP-статус) |
| `domain` | понятия предметной области, общие для страниц и тестов: enum `PeopleAction` (кнопки строки People) и `Notification` (тексты сообщений snackbar) хранят только тексты, `FriendStatus` — статус дружбы, как в GraphQL-схеме, с кнопками строки People и плашкой Waiting... для него; локаторы строят компоненты `ui` |
| `utils` | `RandomDataUtils` генерирует случайные username и password. `TearDown` выполняет независимые шаги очистки данных и сессий |
| `ui` | `page` — Page Objects, `component` — общие части страниц: `HeaderComponent`, `PeopleTable` и строка `PeopleRow`, `Snackbar` — проверка сообщений snackbar; тексты кнопок и сообщений берутся из `domain` |
| `session` | дополнительные сессии браузера для теста: `UserSession` — пользователь, вошедший через UI в своём контексте, `GuestSession` — контекст без входа; `fixture` — `SessionFixture` и её реализации `GuestSessionFixture` (владеет контекстом браузера) и декоратор `UserSessionFixture` (вход через UI) |
| `network` | ожидание и перехват GraphQL. `AwaitedGqlOperation` регистрирует ожидание ответа на `Page` перед действием. `GqlStubs` регистрирует каждую `GqlOperation` как отдельный обработчик Playwright и снимает её через `unroute()`. `StubbedOperation` возвращает готовое тело, `PatchedOperation` меняет значения по JSONPath в ответе стенда, `HeldOperation` удерживает запросы. `GqlRequest` читает JSON-тело POST к `/graphql` API через Jackson 3 и сразу сообщает об отсутствующем теле, невалидном JSON или неверном `operationName` |
| `test` | тесты по фичам: `auth` (вход), `web` (регистрация), `profile`, `people` (друзья и приглашения), `travels` (лента My Travels), …; в пакете фичи может лежать хелпер, например хелпер входа (`people/PeopleLogin`, `travels/TravelsLogin`) |

### Код UI-тестов

Сценарии в `test` выполняют действия и проверки через Page Objects из `ui`. Локаторы принадлежат страницам и компонентам.
Для ожидания GraphQL-ответа или подмены операции тест использует `network`. Из инфраструктуры с этим пакетом работают
`GqlStubsExtension` и классы сессий. Page Objects от `network` не зависят.

SQL для подготовки и очистки тестовых данных находится в `data/clients`. Пакеты `data` и `session` не зависят от JUnit.
Расширения в `jupiter/extension` управляют жизненным циклом фикстур через JUnit Store.

В `beforeEach` расширение `UserExtension` готовит пользователя для каждого параметра тестового метода с `@User`.
Фикстура попадает в Store по индексу параметра до вызова `create()`. Параметр `@User TestUser` получает самого пользователя.
Для `@Session @User UserSession` расширение `SessionExtension` в `beforeTestExecution` берёт пользователя по тому же индексу,
а фикстура сессии выполняет вход через UI в отдельном контексте. За удаление пользователя отвечает фикстура из Store `UserExtension`.

### GraphQL в UI-тестах

`stubs.shouldPatchBody(name, path, value)` получает ответ стенда и подменяет значения по JSONPath. Регистрируйте стаб до
действия, которое отправляет запрос. Если путь не нашёл ни одного значения, обработчик прерывает запрос и сообщает об ошибке.
Путь с несколькими совпадениями подменяет каждое из них, поэтому для одной карточки выбирайте её по уникальному описанию.
В `MyTravelsMockTest` тест выбирает Амстердам по описанию, передаёт новое число лайков и проверяет, что счётчик Парижа
по-прежнему совпадает с исходным значением из `MockPhoto`.

```java
stubs.shouldPatchBody(
    "GetFeed",
    "$.data.feed.photos.edges[?(@.node.description == '%s')].node.likes.total".formatted(MockPhoto.AMSTERDAM.description()),
    37
);
```

В отключённом через `@Disabled` сценарии `PhotoDeleteTest` первые четыре фото приходят со стенда. Перед удалением Амстердама тест регистрирует
`stubs.shouldReturnBody("GetFeed", "/graphql/feed-without-amsterdam.json")`.
Теперь каждый `GetFeed` получает полный JSON-ответ из `src/test/resources`, а `DeletePhoto` уходит на стенд.
После уведомления тест перезагружает страницу, дожидается ответа и проверяет, что осталось три фото и Амстердам исчез.

```java
new AwaitedGqlOperation(page, "GetFeed", travels::reload).await();
```

Тест с `@UiTest` может объявить один параметр `GqlStubs` для основного браузерного контекста. Для дополнительного
контекста используйте `@Session(useStubs = true)` и `session.stubs().orElseThrow()`. Основные стабы закрывает Store `GqlStubsExtension`.
В дополнительной сессии `GuestSessionFixture.close()` через `TearDown` сначала снимает обработчики этой сессии, затем закрывает её контекст.

`stubs.hold("GetFeed")` возвращает `HeldOperation`. Он удерживает запросы к этой операции до `release()`, который
продолжает их через `Route.fallback()`. Вызовите `release()` перед ожиданием ответа или проверкой результата загрузки.

`stubs.error("GetFeed", GqlErrorType.NOT_FOUND, "Лента не найдена")` подменяет ответ указанной операции на HTTP 200
с GraphQL-ошибкой. Сообщение попадает в `errors[].message`, тип — в `errors[].extensions.classification`.

## Тесты расширений

Правила написания UI-сценариев выше относятся к пакету `test`. Пробы в `jupiter/probe` проверяют саму инфраструктуру.
Например, `SessionExtensionTest` намеренно закрывает контекст, чтобы воспроизвести ошибку очистки.

Образцы с `@ProbeTarget` объявлены в том же файле, что и проба, как отдельные `final`-классы верхнего уровня
с доступом в пределах пакета. Например, `UiSample` находится в `AllureEnvironmentExtensionTest.java`.
Проба запускает образцы через `EngineTestKit` с параметром `probe.enabled=true` и проверяет события прогона
и состояние после закрытия Store — записи в БД для `@User` и очередь пула для `@StaticUser`.
Полученные от расширения данные образец публикует через `TestReporter`.

При обычном запуске JUnit обнаруженные образцы отключены и отображаются в отчёте как `skipped`.
Задача `e2e` исключает тег `probe`, который добавляет `@ProbeTarget`, поэтому даже образцы с тегом `ui`,
такие как `UiSample`, в отчёт этой задачи не попадают.

Образцы с `@UsePlaywright` запускаются через `IsolatedRun` — каждый вложенный прогон в
своём потоке: Playwright 1.63 закрывает свой экземпляр в конце прогона, но оставляет его в `ThreadLocal`, и второй
прогон в том же потоке упал бы с «Playwright connection closed».

## Агент

Page Objects пишет Claude Code по skill `rfr-page-objects`; UI исследуется через Playwright MCP (`.mcp.json`).

Доказательство корректности теста - запуск gradle таски.
