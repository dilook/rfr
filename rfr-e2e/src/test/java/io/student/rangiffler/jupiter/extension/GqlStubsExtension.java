package io.student.rangiffler.jupiter.extension;

import com.microsoft.playwright.impl.junit.BrowserContextExtension;
import io.student.rangiffler.network.GqlStubs;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import java.util.Arrays;

public final class GqlStubsExtension implements ParameterResolver {

  private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(GqlStubsExtension.class);

  @Override
  public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
    return parameter.getParameter().getType().equals(GqlStubs.class)
        && context.getTestMethod()
        .map(method -> method.equals(parameter.getDeclaringExecutable()))
        .orElse(false);
  }

  @Override
  public GqlStubs resolveParameter(ParameterContext parameter, ExtensionContext context) {
    long count = Arrays.stream(parameter.getDeclaringExecutable().getParameterTypes())
        .filter(GqlStubs.class::equals)
        .count();
    if (count > 1) {
      throw new ParameterResolutionException(
          "Метод " + parameter.getDeclaringExecutable().getName() + " объявляет " + count +
              " GqlStubs параметров, но в основном контексте разрешен только один" +
              " используйте @Session(useStubs = true) для других контекстов"
      );
    }
    return context.getStore(NAMESPACE).computeIfAbsent(
        GqlStubs.class,
        key -> new GqlStubs(BrowserContextExtension.getOrCreateBrowserContext(context)),
        GqlStubs.class
    );
  }
}
