package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@UiTest
@DisplayName("Удаление фото")
public class PhotoDeleteTest {

  @Test
  @Disabled("Не реализовано в rfr-api")
  @DisplayName("Удалённое фото пропадает из ленты после перезагрузки страницы")
  void deletedPhotoShouldDisappearFromFeedAfterReload(@User TestUser user, Page page, GqlStubs stubs) {
    MyTravelsPage travels = TravelsLogin.open(page, user)
        .checkThatPhotosAre(4);
    stubs.shouldReturnBody("GetFeed", "/graphql/feed-without-amsterdam.json");
    travels.deletePhoto(MockPhoto.AMSTERDAM.description())
        .checkThatNotification(Notification.POST_DELETED);
    new AwaitedGqlOperation(page, "GetFeed", travels::reload).await();
    travels.checkThatPhotosAre(3)
        .photo(MockPhoto.AMSTERDAM.description())
        .checkThatIsAbsent();
  }
}
