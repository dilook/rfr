package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class PatchedOperation implements GqlOperation {

  private final String name;
  private final String path;
  private final Object value;

  PatchedOperation(String name, String path, Object value) {
    this.name = Objects.requireNonNull(name);
    this.path = path;
    this.value = value;
  }

  @Override
  public void accept(Route route) {
    if (!new GqlRequest(route.request()).isOperation(name)) {
      route.fallback();
      return;
    }
    APIResponse response = route.fetch();
    try {
      DocumentContext document = JsonPath.parse(response.text());
      requirePathMatch(route, document);
      fulfill(route, response, document.set(path, value).jsonString());
    } finally {
      response.dispose();
    }
  }

  @Override
  public String toString() {
    return name;
  }

  private void requirePathMatch(Route route, DocumentContext document) {
    Object json = document.json();
    List<String> matches = JsonPath.using(
        Configuration.defaultConfiguration().addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS)
    ).parse(json).read(path);
    if (matches == null || matches.isEmpty()) {
      route.abort();
      throw new IllegalStateException("В ответе GraphQL-операции " + name + " нет значения по пути " + path);
    }
  }

  private void fulfill(Route route, APIResponse response, String body) {
    Map<String, String> headers = response.headers();
    headers.remove("content-length");
    headers.remove("content-encoding");
    route.fulfill(new Route.FulfillOptions()
        .setResponse(response)
        .setHeaders(headers)
        .setBody(body)
    );
  }
}
