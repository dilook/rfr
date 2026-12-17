package io.student.rangiffler.jupiter.probe;

import io.student.rangiffler.jupiter.annotation.ProbeTarget;
import io.student.rangiffler.jupiter.condition.ProbeTargetCondition;
import io.student.rangiffler.visual.BaselineStore;
import io.student.rangiffler.visual.ScreenshotAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.Isolated;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.testkit.engine.EngineTestKit;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.TestExecutionResult.Status.ABORTED;
import static org.junit.platform.engine.TestExecutionResult.Status.FAILED;
import static org.junit.platform.engine.TestExecutionResult.Status.SUCCESSFUL;

@Isolated("Проба временно подменяет свойства rfr.screenshot.dir и rfr.updateScreenshots")
@Timeout(15)
class ScreenshotAssertionsTest {

  @Test
  @DisplayName("Флаг записи создаёт недостающий эталон и прерывает тест")
  void missingBaselineShouldBeCreatedAndAbortTheTest(@TempDir Path directory) throws IOException {
    Result result = run(ScreenshotSample.class, directory, Optional.empty(), true);
    assertTrue(
        result.status() == ABORTED && result.message().contains("'profile' was created")
            && Arrays.equals(profile(), result.baseline()),
        "Недостающий эталон не был записан с прерыванием теста"
    );
  }

  @Test
  @DisplayName("Совпавший с допуском скриншот оставляет эталон без изменений")
  void matchingScreenshotShouldPassWithoutRewritingTheBaseline(@TempDir Path directory) throws IOException {
    byte[] baseline = png(23, 19, 0x345679);
    Result result = run(ScreenshotSample.class, directory, Optional.of(baseline), true);
    assertTrue(
        result.status() == SUCCESSFUL && Arrays.equals(baseline, result.baseline()),
        "Совпавший скриншот перезаписал эталон или тест не прошёл"
    );
  }

  @Test
  @DisplayName("Флаг записи обновляет несовпавший эталон и прерывает тест")
  void differingBaselineShouldBeUpdatedAndAbortTheTest(@TempDir Path directory) throws IOException {
    Result result = run(ScreenshotSample.class, directory, Optional.of(png(17, 13, 0x234567)), true);
    assertTrue(
        result.status() == ABORTED && result.message().contains("'profile' was updated")
            && Arrays.equals(profile(), result.baseline()),
        "Несовпавший эталон не был обновлён с прерыванием теста"
    );
  }

  @Test
  @DisplayName("При выключенном флаге несовпадение роняет тест и сохраняет старый эталон")
  void disabledUpdateShouldFailWithoutRewritingTheBaseline(@TempDir Path directory) throws IOException {
    byte[] baseline = png(17, 13, 0x234567);
    Result result = run(ScreenshotSample.class, directory, Optional.of(baseline), false);
    assertTrue(
        result.status() == FAILED && Arrays.equals(baseline, result.baseline()),
        "При выключенном флаге несовпадение не уронило тест или изменило эталон"
    );
  }

  private Result run(Class<?> sample, Path directory, Optional<byte[]> baseline, boolean update) {
    Optional<String> path = Optional.ofNullable(System.setProperty("rfr.screenshot.dir", directory.toString()));
    Optional<String> flag = Optional.ofNullable(System.setProperty("rfr.updateScreenshots", Boolean.toString(update)));
    try {
      BaselineStore store = BaselineStore.current();
      baseline.ifPresent(image -> store.write("profile", image));
      TestExecutionResult result = EngineTestKit.engine("junit-jupiter")
          .selectors(DiscoverySelectors.selectClass(sample))
          .configurationParameter(ProbeTargetCondition.ENABLED, "true")
          .configurationParameter("junit.jupiter.extensions.autodetection.enabled", "false")
          .configurationParameter("junit.jupiter.execution.parallel.enabled", "false")
          .execute().testEvents().finished().stream().findFirst().orElseThrow()
          .getRequiredPayload(TestExecutionResult.class);
      return new Result(result.getStatus(), result.getThrowable().map(Throwable::getMessage).orElse(""), store.read("profile"));
    } finally {
      restore("rfr.updateScreenshots", flag);
      restore("rfr.screenshot.dir", path);
    }
  }

  private void restore(String name, Optional<String> value) {
    value.ifPresentOrElse(property -> System.setProperty(name, property), () -> System.clearProperty(name));
  }

  static byte[] profile() throws IOException {
    return png(23, 19, 0x345678);
  }

  private static byte[] png(int width, int height, int colour) throws IOException {
    BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    image.setRGB(width / 2, height / 2, colour);
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    if (!ImageIO.write(image, "png", output)) {
      throw new IOException("Could not encode the probe image as PNG");
    }
    return output.toByteArray();
  }

  private record Result(TestExecutionResult.Status status, String message, byte[] baseline) {
  }
}

@ProbeTarget
final class ScreenshotSample {

  @Test
  void test() throws IOException {
    new ScreenshotAssertions(BaselineStore.current(), 0.03).assertMatchesBaseline("profile", ScreenshotAssertionsTest.profile());
  }
}
