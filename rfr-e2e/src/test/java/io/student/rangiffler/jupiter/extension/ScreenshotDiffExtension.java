package io.student.rangiffler.jupiter.extension;

import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;
import io.student.rangiffler.visual.ScreenshotDiff;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.opentest4j.MultipleFailuresError;

import java.util.Base64;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

public final class ScreenshotDiffExtension implements AfterTestExecutionCallback {

  @Override
  public void afterTestExecution(ExtensionContext context) {
    context.getExecutionException().stream()
        .flatMap(failure -> failures(failure, Collections.newSetFromMap(new IdentityHashMap<>())))
        .filter(ScreenshotMismatchError.class::isInstance)
        .map(ScreenshotMismatchError.class::cast)
        .forEach(this::attachDiff);
  }

  private Stream<Throwable> failures(Throwable failure, Set<Throwable> visited) {
    if (!visited.add(failure)) {
      return Stream.empty();
    }
    Stream<Throwable> group = failure instanceof MultipleFailuresError multiple
        ? multiple.getFailures().stream()
        : Stream.empty();
    return Stream.concat(
        Stream.of(failure),
        Stream.of(group, Stream.of(failure.getSuppressed()), Stream.ofNullable(failure.getCause()))
            .flatMap(Function.identity())
            .flatMap(nested -> failures(nested, visited))
    );
  }

  private void attachDiff(ScreenshotMismatchError mismatch) {
    try {
      ScreenshotDiff diff = mismatch.diff();
      String content = """
          {"expected":"%s","actual":"%s","diff":"%s"}
          """.formatted(dataUrl(diff.expected()), dataUrl(diff.actual()), dataUrl(diff.diff()));
      Allure.attachment("Screenshot diff for '%s'".formatted(diff.name()), "application/vnd.allure.image.diff",
          content, AttachmentOptions.withFileExtension("imagediff"));
    } catch (RuntimeException e) {
      mismatch.addSuppressed(e);
    }
  }

  private String dataUrl(byte[] image) {
    return "data:image/png;base64,%s".formatted(Base64.getEncoder().encodeToString(image));
  }
}
