package io.student.rangiffler.jupiter.probe;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.StandReadinessExtension;
import io.student.rangiffler.stand.Stand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверяет StandReadinessExtension на подставном стенде: rfr-auth, rfr-api и фронт заменяет HttpServer на эфемерном
 * порту, а MySQL остаётся настоящей локальной, как в остальных пробах. Extension собирает обёртка StubbedStand из
 * параметров EngineTestKit, потому что JUnit создаёт расширения из @ExtendWith конструктором без аргументов.
 */
class StandReadinessExtensionTest {

  private static final String CHECK = "probe.stand.check";
  private static final String TIMEOUT = "probe.stand.timeout";
  private static final String URL = "probe.stand.url";
  private static final String JDBC = "probe.stand.jdbc";

  @Test
  @DisplayName("Проверка стенда выполняется один раз на прогон, сколько бы UI-классов в нём ни было")
  void checkShouldRunOnceForAllUiClasses() throws IOException {
    try (FakeService oneClassService = new FakeService(Duration.ZERO).start();
         FakeService twoClassService = new FakeService(Duration.ZERO).start()) {
      EngineExecutionResults oneClassRun = run(oneClassService.url(), "true", "1", TestConfig.dbJdbcUrl(), Guarded.class);
      EngineExecutionResults twoClassRun = run(twoClassService.url(), "true", "1", TestConfig.dbJdbcUrl(), Guarded.class, Second.class);
      assertEquals(
          List.of(1L, 2L, oneClassService.hits()),
          List.of(
              oneClassRun.testEvents().succeeded().count(),
              twoClassRun.testEvents().succeeded().count(),
              twoClassService.hits()
          ),
          "Проверка стенда запускается не один раз перед запуском всех тестов или образцы не выполнились успешно"
      );
    }
  }

  @Test
  @DisplayName("Сервис начал отвечать через 2 с — тесты выполняются")
  void testsShouldRunWhenServiceAnswersLate() throws IOException {
    try (FakeService service = new FakeService(Duration.ofSeconds(2)).start()) {
      assertEquals(
          1L,
          run(service.url(), "true", "20").testEvents().succeeded().count(),
          "Тест не выполнился, хотя сервис начал отвечать до таймаута"
      );
    }
  }

  @Test
  @DisplayName("Сервис не ответил за таймаут — тесты не выполняются")
  void testsShouldNotRunWhenServiceStaysSilent() throws IOException {
    try (FakeService service = new FakeService(Duration.ofDays(1)).start()) {
      assertEquals(
          0L,
          run(service.url(), "true", "1").testEvents().started().count(),
          "Тест выполнился, хотя сервис так и не ответил"
      );
    }
  }

  @Test
  @DisplayName("Сервис принял соединение и завис — проверка ждёт его до срока, но не дольше")
  void checkShouldFailByDeadlineWhenServiceHangs() throws IOException {
    try (HangingPort port = new HangingPort().start()) {
      assertEquals(
          List.of(0L, true, true),
          deadlineOutcome(port.url(), TestConfig.dbJdbcUrl(), "rfr-auth"),
          "Проверка не дождалась срока, не уложилась в него или не назвала зависший сервис"
      );
    }
  }

  @Test
  @DisplayName("MySQL принял соединение и молчит — проверка ждёт её до срока, но не дольше")
  void checkShouldFailByDeadlineWhenMysqlHangs() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start(); HangingPort port = new HangingPort().start()) {
      assertEquals(
          List.of(0L, true, true),
          deadlineOutcome(service.url(), port.jdbcUrl(), "MySQL"),
          "Проверка не дождалась срока, не уложилась в него или не назвала зависшую MySQL"
      );
    }
  }

  @Test
  @DisplayName("Сервис не ответил за таймаут — в ошибке есть имя сервиса")
  void failureShouldNameSilentService() throws IOException {
    try (FakeService service = new FakeService(Duration.ofDays(1)).start()) {
      assertTrue(
          failures(run(service.url(), "true", "1")).anyMatch(message -> message.contains("rfr-gql-client")),
          "Ошибка не называет сервис, который не ответил"
      );
    }
  }

  @Test
  @DisplayName("Порт MySQL открыт, но SELECT 1 не выполняется — в ошибке есть MySQL")
  void failureShouldNameMysqlWhenPortAnswersWithoutDatabase() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start(); FakePort port = new FakePort().start()) {
      assertTrue(
          failures(run(service.url(), "true", "1", port.jdbcUrl())).anyMatch(message -> message.contains("MySQL")),
          "Ошибка не называет MySQL, хотя на её порту отвечает не база"
      );
    }
  }

  @Test
  @DisplayName("Сервис слушает только IPv6, а адрес задан как localhost — тесты выполняются")
  void testsShouldRunWhenServiceListensOnlyOnIpv6Localhost() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO, InetAddress.getByName("::1")).start()) {
      assertEquals(
          1L,
          run(service.url("localhost"), "true", "3").testEvents().succeeded().count(),
          "Тест не выполнился, хотя сервис отвечает на localhost по IPv6"
      );
    }
  }

  @Test
  @DisplayName("К сервису не приходит запрос с апгрейдом до HTTP/2")
  void serviceShouldNotReceiveHttp2Upgrade() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start()) {
      run(service.url(), "true", "3");
      assertEquals(0, service.upgrades(), "Проверка попросила апгрейд до HTTP/2, на котором Vite зависает");
    }
  }

  @Test
  @DisplayName("Сервис отвечает по имени хоста — запрос приходит с исходным Host")
  void serviceShouldReceiveOriginalHost() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start()) {
      run(service.url("localhost"), "true", "3");
      assertEquals(
          List.of(URI.create(service.url("localhost")).getAuthority()),
          service.hosts(),
          "Проверка подменила Host на IP-адрес, хотя сервис отвечал по имени хоста"
      );
    }
  }

  @Test
  @DisplayName("Проверка выключена — образец выполняется, а к сервису нет ни одного запроса")
  void disabledCheckShouldNotCallService() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start()) {
      assertEquals(
          List.of(1L, 0),
          List.of(run(service.url(), "false", "1").testEvents().succeeded().count(), service.hits()),
          "Выключенная проверка обратилась к сервису или образец не выполнился"
      );
    }
  }

  @Test
  @DisplayName("Класс без тега не ждёт стенд — образец выполняется, а к сервису нет ни одного запроса")
  void untaggedClassShouldNotCallService() throws IOException {
    try (FakeService service = new FakeService(Duration.ZERO).start()) {
      assertEquals(
          List.of(1L, 0),
          List.of(
              run(service.url(), "true", "1", TestConfig.dbJdbcUrl(), Untagged.class).testEvents().succeeded().count(),
              service.hits()
          ),
          "Класс без тега ждал стенд или образец не выполнился"
      );
    }
  }

  private static EngineExecutionResults run(String url, String check, String timeout) {
    return run(url, check, timeout, TestConfig.dbJdbcUrl());
  }

  private static EngineExecutionResults run(String url, String check, String timeout, String jdbcUrl) {
    return run(url, check, timeout, jdbcUrl, Guarded.class);
  }

  private static EngineExecutionResults run(String url, String check, String timeout, String jdbcUrl, Class<?>... target) {
    return EngineTestKit.engine("junit-jupiter")
        .selectors(DiscoverySelectors.selectClasses(target))
        .configurationParameter(ProbeTargetCondition.ENABLED, "true")
        // Автоопределение подключило бы к образцам AllureJupiter и Stand*Extension из ServiceLoader.
        .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
        .configurationParameter(CHECK, check)
        .configurationParameter(TIMEOUT, timeout)
        .configurationParameter(URL, url)
        .configurationParameter(JDBC, jdbcUrl)
        .execute();
  }

  /**
   * Прогон образца со сроком 1 с: сколько тестов стартовало, названа ли служба в ошибке и закончилась ли проверка не
   * раньше срока и не позже чем через 3 с.
   */
  private static List<Object> deadlineOutcome(String url, String jdbcUrl, String name) {
    Instant start = Instant.now();
    EngineExecutionResults results = run(url, "true", "1", jdbcUrl);
    Duration elapsed = Duration.between(start, Instant.now());
    return List.of(
        results.testEvents().started().count(),
        failures(results).anyMatch(message -> message.contains(name)),
        elapsed.compareTo(Duration.ofSeconds(1)) >= 0 && elapsed.compareTo(Duration.ofSeconds(3)) < 0
    );
  }

  private static Stream<String> failures(EngineExecutionResults results) {
    return results.containerEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable().orElseThrow().getCause())
        .filter(Objects::nonNull)
        .map(Throwable::getMessage);
  }

  /**
   * Подставной HTTP-сервис на эфемерном порту: до момента готовности отвечает 503, после — 200, и запоминает заголовки
   * каждого запроса.
   */
  private static final class FakeService implements HttpHandler, AutoCloseable {

    private final HttpServer server;
    private final Instant readiness;
    private final Queue<Headers> requests;

    FakeService(Duration delay) throws IOException {
      this(delay, InetAddress.getLoopbackAddress());
    }

    FakeService(Duration delay, InetAddress address) throws IOException {
      this(
          HttpServer.create(new InetSocketAddress(address, 0), 0),
          Instant.now().plus(delay),
          new ConcurrentLinkedQueue<>()
      );
    }

    FakeService(HttpServer server, Instant readiness, Queue<Headers> requests) {
      this.server = server;
      this.readiness = readiness;
      this.requests = requests;
    }

    FakeService start() {
      server.createContext("/", this);
      server.start();
      return this;
    }

    String url() {
      return url(server.getAddress().getHostString());
    }

    String url(String host) {
      return "http://" + host + ":" + server.getAddress().getPort();
    }

    int hits() {
      return requests.size();
    }

    int upgrades() {
      return Math.toIntExact(requests.stream().filter(headers -> headers.containsKey("Upgrade")).count());
    }

    List<String> hosts() {
      return requests.stream().map(headers -> headers.getFirst("Host")).distinct().toList();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
      requests.add(exchange.getRequestHeaders());
      exchange.sendResponseHeaders(Instant.now().isBefore(readiness) ? 503 : 200, -1);
      exchange.close();
    }

    @Override
    public void close() {
      server.stop(0);
    }
  }

  /**
   * Подставной порт MySQL на эфемерном порту: принимает TCP-соединение и сразу закрывает его, не отвечая как база.
   */
  private static final class FakePort implements AutoCloseable {

    private final ServerSocket socket;

    FakePort() throws IOException {
      this(new ServerSocket(0, 50, InetAddress.getLoopbackAddress()));
    }

    FakePort(ServerSocket socket) {
      this.socket = socket;
    }

    FakePort start() {
      Thread.ofVirtual().start(() -> {
        while (!socket.isClosed()) {
          try {
            socket.accept().close();
          } catch (IOException e) {
            return;
          }
        }
      });
      return this;
    }

    String jdbcUrl() {
      return "jdbc:mysql://" + socket.getInetAddress().getHostAddress() + ":" + socket.getLocalPort() + "/?serverTimezone=UTC";
    }

    @Override
    public void close() throws IOException {
      socket.close();
    }
  }

  /**
   * Подставной сервис на эфемерном порту, который принимает соединения и молчит, пока его не закроют.
   */
  private static final class HangingPort implements AutoCloseable {

    private final ServerSocket socket;
    private final Queue<Socket> connections;

    HangingPort() throws IOException {
      this(new ServerSocket(0, 50, InetAddress.getLoopbackAddress()), new ConcurrentLinkedQueue<>());
    }

    HangingPort(ServerSocket socket, Queue<Socket> connections) {
      this.socket = socket;
      this.connections = connections;
    }

    HangingPort start() {
      Thread.ofVirtual().start(() -> {
        while (!socket.isClosed()) {
          try {
            connections.add(socket.accept());
          } catch (IOException e) {
            return;
          }
        }
      });
      return this;
    }

    String url() {
      return "http://" + socket.getInetAddress().getHostAddress() + ":" + socket.getLocalPort();
    }

    String jdbcUrl() {
      return "jdbc:mysql://" + socket.getInetAddress().getHostAddress() + ":" + socket.getLocalPort() + "/?serverTimezone=UTC";
    }

    @Override
    public void close() throws IOException {
      socket.close();
      for (Socket connection : connections) {
        connection.close();
      }
    }
  }

  /**
   * Собирает StandReadinessExtension с тегом probe-stand и стендом из параметров пробы и отдаёт ему свой контекст класса.
   */
  static final class StubbedStand implements BeforeAllCallback {

    @Override
    public void beforeAll(ExtensionContext context) {
      new StandReadinessExtension(
          Boolean.parseBoolean(parameter(context, CHECK)),
          "probe-stand",
          new Stand(
              parameter(context, JDBC), parameter(context, URL), parameter(context, URL), parameter(context, URL),
              Duration.ofSeconds(Long.parseLong(parameter(context, TIMEOUT)))
          )
      ).beforeAll(context);
    }

    private String parameter(ExtensionContext context, String key) {
      return context.getConfigurationParameter(key)
          .orElseThrow(() -> new IllegalStateException("Проба не передала образцу параметр " + key));
    }
  }
}

@ProbeTarget
@Tag("probe-stand")
@ExtendWith(StandReadinessExtensionTest.StubbedStand.class)
final class Second {

  @Test
  void test() {
  }
}

@ProbeTarget
@Tag("probe-stand")
@ExtendWith(StandReadinessExtensionTest.StubbedStand.class)
final class Guarded {

  @Test
  void test() {
  }
}

@ProbeTarget
@ExtendWith(StandReadinessExtensionTest.StubbedStand.class)
final class Untagged {

  @Test
  void test() {
  }
}
