package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("My Travels: скриншоты фотоленты")
class MyTravelsVisualTest {

  @Test
  @DisplayName("Фотокарточка Парижа совпадает с эталоном")
  void parisPhotoShouldMatchBaseline(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .photo(MockPhoto.PARIS.description())
        .checkThatScreenshot("travels-card-paris");
  }

  @Test
  @DisplayName("Лента из четырёх фотокарточек совпадает с эталоном")
  void photoFeedShouldMatchBaseline(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .checkThatPhotosAre(4)
        .checkThatCardsScreenshot("travels-feed-only-mine");
  }
}
