package io.student.rangiffler.domain;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Статус дружбы с пользователем строки глазами текущего пользователя, как FriendStatus в GraphQL-схеме rfr-api, и то,
 * что строка People показывает для него: кнопки и плашку Waiting.... Кнопки, которых нет в списке, в строке отсутствуют.
 */
public enum FriendStatus {

  NOT_FRIEND(false, PeopleAction.ADD),
  FRIEND(false, PeopleAction.REMOVE),
  INVITATION_SENT(true, PeopleAction.CANCEL),
  INVITATION_RECEIVED(false, PeopleAction.ACCEPT, PeopleAction.DECLINE);

  private static final String WAITING = "Waiting...";

  private final boolean waiting;
  private final List<PeopleAction> actions;

  FriendStatus(boolean waiting, PeopleAction... actions) {
    this.waiting = waiting;
    this.actions = List.of(actions);
  }

  public boolean waiting() {
    return waiting;
  }

  public Optional<String> waitingLabel() {
    return waiting ? Optional.of(WAITING) : Optional.empty();
  }

  public List<PeopleAction> actions() {
    return actions;
  }

  public String controlsText() {
    return waitingLabel().map(label -> label + " ").orElse("")
        + actions.stream().map(PeopleAction::toString).collect(Collectors.joining(" "));
  }

  @Override
  public String toString() {
    return name() + " (кнопки " + actions + (waiting ? ", плашка " + WAITING : "") + ")";
  }
}
