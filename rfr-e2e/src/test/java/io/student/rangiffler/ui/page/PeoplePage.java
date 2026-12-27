package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.PeopleTable;
import io.student.rangiffler.ui.component.Snackbar;

import java.util.Arrays;
import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

public final class PeoplePage {

  public static final String URL = TestConfig.frontUrl() + "/people";

  private final Page page;
  private final Locator tabs;
  private final Locator searchInput;
  private final Locator searchButton;
  private final Snackbar snackbar;
  private final PeopleTable table;

  public PeoplePage(Page page) {
    this.page = page;
    Locator main = page.getByRole(AriaRole.MAIN);
    this.tabs = main.getByRole(AriaRole.TABLIST, new Locator.GetByRoleOptions().setName("People tabs").setExact(true));
    Locator panel = main.getByRole(AriaRole.TABPANEL);
    this.searchInput = panel.getByRole(AriaRole.TEXTBOX, new Locator.GetByRoleOptions().setName("search people").setExact(true));
    this.searchButton = panel.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("search").setExact(true));
    this.snackbar = new Snackbar(page);
    this.table = new PeopleTable(page);
  }

  @Step("Открыть People")
  public PeoplePage open() {
    page.navigate(URL);
    return this;
  }

  @Step("Проверить сообщение «{notification}» на странице People")
  public PeoplePage checkThatNotification(Notification notification) {
    snackbar.checkThatShows(notification);
    return this;
  }

  @Step("Проверить сообщение «{notification}» на странице People")
  public PeoplePage checkThatNotification(String notification) {
    snackbar.checkThatShows(notification);
    return this;
  }

  @Step("Открыть вкладку {peopleTab}")
  public PeoplePage openTab(PeopleTab peopleTab) {
    tabs.getByRole(AriaRole.TAB, new Locator.GetByRoleOptions().setName(peopleTab.toString()).setExact(true)).click();
    return this;
  }

  @Step("Проверить ARIA-снимок вкладок People: открыта вкладка {selected}, и панель названа по ней")
  public PeoplePage checkThatTabsAriaSnapshot(PeopleTab selected) {
    assertThat(page.getByRole(AriaRole.MAIN)).matchesAriaSnapshot("""
        - tablist "People tabs":
          - /children: deep-equal
        %s
        - tabpanel "%s"
        """.formatted(
        Arrays.stream(PeopleTab.values())
            .map(tab -> "  - tab \"%s\"%s".formatted(tab, tab == selected ? " [selected]" : ""))
            .collect(Collectors.joining("\n")),
        selected
    ));
    return this;
  }

  @Step("Найти людей: {query}")
  public PeoplePage searchPeople(String query) {
    searchInput.fill(query);
    searchButton.click();
    return this;
  }

  public PeopleTable table() {
    return table;
  }
}
