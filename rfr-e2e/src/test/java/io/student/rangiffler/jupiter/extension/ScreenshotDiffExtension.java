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
import java.util.Optional;
import java.util.Set;

public final class ScreenshotDiffExtension implements AfterTestExecutionCallback {

  @Override
  public void afterTestExecution(ExtensionContext context) {
    context.getExecutionException().ifPresent(
        failure -> attachDiffs(failure, Collections.newSetFromMap(new IdentityHashMap<>()))
    );
  }

  private void attachDiffs(Throwable failure, Set<Throwable> failures) {
    if (!failures.add(failure)) {
      return;
    }
    if (failure instanceof MultipleFailuresError multiple) {
      multiple.getFailures().forEach(nested -> attachDiffs(nested, failures));
    } else if (failure instanceof ScreenshotMismatchError mismatch) {
      attachDiff(mismatch);
    }
    for (Throwable suppressed : failure.getSuppressed()) {
      attachDiffs(suppressed, failures);
    }
    Optional.ofNullable(failure.getCause()).ifPresent(cause -> attachDiffs(cause, failures));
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
