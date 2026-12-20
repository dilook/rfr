package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.FriendStatus;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
public class AllPeopleTabTest {

  @Test
  @DisplayName("Вкладка All People показывает индикатор, пока загружается список людей")
  void allPeopleTabShouldShowLoaderWhilePeopleAreLoading(@User TestUser user, Page page, GqlStubs stubs) {
    PeoplePage people = PeopleLogin.open(page, user);
    HeldOperation held = stubs.hold("GetPeople");
    people.openTab(PeopleTab.ALL_PEOPLE)
        .table()
        .checkThatLoaderIsVisible();
    held.release();
    people.table()
        .checkThatLoaderIsHidden();
  }

  @Test
  @DisplayName("ARIA-разметка пользователя без связи соответствует снимку")
  void unrelatedUserShouldMatchAriaSnapshot(@User TestUser viewer, @User TestUser stranger, Page page) {
    PeopleLogin.open(page, viewer)
        .openTab(PeopleTab.ALL_PEOPLE)
        .searchPeople(stranger.username())
        .table()
        .row(stranger.username())
        .checkThatAriaSnapshot("Russian Federation", FriendStatus.NOT_FRIEND);
  }
}
