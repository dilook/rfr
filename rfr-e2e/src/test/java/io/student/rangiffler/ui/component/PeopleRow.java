package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.PeopleAction;

import java.util.stream.Collectors;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PeopleRow {

  private final String username;
  private final Locator row;

  public PeopleRow(Locator row, String username) {
    this.row = row;
    this.username = username;
  }

  @Step("Нажать Add в строке {this.username}")
  public PeopleRow clickAdd() {
    button(PeopleAction.ADD).click();
    return this;
  }

  @Step("Нажать Accept в строке {this.username}")
  public PeopleRow clickAccept() {
    button(PeopleAction.ACCEPT).click();
    return this;
  }

  @Step("Нажать Decline в строке {this.username}")
  public PeopleRow clickDecline() {
    button(PeopleAction.DECLINE).click();
    return this;
  }

  @Step("Нажать Cancel в строке {this.username}")
  public PeopleRow clickCancel() {
    button(PeopleAction.CANCEL).click();
    return this;
  }

  @Step("Нажать Remove в строке {this.username}")
  public PeopleRow clickRemove() {
    button(PeopleAction.REMOVE).click();
    return this;
  }

  @Step("Проверить, что строка {this.username} есть в таблице")
  public PeopleRow checkThatIsListed() {
    assertThat(row).isVisible();
    return this;
  }

  @Step("Проверить ARIA-снимок строки {this.username} без имени и фамилии ({country}, {status})")
  public PeopleRow checkThatAriaSnapshot(String country, FriendStatus status) {
    return checkThatAriaSnapshot("---", "---", country, status);
  }

  @Step("Проверить ARIA-снимок строки {this.username} ({first}, {last}, {country}, {status})")
  public PeopleRow checkThatAriaSnapshot(String first, String last, String country, FriendStatus status) {
    assertThat(row).matchesAriaSnapshot("""
        - /children: deep-equal
        - row "%1$s %2$s %3$s %4$s %5$s":
          - cell
          - rowheader "%1$s"
          - cell "%2$s"
          - cell "%3$s"
          - cell "%4$s"
          - cell "%5$s":
        %6$s""".formatted(
        username, first, last, country, status.controlsText(), controlsSnapshot(status)
    ));
    return this;
  }

  @Step("Проверить, что строка {this.username} показывает статус {status}")
  public PeopleRow checkThatStatus(FriendStatus status) {
    assertAll(
        "Строка пользователя " + username + " не показывает статус " + status,
        () -> assertThat(row.getByRole(AriaRole.BUTTON)).hasText(
            status.actions().stream().map(PeopleAction::toString).toArray(String[]::new)
        ),
        () -> {
          Locator waiting = row.getByText("Waiting...", new Locator.GetByTextOptions().setExact(true));
          if (status.waiting()) {
            assertThat(waiting).isVisible();
          } else {
            assertThat(waiting).hasCount(0);
          }
        }
    );
    return this;
  }

  private String controlsSnapshot(FriendStatus status) {
    return status.actions().stream()
        .map(action -> "- button \"%s\"".formatted(action))
        .collect(Collectors.joining(
            "\n",
            status.waitingLabel().map(label -> "- text: " + label + "\n").orElse(""),
            ""
        )).indent(4);
  }

  private Locator button(PeopleAction action) {
    return row.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(action.toString()).setExact(true));
  }
}
