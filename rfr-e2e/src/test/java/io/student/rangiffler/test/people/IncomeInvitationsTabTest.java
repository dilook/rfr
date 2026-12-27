package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@UiTest
public class IncomeInvitationsTabTest {

  @Test
  @DisplayName("Вкладка Income invitations показывает только входящие приглашения, без исходящих")
  void incomeInvitationsTabShouldListOnlyInviters(@User(incomeInvitations = 1, outcomeInvitations = 1) TestUser user, Page page) {
    openIncomeInvitations(user, page)
        .table()
        .checkThatRowsAre(usernames(user.incomeInvitations()));
  }

  @Test
  @DisplayName("У входящего приглашения есть кнопки Accept и Decline")
  void incomeInvitationShouldHaveAcceptAndDeclineButtons(@User(incomeInvitations = 1) TestUser user, Page page) {
    openIncomeInvitations(user, page)
        .table()
        .row(user.incomeInvitations().getFirst().username())
        .checkThatStatus(FriendStatus.INVITATION_RECEIVED);
  }

  @Test
  @DisplayName("Вкладка Income invitations пуста у пользователя без входящих приглашений")
  void incomeInvitationsTabShouldBeEmptyWithoutInvitations(@User TestUser user, Page page) {
    openIncomeInvitations(user, page)
        .table()
        .checkThatIsEmpty();
  }

  private static PeoplePage openIncomeInvitations(TestUser user, Page page) {
    return PeopleLogin.open(page, user)
        .openTab(PeopleTab.INCOME_INVITATIONS);
  }

  @Test
  @DisplayName("ARIA-разметка входящего приглашения соответствует снимку")
  void incomingInvitationShouldMatchAriaSnapshot(@User(incomeInvitations = 1) TestUser user, Page page) {
    String username = user.incomeInvitations().getFirst().username();
    PeopleLogin.open(page, user)
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .row(username)
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.INVITATION_RECEIVED);
  }

  @Test
  @DisplayName("Открытая панель Income invitations названа по своей вкладке")
  void tabsNameOpenPanel(Page page, @User TestUser user) {
    openIncomeInvitations(user, page)
        .checkThatTabsAriaSnapshot(PeopleTab.INCOME_INVITATIONS);
  }

  private static List<String> usernames(List<TestUser> users) {
    return users.stream().map(TestUser::username).toList();
  }
}
