package io.student.rangiffler.network;

import com.microsoft.playwright.Route;
import io.qameta.allure.Step;
import io.student.rangiffler.utils.TearDown;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public final class HeldOperation implements GqlOperation {

  private final String name;
  private final List<Route> routes = new ArrayList<>();
  private final AtomicBoolean released = new AtomicBoolean();

  HeldOperation(String name) {
    this.name = Objects.requireNonNull(name);
  }

  @Override
  public void accept(Route route) {
    if (released.get() || !new GqlRequest(route.request()).isOperation(name)) {
      route.fallback();
    } else {
      routes.add(route);
    }
  }

  @Step("Возобновить GraphQL-операцию {this.name}")
  public void release() {
    released.set(true);
    TearDown pending = new TearDown().withEach(routes, Route::fallback);
    routes.clear();
    pending.run();
  }

  @Override
  public String toString() {
    return name;
  }
}
