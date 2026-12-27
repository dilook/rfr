package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

@UiTest
class PeopleVisualTest {

  @Nested
  @Theme(Theme.Mode.LIGHT)
  @DisplayName("Светлая тема")
  final class Light {
    @Test
    @DisplayName("Таблица с друзьями совпадает с эталоном")
    void friendsMatchBaseline(Page page, GqlStubs stubs, @User TestUser user) {
      friends(page, stubs, user, "people-friends-light");
    }
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  @DisplayName("Темная тема")
  final class Dark {
    @Test
    @DisplayName("Таблица с друзьями совпадает с эталоном")
    void friendsMatchBaseline(Page page, GqlStubs stubs, @User TestUser user) {
      friends(page, stubs, user, "people-friends-dark");
    }
  }

  private void friends(Page page, GqlStubs stubs, TestUser user, String name) {
    stubs.shouldReturnBody("GetFriends", "/graphql/get-friends-with-stub-friend.json");
    PeopleLogin.open(page, user)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatRowsAre(List.of("gql_stub_friend"))
        .checkThatScreenshot(name);
  }



}
