package io.student.rangiffler.domain;

public enum PeopleTab {

  FRIENDS("Friends"),
  ALL_PEOPLE("All People"),
  OUTCOME_INVITATIONS("Outcome invitations"),
  INCOME_INVITATIONS("Income invitations");

  private final String name;

  PeopleTab(String name) {
    this.name = name;
  }

  @Override
  public String toString() {
    return name;
  }
}
