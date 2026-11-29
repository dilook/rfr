package io.student.rangiffler.utils;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Независимые шаги очистки ресурсов выполняются даже после ошибки предыдущего шага.
 */
public final class TearDown implements Runnable {

  private final List<Runnable> steps;

  public TearDown() {
    this(List.of());
  }

  private TearDown(List<Runnable> steps) {
    this.steps = steps;
  }

  public TearDown with(Runnable step) {
    return new TearDown(Stream.concat(steps.stream(), Stream.of(step)).toList());
  }

  public <T> TearDown withEach(List<T> items, Consumer<T> step) {
    return new TearDown(Stream.concat(steps.stream(), items.stream().<Runnable>map(item -> () -> step.accept(item))).toList());
  }

  @Override
  public void run() {
    RuntimeException failure = null;
    for (Runnable step : steps) {
      try {
        step.run();
      } catch (RuntimeException e) {
        if (failure == null) {
          failure = e;
        } else {
          failure.addSuppressed(e);
        }
      }
    }
    if (failure != null) {
      throw failure;
    }
  }
}
