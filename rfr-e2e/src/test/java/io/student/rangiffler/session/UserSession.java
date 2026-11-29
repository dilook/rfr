package io.student.rangiffler.session;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.MyTravelsPage;

import java.util.Optional;

public record UserSession(Page page, TestUser user, Optional<GqlStubs> stubs) {

  public MyTravelsPage openMyTravels() {
    return new MyTravelsPage(page).open();
  }
}
