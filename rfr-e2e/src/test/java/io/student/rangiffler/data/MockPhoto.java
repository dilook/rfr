package io.student.rangiffler.data;

/**
 * Фото mock-ленты rfr-api из resources/mock/query_feed.json и query_feed_with_friends.json: пока фото не хранятся в БД,
 * лента одинакова у всех пользователей, и тесты сверяют UI с ней.
 */
public enum MockPhoto {

  AMSTERDAM("Амстердам!", "Netherlands", true, 0),
  PARIS("Париж!", "France", true, 2),
  PETERSBURG("Петербург!", "Russian Federation", true, 0),
  NEW_YORK("Нью-Йорк!", "United States", true, 1),
  PRAGUE("Старая Прага завораживает!", "Czech Republic", false, 0),
  MUNICH("Мюнхен - мой любимый город!", "Germany", false, 0),
  THAILAND("Обожаю Таиланд!", "Thailand", false, 1);

  private final String description;
  private final String country;
  private final boolean own;
  private final int likes;

  MockPhoto(String description, String country, boolean own, int likes) {
    this.description = description;
    this.country = country;
    this.own = own;
    this.likes = likes;
  }

  public String description() {
    return description;
  }

  public String country() {
    return country;
  }

  public boolean own() {
    return own;
  }

  public int likes() {
    return likes;
  }
}
