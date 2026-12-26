#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
PATCH_FILE="$SCRIPT_DIR/reference.patch"

if [ ! -f "$PATCH_FILE" ]; then
  echo "[solve] Missing patch file: $PATCH_FILE" >&2
  exit 1
fi

cd "$ROOT_DIR"

if [ -d "$ROOT_DIR/.git" ]; then
  if git apply --reverse --check "$PATCH_FILE" >/dev/null 2>&1; then
    echo "[solve] Reference patch already applied."
    exit 0
  fi
  git apply --whitespace=nowarn "$PATCH_FILE"
else
  if patch -p1 --dry-run -R < "$PATCH_FILE" >/dev/null 2>&1; then
    echo "[solve] Reference patch already applied."
    exit 0
  fi
  patch -p1 < "$PATCH_FILE"
fi

echo "[solve] Applied reference solution cleanly."
