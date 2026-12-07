import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MANIFESTS = {
    "rfr-auth": "build.gradle",
    "rfr-api": "build.gradle",
    "rfr-gql-client": "package.json",
}


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT, text=True)


def version(path, content):
    if path.endswith(".json"):
        value = json.loads(content)["version"]
    else:
        match = re.search(r"""^\s*version\s*=\s*['"]([^'"]+)['"]\s*$""", content, re.MULTILINE)
        value = match[1] if match else None
    if not isinstance(value, str) or not re.fullmatch(r"(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)", value):
        raise ValueError(f"{path}: ожидалась версия X.Y.Z")
    return value


def problems():
    pending = git("status", "--porcelain=v1", "-z", "--no-renames", "--untracked-files=all", "--", *MANIFESTS)
    paths = (entry[3:] for entry in pending.split("\0") if entry)
    modules = {path.split("/", 1)[0] for path in paths if not path.lower().endswith(".md")}
    for module, manifest in MANIFESTS.items():
        if module not in modules:
            continue
        path = f"{module}/{manifest}"
        try:
            major, minor, _ = version(path, git("show", f"HEAD:{path}")).split(".")
            expected = f"{major}.{int(minor) + 1}.0"
            actual = version(path, (ROOT / path).read_text(encoding="utf-8"))
            if actual != expected:
                yield f"{path}: установи версию {expected}, сейчас {actual}"
            if manifest == "package.json":
                lockfile = ROOT / module / "package-lock.json"
                lock = json.loads(lockfile.read_text(encoding="utf-8"))
                if lock["version"] != actual or lock["packages"][""]["version"] != actual:
                    yield f"{module}/package-lock.json: синхронизируй обе записи версии с package.json"
        except (OSError, KeyError, TypeError, ValueError, subprocess.CalledProcessError) as error:
            yield f"{path}: не удалось проверить версию ({error})"


def main(event):
    messages = list(problems())
    if not messages:
        print("{}")
        return
    message = "Проверка минорных версий модулей:\n" + "\n".join(messages)
    if event.get("stop_hook_active"):
        print(json.dumps({"systemMessage": message}, ensure_ascii=False))
    else:
        print(json.dumps({"decision": "block", "reason": message}, ensure_ascii=False))


if __name__ == "__main__":
    main(json.load(sys.stdin))
