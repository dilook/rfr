package io.student.rangiffler.test.people;

import com.microsoft.playwright.Page;
import io.student.rangiffler.data.TestUser;
import io.student.rangiffler.jupiter.annotation.Session;
import io.student.rangiffler.jupiter.annotation.UiTest;
import io.student.rangiffler.jupiter.annotation.User;
import io.student.rangiffler.network.AwaitedGqlOperation;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.UserSession;
import io.student.rangiffler.ui.page.PeoplePage;
import io.student.rangiffler.ui.page.PeopleTab;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@UiTest
public class IsolatedGqlStubsTest {


  @Test
  @DisplayName("Стабы контекста сессии не влияют на основной контекст")
  void sessionStubShouldNotAffectMainContextTest(Page page, @User(friends = 1) TestUser alice, @Session(useStubs = true) @User UserSession bob) {
    bob.stubs().orElseThrow().shouldReturnBody("GetFriends", "/graphql/get-friends-with-stub-friend.json");
    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatRowsAre(List.of(alice.friends().getFirst().username()));
    bob.openPeople()
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatRowsAre(List.of("gql_stub_friend"));
  }

  @Test
  @DisplayName("Стаб основного контекста контекста не влияет на контекст другой сессии")
  void mainStubShouldNotAffectSessionContextTest(Page page, GqlStubs aliceStub, @User TestUser alice, @Session(useStubs = true) @User UserSession bob) {
    aliceStub.shouldReturnBody("GetFriends", "/graphql/get-friends-with-stub-friend.json");
    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatRowsAre(List.of("gql_stub_friend"));
    PeoplePage people = bob.openPeople().openTab(PeopleTab.ALL_PEOPLE);
    new AwaitedGqlOperation(bob.page(), "GetFriends", () -> people.openTab(PeopleTab.FRIENDS)).await();
    people.table().checkThatIsEmpty();
  }


  @Test
  @DisplayName("Стаб основного контекста не должен влиять на стаб другого")
  void mainStubShouldNotReplaceSessionStubTest(Page page, GqlStubs aliceStub, @User TestUser alice, @Session(useStubs = true) @User UserSession bob) {
    aliceStub.shouldReturnBody("GetFriends", "/graphql/get-friends-with-stub-friend.json");
    bob.stubs().orElseThrow().shouldReturnBody("GetFriends", "/graphql/get-friends-with-stub-friend-netherlands.json");

    PeopleLogin.open(page, alice)
        .openTab(PeopleTab.FRIENDS)
        .table()
        .checkThatRowsAre(List.of("gql_stub_friend"));
    bob.openPeople()
        .table()
        .checkThatRowsAre(List.of("gql_stub_friend_from_netherlands"));
  }
}
