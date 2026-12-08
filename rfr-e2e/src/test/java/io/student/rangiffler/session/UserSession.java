package io.student.rangiffler.session;

import com.microsoft.playwright.Page;
import io.qameta.allure.Step;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;
import io.student.rangiffler.ui.page.PeoplePage;

import java.util.Optional;

public record UserSession(Page page, TestUser user, Optional<GqlStubs> stubs) {

  @Step("Открыть MyTravels в сессии пользователя {this.user}")
  public MyTravelsPage openMyTravels() {
    return new MyTravelsPage(page).open();
  }

  @Step("Открыть People в сессии пользователя {this.user}")
  public PeoplePage openPeople() {
    return new PeoplePage(page).open();
  }
}
