package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Route;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

public final class GqlStubs implements AutoCloseable {

  private final BrowserContext context;
  private final String url;
  private final List<GqlOperation> operations = new ArrayList<>();
  private final Consumer<Route> handler = this::handle;

  public GqlStubs(BrowserContext context) {
    this.context = context;
    this.url = TestConfig.apiUrl() + "/graphql";
  }

  @Step("Зарегистрировать стаб GraphQL-операции {operation}")
  public void stub(GqlOperation operation) {
    operations.add(Objects.requireNonNull(operation));
    if (operations.size() == 1) {
      context.route(url, handler);
    }
  }

  @Override
  public void close() {
    if (!operations.isEmpty()) {
      context.unroute(url, handler);
      operations.clear();
    }
  }

  private void handle(Route route) {
    String name;
    try {
      name = new GqlRequest(route.request()).operationName();
    } catch (IllegalStateException ignored) {
      // Запросы без имени операции, включая CORS preflight, должны дойти до сервера.
      route.fallback();
      return;
    }
    operations.stream()
        .filter(operation -> name.equals(operation.name()))
        .findFirst()
        .ifPresentOrElse(operation -> operation.fulfill(route), route::fallback);
  }
}
