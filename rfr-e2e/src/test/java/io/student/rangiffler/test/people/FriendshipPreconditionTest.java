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
public class FriendshipPreconditionTest {

  @Test
  @DisplayName("Друзья и входящие приглашения из @User видны на странице People")
  void friendsAndIncomeInvitationsShouldBeCreated(@User(friends = 2, incomeInvitations = 1) TestUser user, Page page) {
    PeoplePage people = PeopleLogin.open(page, user).openTab(PeopleTab.FRIENDS);
    people.table().checkThatRowsAre(usernames(user.friends()));
    people.openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .checkThatRowsAre(usernames(user.incomeInvitations()));
  }

  @Test
  @DisplayName("Приглашение в друзья, отправленное через UI, видно в исходящих приглашениях")
  void invitationSentFromBrowserShouldBeListedInOutcomeInvitations(@User TestUser user, @User TestUser friend, Page page) {
    PeoplePage people = PeopleLogin.open(page, user)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(friend.username());
    people.table()
        .row(friend.username())
        .clickAdd()
        .checkThatStatus(FriendStatus.INVITATION_SENT);
    people.openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .row(friend.username())
        .checkThatIsListed();
  }

  private static List<String> usernames(List<TestUser> users) {
    return users.stream().map(TestUser::username).toList();
  }
}
