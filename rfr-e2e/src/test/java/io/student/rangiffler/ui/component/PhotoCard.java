package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.ScreenshotAnimations;
import com.microsoft.playwright.options.ScreenshotCaret;
import io.qameta.allure.Step;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoCard {

  private final String description;
  private final Locator card;

  public PhotoCard(Locator card, String description) {
    this.card = card;
    this.description = description;
  }

  @Step("Проверить ARIA-снимок фото {description} ({country}, своё: {own}, лайкнуто: {liked}, лайков: {likes})")
  public PhotoCard checkThatAriaSnapshot(String description, String country, boolean own, boolean liked, int likes) {
    assertThat(card).matchesAriaSnapshot("""
        - /children: deep-equal
        - article "%1$s %2$s":
          - img "%2$s"
          - text: "%1$s"
        %3$s  - paragraph: "%2$s"
          - button "like"[pressed=%4$s]
          - paragraph: %5$s
        """.formatted(
        country, description, own ? "  - button \"Photo actions\"[expanded=false]\n" : "", liked, likesText(likes)
    ));
    return this;
  }

  @Step("Сравнить скриншот фотокарточки {this.description} с эталоном {name}")
  public PhotoCard checkThatScreenshot(String name) {
    assertThat(card.getByRole(AriaRole.IMG, new Locator.GetByRoleOptions().setName(description).setExact(true)))
        .hasJSProperty("complete", true);
    new ScreenshotAssertions(BaselineStore.current()).assertMatchesBaseline(name, card.screenshot(
        new Locator.ScreenshotOptions().setAnimations(ScreenshotAnimations.DISABLED).setCaret(ScreenshotCaret.HIDE)
    ));
    return this;
  }

  @Step("Проверить, что карточка фото {this.description} отсутствует в ленте")
  public PhotoCard checkThatIsAbsent() {
    assertThat(card).hasCount(0);
    return this;
  }

  @Step("Нажать like на карточке фото {this.description}")
  public PhotoCard clickLike() {
    button("like").click();
    return this;
  }

  @Step("Открыть Photo actions на карточке фото {this.description}")
  public PhotoCard clickPhotoActions() {
    button("Photo actions").click();
    return this;
  }

  @Step("Проверить, что на карточке фото {this.description} есть Photo actions")
  public PhotoCard checkThatHasPhotoActions() {
    assertThat(button("Photo actions")).isVisible();
    return this;
  }

  @Step("Проверить, что на карточке фото {this.description} нет Photo actions")
  public PhotoCard checkThatHasNoPhotoActions() {
    assertAll(
        "Карточка фото " + description + " не показана без Photo actions",
        () -> assertThat(card).isVisible(),
        () -> assertThat(button("Photo actions")).hasCount(0)
    );
    return this;
  }

  @Step("Проверить, что у фото {this.description} {likes} лайк(ов)")
  public PhotoCard checkThatLikesAre(int likes) {
    assertThat(counter(likes)).isVisible();
    return this;
  }

  @Step("Проверить, что фото {this.description} отмечено моим лайком и у него {likes} лайк(ов)")
  public PhotoCard checkThatIsLikedWith(int likes) {
    assertAll(
        "Фото " + description + " не отмечено моим лайком с числом лайков " + likes,
        () -> assertThat(button("like")).hasAttribute("aria-pressed", "true"),
        () -> assertThat(counter(likes)).isVisible()
    );
    return this;
  }

  private Locator counter(int likes) {
    return card.getByText(likesText(likes), new Locator.GetByTextOptions().setExact(true));
  }

  private String likesText(int likes) {
    return likes + (likes == 1 ? " like" : " likes");
  }

  private Locator button(String name) {
    return card.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }
}
