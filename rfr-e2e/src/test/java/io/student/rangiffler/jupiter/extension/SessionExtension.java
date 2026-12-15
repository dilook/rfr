package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.impl.junit.BrowserExtension;
import com.microsoft.playwright.junit.Options;
import io.qameta.allure.Allure;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.session.fixture.GuestSessionFixture;
import io.student.rangiffler.session.fixture.SessionFixture;
import io.student.rangiffler.session.fixture.UserSessionFixture;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionConfigurationException;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.io.IOException;
import java.lang.reflect.Parameter;
import java.util.Optional;

/**
 * Сессии создаются в beforeTestExecution, а не в beforeEach: JUnit вызывает его после всех beforeEach, поэтому
 * пользователь из UserExtension к этому моменту уже создан, в каком бы порядке ни стояли аннотации и параметры.
 * Browser берётся у @UsePlaywright через BrowserExtension из внутреннего пакета Playwright, который может измениться
 * при обновлении библиотеки. Опции контекста и baseUrl Browser не хранит, поэтому они собираются из PlaywrightOptions
 * так же, как Playwright собирает контекст Page теста. Трасса контекста сессии запускается сразу после его создания, до
 * открытия страницы, чтобы в неё попал вход пользователя. Останавливается она в afterTestExecution: JUnit вызывает его,
 * даже если упал вход в beforeTestExecution, и раньше, чем закрывает фикстуры сессий из Store. Трассы останавливаются
 * все, даже если остановка одной упала, например на закрытом тестом контексте: первая ошибка несёт остальные как
 * suppressed, как в TearDown.
 */
public final class SessionExtension implements BeforeTestExecutionCallback, AfterTestExecutionCallback, ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(SessionExtension.class);

  @Override
  public void beforeTestExecution(ExtensionContext context) {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    for (int i = 0; i < parameters.length; i++) {
      if (parameters[i].isAnnotationPresent(Session.class)) {
        SessionFixture<?> fixture = fixture(parameters[i], i, context);
        context.getStore(NAMESPACE).put(i, fixture);
        fixture.create();
      }
    }
  }

  @Override
  public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    return parameterContext.isAnnotated(Session.class)
        && (parameterContext.getParameter().getType().equals(GuestSession.class)
        || parameterContext.getParameter().getType().equals(UserSession.class))
        && extensionContext.getTestMethod()
        .map(testMethod -> testMethod.equals(parameterContext.getDeclaringExecutable()))
        .orElse(false);
  }

  @Override
  public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext) {
    SessionFixture<?> fixture = extensionContext.getStore(NAMESPACE).get(parameterContext.getIndex(), SessionFixture.class);
    if (fixture == null) {
      throw new ParameterResolutionException(
          "Сессия для параметра " + parameterContext.getParameter() + " не создана в beforeTestExecution"
      );
    }
    return fixture.session();
  }

  private static SessionFixture<?> fixture(Parameter parameter, int index, ExtensionContext context) {
    boolean useStubs = parameter.getAnnotation(Session.class).useStubs();
    boolean user = parameter.isAnnotationPresent(User.class);
    if (parameter.getType().equals(GuestSession.class) && !user) {
      return guest(context, index, useStubs);
    }
    if (parameter.getType().equals(UserSession.class) && user) {
      return new UserSessionFixture(guest(context, index, useStubs), UserExtension.user(context, index));
    }
    throw new ExtensionConfigurationException(
        "@Session ставится на GuestSession без @User или на UserSession с @User, а стоит на " + parameter
    );
  }

  private static GuestSessionFixture guest(ExtensionContext test, int index, boolean useStubs) {
    return new GuestSessionFixture(
        () -> newContext(test),
        created -> {
          BrowserTimeoutExtension.configure(created);
          TraceExtension.startTraceAndSaveToStore(test, "session-" + index, created);
        },
        useStubs
    );
  }

  private static BrowserContext newContext(ExtensionContext test) {
    Optional<Theme.Mode> mode = ThemeExtension.mode(test);
    Browser.NewContextOptions options = new PlaywrightOptions().getOptions().contextOptions;
    mode.ifPresent(theme -> options.setColorScheme(theme.scheme()));
    BrowserContext browserContext = BrowserExtension.getOrCreateBrowser(test).newContext(options);
    mode.ifPresent(theme -> browserContext.addInitScript(theme.script()));
    return browserContext;
  }

  @Override
  public void afterTestExecution(ExtensionContext context) throws Exception {
    Parameter[] parameters = context.getRequiredTestMethod().getParameters();
    Exception failure = null;
    for (int i = 0; i < parameters.length; i++) {
      if (parameters[i].isAnnotationPresent(Session.class)) {
        try {
          TraceExtension.stopTraceAndAttachToReport(context, "session-" + i);
        } catch (IOException | RuntimeException e) {
          if (failure == null) {
            failure = e;
          } else {
            failure.addSuppressed(e);
          }
        }
      }
    }
    if (failure != null) {
      throw failure;
    }
  }
}
