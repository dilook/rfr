package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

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
        - article "%s %s":
          - img "%s"
          - text: "%s"
        %s  - paragraph: "%s"
          - button "like"[pressed=%s]
          - paragraph: %d %s
        """.formatted(
        country, description,
        description.isEmpty() ? country : description,
        country,
        own ? "  - button \"Photo actions\"[expanded=false]\n" : "",
        description,
        liked,
        likes,
        likes == 1 ? "like" : "likes"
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
    return card.getByText(likes + (likes == 1 ? " like" : " likes"), new Locator.GetByTextOptions().setExact(true));
  }

  private Locator button(String name) {
    return card.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }
}
