package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import io.student.rangiffler.network.GqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestReporter;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@UsePlaywright(PlaywrightOptions.class)
public class GqlStubsExtensionTest {

  @Test
  @DisplayName("Стабы основного контекста и сессии снимаются до закрытия контекстов без ошибок")
  void registeredStubsShouldBeRemovedBeforeContextsClose() {
    EngineExecutionResults results = run(PassedStub.class);
    assertEquals(
        Map.entry(1L, Map.of(
            "mainBefore", "stub", "mainAfter", "fallback", "mainClosed", "true",
            "sessionBefore", "stub", "sessionAfter", "fallback", "sessionClosed", "true"
        )),
        Map.entry(results.testEvents().succeeded().count(), entries(results)),
        "Стабы основного контекста или сессии не сняты до закрытия контекста"
    );
  }

  @Test
  @DisplayName("UI-тест получает один параметр GqlStubs")
  void uiTestShouldReceiveGqlStubs() {
    assertEquals(1L, run(SingleStub.class).testEvents().succeeded().count(), "UI-тест не получил GqlStubs");
  }

  @Test
  @DisplayName("Стабы доступны только в запросившей их сессии и отделены от стабов основного контекста")
  void guestSessionShouldOnlyGetItsOwnStubsWhenRequested() {
    assertEquals(
        Map.of("default", "false", "distinct", "true"),
        entries(run(GuestStubs.class)),
        "Стабы гостевой сессии не соответствуют useStubs или совпадают со стабами основного контекста"
    );
  }

  @Test
  @DisplayName("Два параметра GqlStubs приводят к ошибке разрешения параметров")
  void testMethodCannotDeclareTwoGqlStubsParameters() {
    assertEquals(
        ParameterResolutionException.class.getName() + ": Метод test объявляет 2 GqlStubs параметров, " +
            "но в основном контексте разрешен только один используйте @Session(useStubs = true) для других контекстов",
        failure(DuplicateStubs.class).toString(),
        "Тип или сообщение ошибки для двух параметров GqlStubs не совпали с ожидаемыми"
    );
  }

  private EngineExecutionResults run(Class<?> sample) {
    return new IsolatedRun(
        EngineTestKit.engine("junit-jupiter")
            .selectors(DiscoverySelectors.selectClass(sample))
            .configurationParameter(ProbeTargetCondition.ENABLED, "true")
            .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
    ).results();
  }

  private Map<String, String> entries(EngineExecutionResults results) {
    return results.allEvents().reportingEntryPublished().stream()
        .flatMap(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs().entrySet().stream())
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  private Throwable failure(Class<?> sample) {
    return run(sample).testEvents().failed().stream()
        .map(event -> event.getRequiredPayload(TestExecutionResult.class).getThrowable())
        .flatMap(Optional::stream)
        .findFirst()
        .orElseThrow(() -> new IllegalStateException("Образец " + sample.getSimpleName() + " не упал"));
  }

  @ProbeTarget
  @UiTest
  @TestInstance(TestInstance.Lifecycle.PER_CLASS)
  static class PassedStub {

    private List<StubbedContext> contexts = List.of();

    @Test
    void test(Page page, GqlStubs stubs, @Session(useStubs = true) GuestSession session, TestReporter reporter) {
      contexts = List.of(
          new StubbedContext(page, stubs, "main"),
          new StubbedContext(session.page(), session.stubs().orElseThrow(), "session")
      );
      contexts.forEach(context -> context.register(reporter));
    }

    @AfterAll
    void verifyCleanup(TestReporter reporter) {
      contexts.forEach(context -> context.verifyClosed(reporter));
    }
  }

  private record StubbedContext(Page page, GqlStubs stubs, String label) {

    private static final String URL = TestConfig.apiUrl() + "/graphql";

    void register(TestReporter reporter) {
      page.context().route(URL, new ProbeRoute("fallback"));
      try (GqlStubs checked = new GqlStubs(page.context())) {
        checked.add(new ProbeRoute("stub"));
        reporter.publishEntry(label + "Before", page.navigate(URL).text());
      }
      reporter.publishEntry(label + "After", page.navigate(URL).text());
      stubs.add(new ProbeRoute("stub"));
    }

    void verifyClosed(TestReporter reporter) {
      if (!page.context().isClosed()) {
        throw new IllegalStateException("Контекст " + label + " остался открыт после теста");
      }
      // Если штатная очистка пропущена, повторный close() обратится к закрытому контексту.
      stubs.close();
      reporter.publishEntry(label + "Closed", "true");
    }
  }

  private record ProbeRoute(String body) implements GqlOperation {

    @Override
    public void accept(Route route) {
      route.fulfill(new Route.FulfillOptions().setContentType("text/plain").setBody(body));
    }

    @Override
    public String toString() {
      return body;
    }
  }

  @ProbeTarget
  @UiTest
  static class SingleStub {

    @Test
    void test(GqlStubs stubs) {
      assertNotNull(stubs, "В параметр GqlStubs не передан стаб");
    }
  }

  @ProbeTarget
  @UiTest
  static class GuestStubs {

    @Test
    void test(GqlStubs main, @Session GuestSession guest, @Session(useStubs = true) GuestSession stubbed, TestReporter reporter) {
      reporter.publishEntry(Map.of(
          "default", String.valueOf(guest.stubs().isPresent()),
          "distinct", String.valueOf(stubbed.stubs().orElseThrow() != main)
      ));
    }
  }

  @ProbeTarget
  @UiTest
  static class DuplicateStubs {

    @Test
    void test(GqlStubs first, GqlStubs second) {
    }
  }
}
