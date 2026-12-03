package io.student.rangiffler.network;

import com.microsoft.playwright.BrowserContext;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.utils.TearDown;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static java.nio.charset.StandardCharsets.UTF_8;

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

  @Step("Подменить в ответе GraphQL-операции {name} значение {path} на {value}")
  public void shouldReturnBody(String name, String path, Object value) {
    add(new PatchedOperation(name, path, value));
  }

  @Step("Вернуть ошибку {type} «{text}» для GraphQL-операции {name}")
  public void error(String name, GqlErrorType type, String text) {
    add(new StubbedOperation(name, type.response(Objects.requireNonNull(text)).getBytes(UTF_8)));
  }

  @Override
  public void close() {
    new TearDown()
        .withEach(List.copyOf(operations), operation -> context.unroute(url, operation))
        .run();
    operations.clear();
  }
}
