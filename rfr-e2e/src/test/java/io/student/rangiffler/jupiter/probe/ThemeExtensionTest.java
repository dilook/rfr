package io.student.rangiffler.jupiter.probe;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.junit.UsePlaywright;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.PlaywrightOptions;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.ui.page.WelcomePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestReporter;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.engine.reporting.ReportEntry;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ThemeExtensionTest {

  @Test
  @DisplayName("@Theme(DARK) на методе включает тёмную тему страницы")
  void darkThemeOnMethodRendersDarkPage() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(MethodThemeTest.class),
        "Страница не открылась в тёмной теме, заданной на методе"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) на методе переопределяет @Theme(LIGHT) на классе")
  void methodThemeOverridesClassTheme() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(ClassThemeTest.class),
        "Тёмная тема метода не переопределила светлую тему класса"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) на классе включает тёмную тему для метода без аннотации")
  void classThemeAppliesToTestMethod() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(DarkClassThemeTest.class),
        "Для метода без аннотации не применилась тёмная тема класса"
    );
  }

  @Test
  @DisplayName("@Theme(LIGHT) на методе переопределяет @Theme(DARK) на классе")
  void lightMethodOverridesDarkClass() {
    assertEquals(
        Map.of("theme", "light", "bgColor", "rgb(244, 246, 245)"),
        entry(LightMethodThemeTest.class),
        "Светлая тема метода не переопределила тёмную тему класса"
    );
  }

  @Test
  @DisplayName("Без @Theme страница открывается в светлой теме")
  void pageWithoutThemeUsesLightMode() {
    assertEquals(
        Map.of("theme", "light", "bgColor", "rgb(244, 246, 245)"),
        entry(NoAnnoTest.class),
        "Без @Theme страница не открылась в светлой теме по умолчанию"
    );
  }

  @Test
  @DisplayName("Тест в @Nested наследует тёмную тему внешнего класса")
  void outerClassThemeReachesNestedClass() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(OuterThemeTest.class),
        "Тест в @Nested не унаследовал тёмную тему внешнего класса"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) на методе включает тёмную тему в гостевой сессии")
  void themeReachesSessionContext() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(SessionThemeTest.class),
        "В гостевой сессии не применилась тёмная тема, заданная на методе"
    );
  }

  @Test
  @DisplayName("Новая страница основного контекста открывается в тёмной теме")
  void themeReachesNewPage() {
    assertEquals(
        Map.of("theme", "dark", "bgColor", "rgb(15, 21, 19)"),
        entry(NewPageThemeTest.class),
        "Новая страница основного контекста не открылась в тёмной теме"
    );
  }

  @Test
  @DisplayName("@Theme не открывает страницу основного контекста, если тест использует только @Session")
  void themeDoesNotOpenMainPageForSessionOnlyTest() {
    assertEquals(
        Map.of("pages", "0"),
        entry(SessionOnlyThemeTest.class),
        "@Theme не должна открывать страницу основного контекста для теста без параметра Page"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) включает эмуляцию тёмной цветовой схемы на основной странице")
  void themeEmulatesBrowserColorScheme() {
    assertEquals(
        Map.of("prefersDark", "true"),
        entry(BrowserSchemeTest.class),
        "Браузер не эмулирует тёмную цветовую схему на основной странице"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) включает эмуляцию тёмной цветовой схемы на новой странице основного контекста")
  void themeEmulatesNewPageColorScheme() {
    assertEquals(
        Map.of("prefersDark", "true"),
        entry(NewPageSchemeTest.class),
        "Браузер не эмулирует тёмную цветовую схему на новой странице основного контекста"
    );
  }

  @Test
  @DisplayName("@Theme(DARK) включает эмуляцию тёмной цветовой схемы в гостевой сессии")
  void themeEmulatesSessionColorScheme() {
    assertEquals(
        Map.of("prefersDark", "true"),
        entry(SessionSchemeTest.class),
        "Браузер не эмулирует тёмную цветовую схему в гостевой сессии"
    );
  }

  private Map<String, String> entry(Class<?> sample) {
    return run(sample).allEvents().reportingEntryPublished().stream()
        .flatMap(event -> event.getRequiredPayload(ReportEntry.class).getKeyValuePairs().entrySet().stream())
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
  }

  private static EngineExecutionResults run(Class<?> sample) {
    return new IsolatedRun(
        EngineTestKit.engine("junit-jupiter")
            .selectors(DiscoverySelectors.selectClass(sample))
            .configurationParameter(ProbeTargetCondition.ENABLED, "true")
            .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
    ).results();
  }

}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class MethodThemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkTest(Page page, TestReporter testReporter) {
    new ThemeReport(page).publish(testReporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
@Theme(Theme.Mode.LIGHT)
final class ClassThemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void lightTest(Page page, TestReporter testReporter) {
    new ThemeReport(page).publish(testReporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class NoAnnoTest {

  @Test
  void lightTest(Page page, TestReporter testReporter) {
    new ThemeReport(page).publish(testReporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
@Theme(Theme.Mode.DARK)
final class OuterThemeTest {

  @Nested
  final class Inner {

    @Test
    void darkTest(Page page, TestReporter reporter) {
      new ThemeReport(page).publish(reporter);
    }
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class SessionThemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkTest(@Session GuestSession guest, TestReporter reporter) {
    new ThemeReport(guest.page()).publish(reporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class NewPageThemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkTest(Page page, TestReporter reporter) {
    try (Page tab = page.context().newPage()) {
      new ThemeReport(tab).publish(reporter);
    }
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class SessionOnlyThemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void sessionOnly(@Session GuestSession guest, TestReporter reporter) {
    BrowserContext session = guest.page().context();
    int pages = session.browser().contexts().stream()
        .filter(context -> context != session)
        .mapToInt(context -> context.pages().size())
        .sum();
    reporter.publishEntry("pages", String.valueOf(pages));
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
@Theme(Theme.Mode.DARK)
final class DarkClassThemeTest {

  @Test
  void darkTest(Page page, TestReporter reporter) {
    new ThemeReport(page).publish(reporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
@Theme(Theme.Mode.DARK)
final class LightMethodThemeTest {

  @Test
  @Theme(Theme.Mode.LIGHT)
  void lightTest(Page page, TestReporter reporter) {
    new ThemeReport(page).publish(reporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class BrowserSchemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkScheme(Page page, TestReporter reporter) {
    new SchemeReport(page).publish(reporter);
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class NewPageSchemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkScheme(Page page, TestReporter reporter) {
    try (Page tab = page.context().newPage()) {
      new SchemeReport(tab).publish(reporter);
    }
  }
}

@ProbeTarget
@UsePlaywright(PlaywrightOptions.class)
final class SessionSchemeTest {

  @Test
  @Theme(Theme.Mode.DARK)
  void darkScheme(@Session GuestSession guest, TestReporter reporter) {
    new SchemeReport(guest.page()).publish(reporter);
  }
}

record SchemeReport(Page page) {

  void publish(TestReporter reporter) {
    reporter.publishEntry("prefersDark", page.evaluate("matchMedia('(prefers-color-scheme: dark)').matches").toString());
  }
}

record ThemeReport(Page page) {

  void publish(TestReporter reporter) {
    new WelcomePage(page).open().checkThatUserIsLoggedOut();
    reporter.publishEntry(Map.of(
        "theme", page.locator("html").getAttribute("class"),
        "bgColor", page.locator("body").evaluate("el => getComputedStyle(el).backgroundColor").toString()
    ));
  }
}
