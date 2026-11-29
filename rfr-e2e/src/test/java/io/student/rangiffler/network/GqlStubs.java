package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.utils.TearDown;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class GqlStubs implements AutoCloseable {

  private final BrowserContext context;
  private final String url;
  private final List<GqlOperation> operations = new ArrayList<>();

  public GqlStubs(BrowserContext context) {
    this.context = context;
    this.url = TestConfig.apiUrl() + "/graphql";
  }

  @Step("Зарегистрировать стаб GraphQL-операции {operation}")
  public void add(GqlOperation operation) {
    operations.add(Objects.requireNonNull(operation));
    context.route(url, operation);
  }

  @Step("Приостановить GraphQL-операцию {name}")
  public HeldOperation hold(String name) {
    HeldOperation operation = new HeldOperation(name);
    add(operation);
    return operation;
  }

  @Step("Вернуть ответ из ресурса {resource} для GraphQL-операции {name}")
  public void shouldReturnBody(String name, String resource) {
    add(new StubbedOperation(name, resource));
  }

  @Override
  public void close() {
    new TearDown()
        .withEach(List.copyOf(operations), operation -> context.unroute(url, operation))
        .run();
    operations.clear();
  }
}
