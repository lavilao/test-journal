#!/usr/bin/env bash
# Runs a Gradle task, retrying only when the failure is a dependency download
# problem (Maven 429 throttling, TLS timeouts, dropped connections).
#
# A real build or test failure is reported immediately and is never retried,
# so a red run always means the code is wrong, not that the network was.
set +e

max_attempts=3
attempt=1

while true; do
  log="$(mktemp)"
  ./gradlew "$@" 2>&1 | tee "$log"
  status="${PIPESTATUS[0]}"

  if [ "$status" -eq 0 ]; then
    rm -f "$log"
    exit 0
  fi

  if [ "$attempt" -lt "$max_attempts" ] && grep -qE \
      'Could not GET|status code 429|TLS handshake timeout|Connection reset|Could not resolve|Read timed out' \
      "$log"; then
    echo "::warning::Gradle $* failed downloading dependencies (attempt $attempt/$max_attempts); retrying"
    attempt=$((attempt + 1))
    sleep $((attempt * 20))
    continue
  fi

  rm -f "$log"
  exit "$status"
done
