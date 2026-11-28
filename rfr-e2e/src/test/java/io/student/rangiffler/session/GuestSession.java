package io.student.rangiffler.session;

import com.microsoft.playwright.Page;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.ui.page.WelcomePage;

import java.util.Optional;

public record GuestSession(Page page, Optional<GqlStubs> stubs) {

  public WelcomePage welcomePage() {
    return new WelcomePage(page);
  }
}
