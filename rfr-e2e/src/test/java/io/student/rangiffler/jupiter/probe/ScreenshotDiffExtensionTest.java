package io.student.rangiffler.jupiter.probe;

import io.qameta.allure.Allure;
import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.FileSystemResultsWriter;
import io.qameta.allure.model.Attachment;
import io.qameta.allure.model.TestResult;
import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.jupiter.extension.ScreenshotDiffExtension;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import io.student.rangiffler.visual.ScreenshotMismatchError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.testkit.engine.EngineTestKit;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

@Isolated("Проба временно подменяет Allure lifecycle и свойство rfr.screenshot.dir")
@Timeout(15)
class ScreenshotDiffExtensionTest {

  @Test
  @DisplayName("При несовпадении скриншота в Allure сохраняется ImageDiff")
  void directMismatchShouldAttachAnImageDiff(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(expected("header", 23)),
        attachments(run(DirectMismatchSample.class, directory), directory),
        "В Allure не сохранилось ожидаемое вложение для несовпавшего скриншота"
    );
  }

  @Test
  @DisplayName("При одинаковых размерах снимков ImageDiff выделяет изменённый участок красной рамкой")
  void pixelMismatchShouldHighlightTheChangedArea(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(expected("header", patch(Color.WHITE), patch(Color.RED))),
        attachments(run(PixelMismatchSample.class, directory), directory),
        "В ImageDiff изменённый участок не выделен красной рамкой"
    );
  }

  @Test
  @DisplayName("Вложенный assertAll сохраняет отдельный ImageDiff для каждого несовпавшего скриншота")
  void nestedAssertAllShouldAttachAnImageDiffForEachScreenshotMismatch(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(expected("header", 23), expected("dialog", 29)),
        attachments(run(NestedAssertAllSample.class, directory), directory),
        "В Allure не сохранилось по одному ожидаемому вложению для каждого несовпавшего скриншота"
    );
  }

  @Test
  @DisplayName("ImageDiff сохраняется, если несовпадение скриншота стало причиной другой ошибки")
  void mismatchInCauseShouldAttachAnImageDiff(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(expected("header", 23)),
        attachments(run(MismatchAsCauseSample.class, directory), directory),
        "В Allure не сохранилось вложение для несовпадения в причине ошибки"
    );
  }

  @Test
  @DisplayName("Одна и та же подавленная ошибка даёт одно вложение ImageDiff")
  void repeatedSuppressedMismatchShouldAttachOneImageDiff(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(expected("header", 23)),
        attachments(run(RepeatedSuppressedMismatchSample.class, directory), directory),
        "В Allure не сохранилось ровно одно вложение для повторяющегося подавленного несовпадения"
    );
  }

  @Test
  @DisplayName("Падение без несовпадения скриншота не создаёт вложение ImageDiff")
  void plainFailureShouldNotAttachAnImageDiff(@TempDir Path directory) throws IOException {
    assertEquals(
        List.of(),
        attachments(run(PlainFailureSample.class, directory), directory),
        "В Allure появилось вложение, хотя тест упал без несовпадения скриншота"
    );
  }

  private TestResult run(Class<?> sample, Path directory) throws IOException {
    AllureLifecycle original = Allure.getLifecycle();
    AllureLifecycle lifecycle = new AllureLifecycle(new FileSystemResultsWriter(directory));
    AllureExternalKey key = AllureExternalKey.of(ScreenshotDiffExtensionTest.class, sample);
    TestResult result = new TestResult().setName(sample.getSimpleName());
    String property = System.setProperty("rfr.screenshot.dir", directory.resolve("baselines").toString());
    try {
      Allure.setLifecycle(lifecycle);
      BaselineStore store = BaselineStore.current();
      store.write("header", png(17, 13));
      store.write("dialog", png(17, 13));
      lifecycle.scheduleTest(key, result);
      lifecycle.startTest(key);
      try {
        EngineTestKit.engine("junit-jupiter")
            .selectors(DiscoverySelectors.selectClass(sample))
            .configurationParameter(ProbeTargetCondition.ENABLED, "true")
            // Проба сама открывает тест в Allure, поэтому автоопределение подключило бы второго владельца.
            .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
            .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
            .execute().testEvents().failed().stream().findFirst().orElseThrow(
                () -> new IllegalStateException("Probe sample '%s' did not fail".formatted(sample.getSimpleName()))
            );
      } finally {
        lifecycle.stopTest(key);
      }
    } finally {
      Allure.setLifecycle(original);
      if (property == null) {
        System.clearProperty("rfr.screenshot.dir");
      } else {
        System.setProperty("rfr.screenshot.dir", property);
      }
    }
    return result;
  }

  private List<DiffAttachment> attachments(TestResult result, Path directory) throws IOException {
    List<DiffAttachment> attachments = new ArrayList<>();
    for (Attachment attachment : result.getSteps().stream().flatMap(step -> step.getAttachments().stream()).toList()) {
      attachments.add(new DiffAttachment(attachment.getName(), attachment.getType(),
          JsonMapper.shared().readTree(Files.readString(directory.resolve(attachment.getSource())))));
    }
    return attachments;
  }

  private DiffAttachment expected(String name, int width) throws IOException {
    byte[] actual = png(width, 19);
    return expected(name, actual, actual);
  }

  private DiffAttachment expected(String name, byte[] actual, byte[] diff) throws IOException {
    String content = """
        {"expected":"%s","actual":"%s","diff":"%s"}
        """.formatted(dataUrl(png(17, 13)), dataUrl(actual), dataUrl(diff));
    return new DiffAttachment("Screenshot diff for '%s'".formatted(name), "application/vnd.allure.image.diff",
        JsonMapper.shared().readTree(content));
  }

  private String dataUrl(byte[] image) {
    return "data:image/png;base64,%s".formatted(Base64.getEncoder().encodeToString(image));
  }

  private static byte[] png(int width, int height) throws IOException {
    return png(new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB));
  }

  static byte[] patch(Color border) throws IOException {
    BufferedImage image = new BufferedImage(17, 13, BufferedImage.TYPE_INT_ARGB);
    for (int y = 3; y <= 9; y++) {
      for (int x = 4; x <= 12; x++) {
        image.setRGB(x, y, (x == 4 || x == 12 || y == 3 || y == 9 ? border : Color.WHITE).getRGB());
      }
    }
    return png(image);
  }

  private static byte[] png(BufferedImage image) throws IOException {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    if (!ImageIO.write(image, "png", output)) {
      throw new IOException("Could not encode the probe image as PNG");
    }
    return output.toByteArray();
  }

  static void compare(String name, int width) throws IOException {
    new ScreenshotAssertions(BaselineStore.current(), 0.03, false).assertMatchesBaseline(name, png(width, 19));
  }

  static ScreenshotMismatchError mismatch() {
    return assertThrows(ScreenshotMismatchError.class, () -> compare("header", 23));
  }

  private record DiffAttachment(String name, String type, JsonNode content) {
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class DirectMismatchSample {

  @Test
  void test() throws IOException {
    ScreenshotDiffExtensionTest.compare("header", 23);
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class PixelMismatchSample {

  @Test
  void test() throws IOException {
    new ScreenshotAssertions(BaselineStore.current(), 0.03, false)
        .assertMatchesBaseline("header", ScreenshotDiffExtensionTest.patch(Color.WHITE));
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class NestedAssertAllSample {

  @Test
  void test() {
    assertAll(
        () -> ScreenshotDiffExtensionTest.compare("header", 23),
        () -> assertAll(
            () -> fail("The sample deliberately includes a non-screenshot assertion failure"),
            () -> ScreenshotDiffExtensionTest.compare("dialog", 29)
        )
    );
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class MismatchAsCauseSample {

  @Test
  void test() {
    throw new IllegalStateException("The sample wraps a screenshot mismatch", ScreenshotDiffExtensionTest.mismatch());
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class RepeatedSuppressedMismatchSample {

  @Test
  void test() {
    IllegalStateException failure = new IllegalStateException("The sample suppresses a screenshot mismatch");
    ScreenshotMismatchError mismatch = ScreenshotDiffExtensionTest.mismatch();
    failure.addSuppressed(mismatch);
    failure.addSuppressed(mismatch);
    throw failure;
  }
}

@ProbeTarget
@ExtendWith(ScreenshotDiffExtension.class)
final class PlainFailureSample {

  @Test
  void test() {
    fail("The sample fails without a screenshot mismatch");
  }
}
