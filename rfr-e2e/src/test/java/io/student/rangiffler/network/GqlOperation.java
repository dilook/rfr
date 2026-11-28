package io.student.rangiffler.network;

import com.microsoft.playwright.Route;

/**
 * Стаб именованной операции GraphQL. В Allure он отображается через {@code toString()}, поэтому представление
 * должно содержать имя операции и значимые параметры стаба.
 */
public interface GqlOperation {

  String name();

  void fulfill(Route route);
}
