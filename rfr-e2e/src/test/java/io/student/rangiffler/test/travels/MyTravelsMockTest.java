package io.student.rangiffler.test.travels;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.MockPhoto;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.concurrent.ThreadLocalRandom;

@UiTest
@DisplayName("My Travels на mock-ленте")
public class MyTravelsMockTest {

  // Счётчики ленты взяты из rfr-api/src/main/resources/mock/query_feed.json и query_feed_with_friends.json:
  // лента пока mock и одинакова у всех пользователей, поэтому UI сверяется с ней, а не с сохранёнными данными.
  private static final int MY_PHOTOS = 4;
  private static final int MY_COUNTRIES = 4;
  private static final int FRIENDS_PHOTOS = 7;
  private static final int FRIENDS_COUNTRIES = 7;

  @Test
  @DisplayName("По умолчанию включён Only my travels: в ленте только свои фото и страны")
  void onlyMyTravelsShouldShowOwnPhotosAndCountries(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .checkThatTravelsAre(MY_PHOTOS, MY_COUNTRIES);
  }

  @Test
  @DisplayName("With friends добавляет в ленту фото и страны друзей")
  void withFriendsShouldAddFriendsPhotosAndCountries(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .checkThatTravelsAre(FRIENDS_PHOTOS, FRIENDS_COUNTRIES);
  }

  @Test
  @DisplayName("Фильтр по стране показывает чип страны и единственное фото из неё")
  void countryFilterShouldLeaveOnlyPhotoFromCountry(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .selectCountry(MockPhoto.PRAGUE.country())
        .checkThatFilteredBy(MockPhoto.PRAGUE.country(), MockPhoto.PRAGUE.description());
  }

  @Test
  @DisplayName("Сброс фильтра по стране возвращает все фото ленты")
  void resettingCountryFilterShouldRestoreAllPhotos(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .selectCountry(MockPhoto.PRAGUE.country())
        .resetCountryFilter()
        .checkThatIsNotFiltered(FRIENDS_PHOTOS);
  }

  @Test
  @DisplayName("Счётчик посещённых стран открывает список диалогом Photos per country")
  void visitedCountriesOpenAsNamedDialog(Page page, @User TestUser user) {
    TravelsLogin.open(page, user)
        .clickVisitedCountries()
        .checkThatCountriesAriaSnapshot(MY_COUNTRIES + " countries visited");
  }

  @Test
  @DisplayName("У своего фото есть меню Photo actions")
  void ownPhotoShouldHavePhotoActions(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .photo(MockPhoto.PARIS.description())
        .checkThatHasPhotoActions();
  }

  @Test
  @DisplayName("У фото друга нет меню Photo actions")
  void friendPhotoShouldHaveNoPhotoActions(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .photo(MockPhoto.PRAGUE.description())
        .checkThatHasNoPhotoActions();
  }

  @Test
  @DisplayName("Карточка показывает число лайков из mock-ленты")
  void photoCardShouldShowLikesFromFeed(@User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .photo(MockPhoto.PARIS.description())
        .checkThatLikesAre(MockPhoto.PARIS.likes());
  }

  @Test
  @DisplayName("Подмена числа лайков в GetFeed отражается только на выбранной карточке")
  void patchedFeedShouldChangeOnlySelectedPhotoLikes(@User TestUser user, Page page, GqlStubs stubs) {
    ThreadLocalRandom random = ThreadLocalRandom.current();
    int likes = random.nextInt(1, 10) * 10 + random.nextInt(1, 10);
    stubs.shouldPatchBody(
        "GetFeed",
        "$.data.feed.photos.edges[?(@.node.description == '%s')].node.likes.total".formatted(MockPhoto.AMSTERDAM.description()),
        likes
    );
    MyTravelsPage travels = TravelsLogin.open(page, user);
    travels.photo(MockPhoto.AMSTERDAM.description())
        .checkThatLikesAre(likes);
    travels.photo(MockPhoto.PARIS.description())
        .checkThatLikesAre(MockPhoto.PARIS.likes());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(MockPhoto.class)
  @DisplayName("ARIA-разметка фотокарточки соответствует снимку")
  void cardMatchesAriaSnapshot(MockPhoto photo, @User TestUser user, Page page) {
    TravelsLogin.open(page, user)
        .clickWithFriends()
        .photo(photo.description())
        .checkThatAriaSnapshot(photo.description(), photo.country(), photo.own(), false, photo.likes());
  }

  @Test
  @DisplayName("ARIA-разметка меню Photo actions соответствует снимку")
  void photoActionsMenuShouldMatchAriaSnapshot(@User TestUser user, Page page) {
    MyTravelsPage travels = TravelsLogin.open(page, user);
    travels.photo(MockPhoto.PARIS.description()).clickPhotoActions();
    travels.checkThatAriaSnapshot();
  }
}
