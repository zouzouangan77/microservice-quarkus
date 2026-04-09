#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 host:port [-- command args...]"
  exit 1
fi

TARGET="$1"
shift

HOST="${TARGET%:*}"
PORT="${TARGET##*:}"
TIMEOUT="${WAIT_FOR_IT_TIMEOUT:-60}"

START_TIME=$(date +%s)

echo "[wait-for-it] Waiting for ${HOST}:${PORT} (timeout: ${TIMEOUT}s)"
until (echo >"/dev/tcp/${HOST}/${PORT}") >/dev/null 2>&1; do
  NOW=$(date +%s)
  ELAPSED=$((NOW - START_TIME))
  if [[ ${ELAPSED} -ge ${TIMEOUT} ]]; then
    echo "[wait-for-it] Timeout while waiting for ${HOST}:${PORT}"
    exit 1
  fi
  sleep 1
done

echo "[wait-for-it] ${HOST}:${PORT} is available"

if [[ $# -gt 0 && "$1" == "--" ]]; then
  shift
fi

if [[ $# -gt 0 ]]; then
  exec "$@"
fi
