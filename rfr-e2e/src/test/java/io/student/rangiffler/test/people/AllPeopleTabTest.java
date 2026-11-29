package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.network.HeldOperation;
import io.student.rangiffler.ui.page.PeoplePage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
public class AllPeopleTabTest {

  @Test
  @DisplayName("Вкладка All People показывает индикатор, пока загружается список людей")
  void allPeopleTabShouldShowLoaderWhilePeopleAreLoading(@User TestUser user, Page page, GqlStubs stubs) {
    PeoplePage people = PeopleLogin.open(page, user);
    HeldOperation held = stubs.hold("GetPeople");
    people.clickAllPeopleTab()
        .table()
        .checkThatLoaderIsVisible();
    held.release();
    people.table()
        .checkThatLoaderIsHidden();
  }
}
