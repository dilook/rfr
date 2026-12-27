package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
public class FriendshipBetweenSessionsTest {

  @Test
  @DisplayName("Приглашение в друзья, отправленное из браузера теста, видно приглашённому во входящих в его сессии")
  void invitationSentShouldBeListedInInviteeIncomeInvitations(Page page, @User TestUser alice, @Session @User UserSession bob) {
    PeoplePage people = PeopleLogin.open(page, alice)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(bob.user().username());
    people.table()
        .row(bob.user().username())
        .clickAdd();
    people.checkThatNotification(Notification.INVITATION_SENT);
    bob.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .row(alice.username())
        .checkThatStatus(FriendStatus.INVITATION_RECEIVED);
  }

  @Test
  @DisplayName("Принятое приглашение делает пригласившего другом: он видит приглашённого во вкладке Friends")
  void acceptedInvitationShouldMakeInviterFriend(Page page, @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    PeoplePage invitations = bob.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS);
    invitations.table()
        .row(alice.username())
        .clickAccept();
    invitations.checkThatNotification(Notification.INVITATION_ACCEPTED);
    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .row(bob.user().username())
        .checkThatStatus(FriendStatus.FRIEND);
  }

  @Test
  @DisplayName("Отклонённое приглашение пропадает из исходящих у пригласившего")
  void declinedInvitationShouldDisappearFromInviterOutcomeInvitations(Page page, @Session @User(incomeInvitations = 1) UserSession bob) {
    TestUser alice = bob.user().incomeInvitations().getFirst();
    PeoplePage invitations = bob.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.INCOME_INVITATIONS);
    invitations.table()
        .row(alice.username())
        .clickDecline();
    invitations.checkThatNotification(Notification.INVITATION_DECLINED);
    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.OUTCOME_INVITATIONS)
        .table()
        .checkThatIsEmpty();
  }

  @Test
  @DisplayName("Отменённое приглашение пропадает из входящих у приглашённого")
  void cancelledInvitationShouldDisappearFromInviteeIncomeInvitations(Page page, @Session @User(outcomeInvitations = 1) UserSession alice) {
    TestUser invitee = alice.user().outcomeInvitations().getFirst();
    PeoplePage invitations = alice.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.OUTCOME_INVITATIONS);
    invitations.table()
        .row(invitee.username())
        .clickCancel();
    invitations.checkThatNotification(Notification.INVITATION_CANCELLED);
    PeopleLogin.open(page, invitee)
        .openTab(PeopleTab.INCOME_INVITATIONS)
        .table()
        .checkThatIsEmpty();
  }

  @Test
  @DisplayName("Друг, удалённый пользователем, перестаёт видеть его во вкладке Friends")
  void friendRemovedByUserShouldDisappearFromFormerFriendFriends(Page page, @Session @User(friends = 1) UserSession bob) {
    TestUser alice = bob.user().friends().getFirst();
    PeoplePage friends = bob.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.FRIENDS);
    friends.table()
        .row(alice.username())
        .clickRemove();
    friends.checkThatNotification(Notification.FRIEND_DELETED);
    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatIsEmpty();
  }

  @Test
  @DisplayName("Пользователь, удалённый другом, перестаёт видеть друга во вкладке Friends")
  void friendRemovedByFormerFriendShouldDisappearFromUserFriends(Page page, @Session @User(friends = 1) UserSession bob) {
    TestUser alice = bob.user().friends().getFirst();
    PeoplePage friends = PeopleLogin.open(page, alice).openTab(PeopleTab.FRIENDS);
    friends.table()
        .row(bob.user().username())
        .clickRemove();
    friends.checkThatNotification(Notification.FRIEND_DELETED);
    bob.openMyTravels()
        .goToPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatIsEmpty();
  }
}
