package io.student.rangiffler.ui.component;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.qameta.allure.Step;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public final class PhotoDialog {

  private final Locator dialog;

  public PhotoDialog(Page page) {
    this.dialog = page.getByRole(AriaRole.DIALOG, new Page.GetByRoleOptions().setName("Add photo").setExact(true));
  }

  @Step("Нажать Save в диалоге Add photo")
  public PhotoDialog clickSave() {
    button("Save").click();
    return this;
  }

  @Step("Проверить ARIA-снимок диалога Add photo без картинки со страной {country}")
  public PhotoDialog checkThatMissingImageAriaSnapshot(String country) {
    assertAll(
        "Диалог Add photo со страной " + country + " не сообщает об отсутствии картинки",
        () -> assertThat(dialog).matchesAriaSnapshot("""
            - /children: deep-equal
            - dialog "Add photo":
              - heading "Add photo" [level=2]
              - button "Upload new image"
              - alert: Please upload an image
              - text: Country
              - combobox "Country":
                - img "%1$s"
                - text: %1$s
              - text: Description
              - textbox "Description":
                - /placeholder: About this photo
              - button "Save"
              - button "Close"
            """.formatted(country)),
        () -> assertThat(button("Upload new image")).hasAccessibleDescription("Please upload an image")
    );
    return this;
  }

  private Locator button(String name) {
    return dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
  }
}
