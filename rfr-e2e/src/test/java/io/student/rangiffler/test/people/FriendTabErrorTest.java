package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlErrorType;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import io.student.rangiffler.utils.RandomDataUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
public class FriendTabErrorTest {

  @Test
  @DisplayName("При ошибке добавлении в друзья статус человека не меняется")
  void notificationShouldViewErrorByAddingPeopleToFriend(@User TestUser bob, @User TestUser alice, Page page, GqlStubs gqlStubs) {
    PeoplePage peoplePage = PeopleLogin.open(page, bob)
        .openTab(PeopleTab.ALL_PEOPLE);
    String errorMessage = RandomDataUtils.randomErrorMessage();
    gqlStubs.error("FriendshipAction", GqlErrorType.BAD_REQUEST, errorMessage);
    peoplePage.searchPeople(alice.username())
        .table()
        .row(alice.username())
        .clickAdd();
    peoplePage.checkThatNotification(errorMessage);
    peoplePage.table()
        .row(alice.username())
        .checkThatStatus(FriendStatus.NOT_FRIEND);
  }

  @Test
  @DisplayName("При внутренней ошибке отправки приглашения показывается общее сообщение и статус не меняется")
  void internalErrorShouldShowGenericMessageWhenSendingInvitation(@User TestUser bob, @User TestUser alice, Page page, GqlStubs gqlStubs) {
    PeoplePage peoplePage = PeopleLogin.open(page, bob)
        .openTab(PeopleTab.ALL_PEOPLE);
    gqlStubs.error("FriendshipAction", GqlErrorType.INTERNAL_ERROR, RandomDataUtils.randomErrorMessage());
    peoplePage.searchPeople(alice.username())
        .table()
        .row(alice.username())
        .clickAdd();
    peoplePage.checkThatNotification(Notification.INVITATION_SEND_FAILED)
        .table()
        .row(alice.username())
        .checkThatStatus(FriendStatus.NOT_FRIEND);
  }
}
