#!/bin/sh
# Minimal Maven launcher for macOS/Linux.
# Uses "mvn" if it is installed; otherwise downloads Apache Maven once into
# ~/.m2/wrapper/dists and runs it from there.
# Usage: ./mvnw test        (same arguments as mvn)
set -e
MVN_VERSION=3.9.11
MVN_HOME="$HOME/.m2/wrapper/dists/apache-maven-$MVN_VERSION"
MVN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/$MVN_VERSION/apache-maven-$MVN_VERSION-bin.tar.gz"

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

if [ ! -x "$MVN_HOME/apache-maven-$MVN_VERSION/bin/mvn" ]; then
  echo "Downloading Apache Maven $MVN_VERSION ..."
  mkdir -p "$MVN_HOME"
  curl -fsSL "$MVN_URL" | tar -xz -C "$MVN_HOME"
fi

exec "$MVN_HOME/apache-maven-$MVN_VERSION/bin/mvn" "$@"
