package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Theme;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My Travels: скриншоты фотоленты")
class MyTravelsVisualTest {

  @Nested
  @Theme(Theme.Mode.LIGHT)
  @DisplayName("Светлая тема")
  final class Light {
    @Test
    @DisplayName("Фотокарточка Парижа совпадает с эталоном")
    void parisPhotoShouldMatchBaseline(@User TestUser user, Page page) {
      photo(user, page, "travels-card-paris-light");
    }

    @Test
    @DisplayName("Лента из четырёх фотокарточек совпадает с эталоном")
    void photoFeedShouldMatchBaseline(@User TestUser user, Page page) {
      feed(user, page, "travels-feed-only-mine-light");
    }
  }

  @Nested
  @Theme(Theme.Mode.DARK)
  @DisplayName("Темная тема")
  final class Dark {
    @Test
    @DisplayName("Фотокарточка Парижа совпадает с эталоном")
    void parisPhotoShouldMatchBaseline(@User TestUser user, Page page) {
      photo(user, page, "travels-card-paris-dark");
    }

    @Test
    @DisplayName("Лента из четырёх фотокарточек совпадает с эталоном")
    void photoFeedShouldMatchBaseline(@User TestUser user, Page page) {
      feed(user, page, "travels-feed-only-mine-dark");
    }
  }

  private void feed(TestUser user, Page page, String name) {
    TravelsLogin.open(page, user)
        .checkThatPhotosAre(4)
        .checkThatCardsScreenshot(name);
  }

  private void photo(TestUser user, Page page, String name) {
    TravelsLogin.open(page, user)
        .photo(MockPhoto.PARIS.description())
        .checkThatScreenshot(name);
  }
}
