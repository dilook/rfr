package io.student.rangiffler.network;

import com.microsoft.playwright.Route;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

final class StubbedOperation implements GqlOperation {

  private static final Map<String, byte[]> bodies = new ConcurrentHashMap<>();

  private final String name;

  StubbedOperation(String name, String resource) {
    byte[] body;
    try (InputStream stream = StubbedOperation.class.getResourceAsStream(Objects.requireNonNull(resource))) {
      if (stream == null) {
        throw new IllegalArgumentException("Не найден ресурс ответа для " + name + " по пути " + resource);
      }
      body = stream.readAllBytes();
    } catch (IOException e) {
      throw new UncheckedIOException("Не удалось прочитать ответ для " + name + " из " + resource, e);
    }
    this(name, body);
  }

  StubbedOperation(String name, byte[] body) {
    this.name = Objects.requireNonNull(name);
    bodies.put(this.name, body);
  }

  @Override
  public void accept(Route route) {
    if (new GqlRequest(route.request()).isOperation(name)) {
      route.fulfill(new Route.FulfillOptions()
          .setStatus(200)
          .setContentType("application/json")
          .setBodyBytes(bodies.get(name)));
    } else {
      route.fallback();
    }
  }

  @Override
  public String toString() {
    return name;
  }
}
