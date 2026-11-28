package io.student.rangiffler.network;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;

public final class AwaitedGqlOperation {

  private final Page page;
  private final String name;
  private final Runnable action;

  public AwaitedGqlOperation(Page page, String name, Runnable action) {
    this.page = page;
    this.name = name;
    this.action = action;
  }

  @Step("Дождаться ответа на GraphQL-операцию {this.name}")
  public void await() {
    page.waitForResponse(response -> new GqlRequest(response.request()).isOperation(name), action);
  }
}
