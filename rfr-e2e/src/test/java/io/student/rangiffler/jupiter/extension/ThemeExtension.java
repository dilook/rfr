package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.annotation.Theme;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.AnnotationSupport;

import java.util.Optional;
import java.util.function.Consumer;

public class ThemeExtension implements BeforeEachCallback {
  @Override
  public void beforeEach(ExtensionContext context) {
    mode(context).ifPresent(mode -> Allure.step("Включить тему " + mode + " до первой загрузки страницы", () -> {
      BrowserContext browserContext = BrowserContextExtension.getOrCreateBrowserContext(context);
      browserContext.addInitScript(mode.script());
      browserContext.pages().forEach(emulate(mode));
      browserContext.onPage(emulate(mode));
    }));
  }

  private @NonNull Consumer<Page> emulate(Theme.Mode mode) {
    return page -> page.emulateMedia(new Page.EmulateMediaOptions().setColorScheme(mode.scheme()));
  }

  static Optional<Theme.Mode> mode(ExtensionContext context) {
    Optional<Theme> annotation = AnnotationSupport.findAnnotation(context.getTestMethod(), Theme.class)
        .or(() -> AnnotationSupport.findAnnotation(context.getRequiredTestClass(), Theme.class, context.getEnclosingTestClasses()));
    return annotation.map(Theme::value);
  }
}
