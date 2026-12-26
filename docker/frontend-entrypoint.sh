#!/bin/sh
set -eu

OUT_DIR="${OUT_DIR:-/dist}"
mkdir -p "$OUT_DIR"

if [ -d /workspace-src/src ] && [ -f /workspace-src/index.html ]; then
  echo "[frontend-builder] Building mounted workspace frontend offline..."
  rm -rf /opt/frontend/src
  cp -r /workspace-src/src /opt/frontend/src
  cp /workspace-src/index.html /opt/frontend/index.html
  if [ -f /workspace-src/vite.config.js ]; then
    cp /workspace-src/vite.config.js /opt/frontend/vite.config.js
  fi
  rm -rf "${OUT_DIR:?}"/*
  cd /opt/frontend
  npm run build -- --outDir "$OUT_DIR" --emptyOutDir
else
  echo "[frontend-builder] Copying pre-baked dist..."
  rm -rf "${OUT_DIR:?}"/*
  cp -r /opt/dist-baked/* "$OUT_DIR"/
fi
