package io.student.rangiffler.session.fixture;

import com.microsoft.playwright.BrowserContext;
import io.student.rangiffler.network.GqlStubs;
import io.student.rangiffler.session.GuestSession;
import io.student.rangiffler.utils.TearDown;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Гостевая сессия в собственном контексте браузера. Контекст приходит от поставщика, а настраивает его подготовка,
 * поэтому фикстура не знает ни опций браузера, ни тайм-аутов, ни трасс, ни того, откуда взят Browser. Подготовка
 * отделена от поставщика, чтобы контекст попал под владение фикстуры раньше, чем начнутся шаги, которые могут упасть.
 */
public final class GuestSessionFixture implements SessionFixture<GuestSession> {

  private final Supplier<BrowserContext> contexts;
  private final Function<BrowserContext, Optional<GqlStubs>> preparation;
  private final AtomicReference<Optional<BrowserContext>> context;
  private final AtomicReference<Optional<GuestSession>> opened;

  public GuestSessionFixture(Supplier<BrowserContext> contexts) {
    this(contexts, created -> {
    });
  }

  public GuestSessionFixture(Supplier<BrowserContext> contexts, Consumer<BrowserContext> preparation) {
    this(contexts, preparation, false);
  }

  public GuestSessionFixture(Supplier<BrowserContext> contexts, Consumer<BrowserContext> preparation, boolean useStubs) {
    this(contexts, created -> {
      preparation.accept(created);
      return useStubs ? Optional.of(new GqlStubs(created)) : Optional.empty();
    }, new AtomicReference<>(Optional.empty()), new AtomicReference<>(Optional.empty()));
  }

  private GuestSessionFixture(
      Supplier<BrowserContext> contexts,
      Function<BrowserContext, Optional<GqlStubs>> preparation,
      AtomicReference<Optional<BrowserContext>> context,
      AtomicReference<Optional<GuestSession>> opened
  ) {
    this.contexts = contexts;
    this.preparation = preparation;
    this.context = context;
    this.opened = opened;
  }

  @Override
  public GuestSession session() {
    return opened.get().orElseThrow(
        () -> new IllegalStateException("Страница гостевой сессии не открыта: create() не вызывался или упал")
    );
  }

  @Override
  public void create() {
    // Контекст запоминается до подготовки и newPage(): если любой из этих шагов упадёт, close() всё равно закроет контекст.
    BrowserContext created = contexts.get();
    context.set(Optional.of(created));
    Optional<GqlStubs> stubs = preparation.apply(created);
    opened.set(Optional.of(new GuestSession(created.newPage(), stubs)));
  }

  @Override
  public void close() {
    Optional<GqlStubs> stubs = opened.getAndSet(Optional.empty()).flatMap(GuestSession::stubs);
    Optional<BrowserContext> browser = context.getAndSet(Optional.empty());
    new TearDown()
        .with(() -> stubs.ifPresent(GqlStubs::close))
        .with(() -> browser.ifPresent(BrowserContext::close))
        .run();
  }
}
