package io.student.rangiffler.visual;

import io.student.rangiffler.config.TestConfig;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

public final class BaselineStore {

  private final Path directory;

  private BaselineStore(Path directory) {
    this.directory = directory;
  }

  public static BaselineStore current() {
    return new BaselineStore(Path.of(TestConfig.screenshotDir(), os(), TestConfig.browser()));
  }

  public byte[] read(String name) {
    Path file = file(name);
    try {
      return Files.readAllBytes(file);
    } catch (IOException e) {
      throw new UncheckedIOException("Could not read baseline screenshot at '%s'".formatted(file), e);
    }
  }

  public void write(String name, byte[] screenshot) {
    Path file = file(name);
    try {
      Files.createDirectories(directory);
      Path temporary = Files.createTempFile(directory, "baseline-", ".tmp");
      try {
        Files.write(temporary, screenshot);
        Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } finally {
        Files.deleteIfExists(temporary);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Could not write baseline screenshot to '%s'".formatted(file), e);
    }
  }

  private Path file(String name) {
    if (name.isBlank() || name.contains("/") || name.contains("\\") || name.contains(":")) {
      throw new IllegalArgumentException("Invalid baseline screenshot name '%s'".formatted(name));
    }
    return directory.resolve(name + ".png");
  }

  private static String os() {
    String name = System.getProperty("os.name").toLowerCase(Locale.ROOT);
    if (name.startsWith("mac") || name.startsWith("darwin")) {
      return "macos";
    }
    if (name.startsWith("windows")) {
      return "windows";
    }
    if (name.startsWith("linux")) {
      return "linux";
    }
    throw new IllegalStateException("Baseline screenshots are unsupported on '%s'".formatted(name));
  }
}
