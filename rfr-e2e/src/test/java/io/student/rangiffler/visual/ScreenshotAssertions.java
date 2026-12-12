package io.student.rangiffler.visual;

import com.github.romankh3.image.comparison.ImageComparison;
import com.github.romankh3.image.comparison.model.ImageComparisonResult;
import com.github.romankh3.image.comparison.model.ImageComparisonState;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

public final class ScreenshotAssertions {

  private final BaselineStore store;
  private final double tolerance;

  public ScreenshotAssertions(BaselineStore store) {
    this(store, 0);
  }

  public ScreenshotAssertions(BaselineStore store, double tolerance) {
    this.store = store;
    this.tolerance = tolerance;
  }

  public void assertMatchesBaseline(String name, byte[] screenshot) {
    byte[] baseline = baseline(name);
    BufferedImage expected = image(baseline, "baseline screenshot '%s'".formatted(name));
    BufferedImage actual = image(screenshot, "actual screenshot '%s'".formatted(name));
    ImageComparisonResult result = new ImageComparison(expected, actual)
        .setPixelToleranceLevel(tolerance)
        .compareImages();
    ImageComparisonState state = result.getImageComparisonState();
    if (state == ImageComparisonState.SIZE_MISMATCH) {
      String message = "Screenshot '%s' has dimensions %d×%d (expected %d×%d)"
          .formatted(name, actual.getWidth(), actual.getHeight(), expected.getWidth(), expected.getHeight());
      throw new ScreenshotMismatchError(message,
          new ScreenshotDiff(name, baseline, screenshot, png(name, sideBySide(expected, actual))));
    }
    if (state == ImageComparisonState.MISMATCH) {
      String message = "Screenshot '%s' differs from its baseline (pixel colour tolerance %.2f%%, average colour difference %.2f%%)"
          .formatted(name, tolerance * 100, result.getDifferencePercent());
      throw new ScreenshotMismatchError(message, new ScreenshotDiff(name, baseline, screenshot, png(name, result.getResult())));
    }
  }

  private byte[] png(String name, BufferedImage image) {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    try {
      if (!ImageIO.write(image, "png", output)) {
        throw new IOException("No PNG encoder is available");
      }
      return output.toByteArray();
    } catch (IOException e) {
      throw new UncheckedIOException("Could not encode the difference for screenshot '%s' as PNG".formatted(name), e);
    }
  }

  private BufferedImage sideBySide(BufferedImage expected, BufferedImage actual) {
    BufferedImage difference = new BufferedImage(expected.getWidth() + actual.getWidth(),
        Math.max(expected.getHeight(), actual.getHeight()), BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = difference.createGraphics();
    try {
      graphics.drawRenderedImage(expected, new AffineTransform());
      graphics.drawRenderedImage(actual, AffineTransform.getTranslateInstance(expected.getWidth(), 0));
    } finally {
      graphics.dispose();
    }
    return difference;
  }

  private byte[] baseline(String name) {
    try {
      return store.read(name);
    } catch (UncheckedIOException e) {
      if (e.getCause() instanceof NoSuchFileException missing) {
        throw new MissingBaselineException("Baseline screenshot '%s' is missing at %s"
            .formatted(name, Path.of(missing.getFile()).toAbsolutePath()));
      }
      throw e;
    }
  }

  private BufferedImage image(byte[] screenshot, String description) {
    try {
      BufferedImage image = ImageIO.read(new ByteArrayInputStream(screenshot));
      if (image == null) {
        throw new IllegalArgumentException("Could not recognize the image format of %s".formatted(description));
      }
      return image;
    } catch (IOException e) {
      throw new UncheckedIOException("Could not decode %s".formatted(description), e);
    }
  }
}
