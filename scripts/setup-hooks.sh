#!/bin/sh
set -eu

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_ROOT="$(CDPATH= cd -- "${SCRIPT_DIR}/.." && pwd)"
GIT_DIR="${REPO_ROOT}/.git"
SOURCE_HOOK="${SCRIPT_DIR}/hooks/pre-commit"
HOOKS_DIR="${GIT_DIR}/hooks"
TARGET_HOOK="${HOOKS_DIR}/pre-commit"

if [ ! -d "$GIT_DIR" ]; then
    printf 'エラー: .git ディレクトリが見つかりません (%s)。Git リポジトリ内で実行してください。\n' "$GIT_DIR" >&2
    exit 1
fi

if [ ! -f "$SOURCE_HOOK" ]; then
    printf 'エラー: フック本体が見つかりません (%s)。\n' "$SOURCE_HOOK" >&2
    exit 1
fi

mkdir -p "$HOOKS_DIR"

if [ -e "$TARGET_HOOK" ] || [ -L "$TARGET_HOOK" ]; then
    if ! cmp -s "$SOURCE_HOOK" "$TARGET_HOOK" 2>/dev/null; then
        TIMESTAMP="$(date +%Y%m%d%H%M%S)"
        BACKUP_PATH="${TARGET_HOOK}.backup.${TIMESTAMP}"
        cp -p "$TARGET_HOOK" "$BACKUP_PATH"
        printf '既存の pre-commit フックをバックアップしました: %s\n' "$BACKUP_PATH"
    fi
fi

cp "$SOURCE_HOOK" "$TARGET_HOOK"
chmod +x "$SOURCE_HOOK" "$TARGET_HOOK"

printf 'Git pre-commit フックをインストールしました: %s\n' "$TARGET_HOOK"
