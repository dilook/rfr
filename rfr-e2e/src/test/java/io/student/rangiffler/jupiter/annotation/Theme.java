package io.student.rangiffler.jupiter.annotation;

import com.microsoft.playwright.options.ColorScheme;
import io.student.rangiffler.jupiter.extension.ThemeExtension;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.function.Supplier;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@ExtendWith(ThemeExtension.class)
public @interface Theme {

  Mode value();

  enum Mode {
    LIGHT("light", ColorScheme.LIGHT),
    DARK("dark", ColorScheme.DARK);

    private final String name;
    private final ColorScheme scheme;

    Mode(String name, ColorScheme scheme) {
      this.name = name;
      this.scheme = scheme;
    }

    public ColorScheme scheme() {
      return scheme;
    }

    public String script() {
      return "window.localStorage.setItem('mui-mode', '%s')".formatted(name);
    }

    public String toString() {
      return name;
    }
  }
}
