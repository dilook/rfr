package io.student.rangiffler.network;

import com.microsoft.playwright.Route;

import java.util.function.Consumer;

/**
 * Обработчик Playwright для именованной операции GraphQL. Для остальных запросов он вызывает
 * {@link Route#fallback()}, чтобы их могли обработать следующие зарегистрированные операции.
 * Allure показывает имя и параметры стаба через {@code toString()}.
 */
public interface GqlOperation extends Consumer<Route> {
}
