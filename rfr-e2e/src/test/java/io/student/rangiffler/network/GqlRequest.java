package io.student.rangiffler.network;

import com.microsoft.playwright.Request;
import io.student.rangiffler.config.TestConfig;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Запрос Playwright с доступом к полям GraphQL. Предикат {@code isOperation()} отсекает посторонние запросы
 * до разбора тела. Некорректный POST к GraphQL сразу прерывает ожидание или перехват.
 */
final class GqlRequest {

  private final Request request;

  GqlRequest(Request request) {
    this.request = request;
  }

  boolean isOperation(String name) {
    return isGql() && operationName().equals(name);
  }

  String operationName() {
    JsonNode name = body().path("operationName");
    if (!name.isString()) {
      throw new IllegalStateException("Запрос " + request.method() + " " + request.url() + " не содержит operationName GraphQL");
    }
    return name.stringValue();
  }

  JsonNode variables() {
    JsonNode variables = body().path("variables");
    if (!variables.isObject()) {
      throw new IllegalStateException("Запрос " + request.method() + " " + request.url() + " не содержит variables GraphQL");
    }
    return variables;
  }

  private boolean isGql() {
    return "POST".equals(request.method()) && request.url().equals(TestConfig.apiUrl() + "/graphql");
  }

  private JsonNode body() {
    if (!isGql()) {
      throw new IllegalStateException("Запрос " + request.method() + " " + request.url() + " не является GraphQL-запросом к " + TestConfig.apiUrl() + "/graphql");
    }
    String data = request.postData();
    if (data == null) {
      throw new IllegalStateException("GraphQL-запрос " + request.method() + " " + request.url() + " пришёл без тела");
    }
    try {
      return JsonMapper.shared().readTree(data);
    } catch (JacksonException e) {
      throw new IllegalStateException("Тело GraphQL-запроса " + request.method() + " " + request.url() + " не является JSON", e);
    }
  }
}
