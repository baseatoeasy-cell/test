#!/usr/bin/env bash
set -euo pipefail
GRADLE_VERSION=8.8
BASE="${HOME}/.rottweiler-gradle"
DIST="${BASE}/gradle-${GRADLE_VERSION}"
if command -v gradle >/dev/null 2>&1 && gradle --version | grep -q "Gradle ${GRADLE_VERSION}"; then
  gradle --no-daemon clean build
else
  mkdir -p "$BASE"
  if [ ! -x "$DIST/bin/gradle" ]; then
    echo "Téléchargement de Gradle ${GRADLE_VERSION}..."
    curl -fL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "${BASE}/gradle.zip"
    unzip -oq "${BASE}/gradle.zip" -d "$BASE"
  fi
  "$DIST/bin/gradle" --no-daemon clean build
fi
echo "JAR compilé dans build/libs/"
