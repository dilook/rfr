#!/bin/sh
set -eu

cd "$(dirname "$0")/../.."
active=$(jaq -r '.stop_hook_active // false')
respond() {
  if [ "$active" = true ]; then
    jaq -n --arg reason "$1" '{systemMessage: $reason}'
  else
    jaq -n --arg reason "$1" '{decision: "block", reason: $reason}'
  fi
}
branch=$(git symbolic-ref -q --short HEAD || true)
main=$({ [ -n "$branch" ] && git config "branch.$branch.base"; } || git symbolic-ref -q --short refs/remotes/origin/HEAD || printf 'master')
if ! git rev-parse -q --verify "$main^{commit}" >/dev/null; then
  respond "Проверка минорных версий модулей не выполнена: база ветки «${main}» не найдена, задай существующую ветку командой git config branch.${branch}.base <целевая-ветка>"
  exit 0
fi
base=$(git merge-base HEAD "$main")

version() {
  case "$1" in
    package.json)
      value=$(jaq -er '.version | select(type == "string")') || return 1
      ;;
    build.gradle)
      value=$(awk -F '["\047]' '/^[[:space:]]*version[[:space:]]*=[[:space:]]*["\047][^"\047]+["\047][[:space:]]*$/ { print $2; exit }') || return 1
      ;;
  esac
  case "$value" in
    ''|*[!0-9.]*) return 1 ;;
  esac
  printf '%s\n' "$value" | rg -qx '(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)' || return 1
  printf '%s\n' "$value"
}

check_module() {
  exclude=':(exclude,glob,icase)**/*.md'
  if git diff --quiet "$base" -- "$1" "$exclude"; then
    untracked=$(git ls-files --others --exclude-standard -- "$1" "$exclude") || return
    [ -n "$untracked" ] || return 0
  else
    [ "$?" -eq 1 ] || return 1
  fi
  manifest=$2
  path=$1/$manifest
  if ! baseline=$(git show "$base:$path") ||
     ! previous=$(printf '%s\n' "$baseline" | version "$manifest") ||
     ! actual=$(version "$manifest" < "$path"); then
    printf '%s: не удалось проверить версию, ожидался формат X.Y.Z\n' "$path"
    return 0
  fi
  major=${previous%%.*}
  remainder=${previous#*.}
  minor=${remainder%%.*}
  expected="$major.$((minor + 1)).0"
  if [ "$actual" != "$expected" ]; then
    printf '%s: установи версию %s, сейчас %s\n' "$path" "$expected" "$actual"
  fi
  if [ "$manifest" = package.json ] &&
     ! jaq -e --arg version "$actual" '.version == $version and .packages[""].version == $version' "$1/package-lock.json" >/dev/null; then
    printf '%s/package-lock.json: синхронизируй обе записи версии с package.json\n' "$1"
  fi
}

messages=$(
  check_module rfr-auth build.gradle || exit
  check_module rfr-api build.gradle || exit
  check_module rfr-gql-client package.json || exit
)
if [ -z "$messages" ]; then
  printf '{}\n'
  exit 0
fi
respond "Проверка минорных версий модулей:
$messages"
