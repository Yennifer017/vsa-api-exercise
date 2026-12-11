#!/bin/sh
# ----------------------------------------------------------------------------
# Maven Wrapper (script-only) para Linux / macOS / Git Bash.
#
# Lee la versión de Maven desde .mvn/wrapper/maven-wrapper.properties,
# la descarga la primera vez en ~/.m2/wrapper/dists y ejecuta `mvn`.
# Variables opcionales:
#   MVNW_REPOURL    espejo (mirror) alterno del repositorio Maven.
#   MAVEN_USER_HOME directorio base de caché (por defecto ~/.m2).
# ----------------------------------------------------------------------------
set -eu

die() {
  echo "mvnw: $*" >&2
  exit 1
}

APP_HOME=$(cd "$(dirname "$0")" && pwd -P)
PROPS_FILE="$APP_HOME/.mvn/wrapper/maven-wrapper.properties"
[ -f "$PROPS_FILE" ] || die "no se encontró $PROPS_FILE"

DIST_URL=$(sed -n 's/^distributionUrl=//p' "$PROPS_FILE" | tr -d '\r' | head -n 1)
[ -n "$DIST_URL" ] || die "distributionUrl no está definido en $PROPS_FILE"

if [ -n "${MVNW_REPOURL:-}" ]; then
  DIST_URL="${MVNW_REPOURL%/}/org/apache/maven/${DIST_URL##*/org/apache/maven/}"
fi

DIST_FILE=${DIST_URL##*/}            # apache-maven-3.9.11-bin.zip
DIST_NAME=${DIST_FILE%.zip}          # apache-maven-3.9.11-bin
MAVEN_DIR_NAME=${DIST_NAME%-bin}     # apache-maven-3.9.11

MAVEN_USER_HOME=${MAVEN_USER_HOME:-"$HOME/.m2"}
INSTALL_DIR="$MAVEN_USER_HOME/wrapper/dists/$DIST_NAME"
MAVEN_HOME_DIR="$INSTALL_DIR/$MAVEN_DIR_NAME"

if [ ! -f "$MAVEN_HOME_DIR/bin/mvn" ]; then
  echo "Descargando Maven desde $DIST_URL" >&2
  mkdir -p "$INSTALL_DIR"
  TMP_DIR=$(mktemp -d "${TMPDIR:-/tmp}/mvnw.XXXXXX")
  trap 'rm -rf "$TMP_DIR"' EXIT
  ZIP_FILE="$TMP_DIR/$DIST_FILE"

  if command -v curl >/dev/null 2>&1; then
    curl -fsSL -o "$ZIP_FILE" "$DIST_URL" || die "falló la descarga de $DIST_URL"
  elif command -v wget >/dev/null 2>&1; then
    wget -q -O "$ZIP_FILE" "$DIST_URL" || die "falló la descarga de $DIST_URL"
  else
    die "se requiere curl o wget para descargar Maven"
  fi

  mkdir -p "$TMP_DIR/extract"
  if command -v unzip >/dev/null 2>&1; then
    unzip -q "$ZIP_FILE" -d "$TMP_DIR/extract" || die "falló la extracción de Maven"
  elif command -v tar >/dev/null 2>&1; then
    tar -xf "$ZIP_FILE" -C "$TMP_DIR/extract" || die "falló la extracción de Maven"
  else
    die "se requiere unzip o tar para extraer Maven"
  fi

  [ -d "$TMP_DIR/extract/$MAVEN_DIR_NAME" ] || die "el archivo descargado no contiene $MAVEN_DIR_NAME"
  rm -rf "$MAVEN_HOME_DIR"
  mv "$TMP_DIR/extract/$MAVEN_DIR_NAME" "$MAVEN_HOME_DIR"
  chmod +x "$MAVEN_HOME_DIR/bin/mvn"
  rm -rf "$TMP_DIR"
  trap - EXIT
fi

export MAVEN_PROJECTBASEDIR="$APP_HOME"
exec "$MAVEN_HOME_DIR/bin/mvn" "$@"
