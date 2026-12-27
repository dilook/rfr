package io.student.rangiffler.ui.page;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.config.TestConfig;
import io.student.rangiffler.domain.Notification;
import io.student.rangiffler.ui.component.HeaderComponent;
import io.student.rangiffler.ui.component.PhotoCard;
import io.student.rangiffler.ui.component.PhotoDialog;
import io.student.rangiffler.ui.component.SidebarComponent;
import io.student.rangiffler.ui.component.Snackbar;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;

import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class MyTravelsPage {

  public static final String URL = TestConfig.frontUrl() + "/my-travels";

  private final Page page;
  private final Locator main;
  private final HeaderComponent header;
  private final SidebarComponent sidebar;
  private final Snackbar snackbar;
  private final PhotoDialog photoDialog;

  public MyTravelsPage(Page page) {
    this.page = page;
    this.main = page.getByRole(AriaRole.MAIN);
    this.header = new HeaderComponent(page);
    this.sidebar = new SidebarComponent(page);
    this.snackbar = new Snackbar(page);
    this.photoDialog = new PhotoDialog(page);
  }

  @Step("Открыть My Travels")
  public MyTravelsPage open() {
    page.navigate(URL);
    return this;
  }

  public PhotoCard photo(String description) {
    return new PhotoCard(card(description), description);
  }

  @Step("Открыть диалог Add photo")
  public PhotoDialog clickAddPhoto() {
    button("Add photo").click();
    return photoDialog;
  }

  @Step("Переключить ленту на With friends")
  public MyTravelsPage clickWithFriends() {
    button("With friends").click();
    return this;
  }

  @Step("Открыть список посещённых стран")
  public MyTravelsPage clickVisitedCountries() {
    main.getByRole(
        AriaRole.BUTTON,
        new Locator.GetByRoleOptions().setName(Pattern.compile("^\\d+ countr(y|ies) visited$"))
    ).click();
    return this;
  }

  @Step("Проверить, что счётчик {countries} посещённых стран открывает список диалогом Photos per country")
  public MyTravelsPage checkThatCountriesAriaSnapshot(int countries) {
    Locator counter = main.getByRole(AriaRole.BUTTON).filter(
        new Locator.FilterOptions().setHasText(Pattern.compile("^" + visited(countries) + "$"))
    );
    assertAll(
        "Счётчик " + visited(countries) + " не открывает список стран диалогом Photos per country",
        () -> assertThat(countries()).matchesAriaSnapshot("""
            - dialog "Photos per country":
              - heading "Photos per country" [level=6]
              - list
            """),
        () -> assertThat(counter).hasAttribute("aria-expanded", "true"),
        () -> assertThat(counter).hasAttribute("aria-haspopup", "dialog")
    );
    return this;
  }

  @Step("Выбрать страну {country} в списке посещённых стран")
  public MyTravelsPage selectCountry(String country) {
    clickVisitedCountries();
    countries().getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(country).setExact(true)).click();
    return this;
  }

  @Step("Сбросить фильтр по стране")
  public MyTravelsPage resetCountryFilter() {
    button("Reset country filter").click();
    return this;
  }

  @Step("Удалить фото {description} через меню Photo actions")
  public MyTravelsPage deletePhoto(String description) {
    photo(description).clickPhotoActions();
    page.getByRole(AriaRole.MENUITEM, new Page.GetByRoleOptions().setName("Delete").setExact(true)).click();
    return this;
  }

  @Step("Проверить ARIA-снимок меню Photo actions")
  public MyTravelsPage checkThatAriaSnapshot() {
    assertThat(page.getByRole(AriaRole.MENU, new Page.GetByRoleOptions().setName("Photo actions").setExact(true)))
        .matchesAriaSnapshot("""
            - /children: deep-equal
            - menu "Photo actions":
              - menuitem "Edit"
              - menuitem "Delete"
            """);
    return this;
  }

  @Step("Проверить, что в ленте {photos} фото")
  public MyTravelsPage checkThatPhotosAre(int photos) {
    assertThat(main.getByRole(AriaRole.ARTICLE)).hasCount(photos);
    return this;
  }

  @Step("Сравнить скриншот ленты My Travels с эталоном {name}")
  public MyTravelsPage checkThatCardsScreenshot(String name) {
    Locator feed = main.getByTestId("photo-feed");
    assertAll(
        "Фотолента My Travels не готова к съёмке",
        () -> assertThat(feed).hasAttribute("aria-busy", "false"),
        () -> feed.locator("img").all().forEach(image -> assertThat(image).hasJSProperty("complete", true))
    );
    new ScreenshotAssertions(BaselineStore.current()).assertMatchesBaseline(name, feed.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)
    ));
    return this;
  }

  @Step("Проверить, что в ленте {photos} фото, а счётчик показывает {countries} посещённых стран")
  public MyTravelsPage checkThatTravelsAre(int photos, int countries) {
    assertAll(
        "Лента My Travels не показывает " + photos + " фото со счётчиком посещённых стран " + countries,
        () -> assertThat(main.getByRole(AriaRole.ARTICLE)).hasCount(photos),
        () -> assertThat(button(visited(countries))).isVisible()
    );
    return this;
  }

  @Step("Проверить, что лента отфильтрована по стране {country} и показывает только фото {description}")
  public MyTravelsPage checkThatFilteredBy(String country, String description) {
    assertAll(
        "Лента My Travels не отфильтрована по стране " + country + " до одного фото " + description,
        () -> assertThat(button("Country filter: " + country)).isVisible(),
        () -> assertThat(main.getByRole(AriaRole.ARTICLE)).hasCount(1),
        () -> assertThat(card(description)).isVisible()
    );
    return this;
  }

  @Step("Проверить, что фильтра по стране нет и в ленте {photos} фото")
  public MyTravelsPage checkThatIsNotFiltered(int photos) {
    assertAll(
        "Лента My Travels не показывает " + photos + " фото без фильтра по стране",
        () -> assertThat(main.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(Pattern.compile("^Country filter: "))))
            .hasCount(0),
        () -> assertThat(main.getByRole(AriaRole.ARTICLE)).hasCount(photos)
    );
    return this;
  }

  @Step("Проверить сообщение «{notification}» на странице My Travels")
  public MyTravelsPage checkThatNotification(Notification notification) {
    snackbar.checkThatShows(notification);
    return this;
  }

  @Step("Перезагрузить страницу")
  public MyTravelsPage reload() {
    page.reload();
    return this;
  }

  @Step("Проверить, что пользователь авторизован")
  public MyTravelsPage checkThatUserIsLoggedIn() {
    header.checkThatUserIsLoggedIn();
    return this;
  }

  @Step("Перейти в профиль")
  public ProfilePage goToProfile() {
    return header.clickProfile();
  }

  @Step("Перейти к людям")
  public PeoplePage goToPeople() {
    return sidebar.clickPeople();
  }

  @Step("Выйти из приложения")
  public WelcomePage logout() {
    return header.clickLogout();
  }

  private String visited(int countries) {
    return countries + (countries == 1 ? " country" : " countries") + " visited";
  }

  private Locator countries() {
    return page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Photos per country").setExact(true));
  }

  private Locator card(String description) {
    return main.getByRole(AriaRole.ARTICLE).filter(new Locator.FilterOptions().setHasText(description));
  }

  private Locator button(String name) {
    return main.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }
}
