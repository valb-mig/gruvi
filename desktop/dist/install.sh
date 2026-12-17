#!/bin/sh
set -e
cd "$(dirname "$0")/.."
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk}" ../gradlew :app:createReleaseDistributable
src=app/build/compose/binaries/main-release/app/gruvi
dst="$HOME/.local/opt/gruvi"
rm -rf "$dst"
mkdir -p "$HOME/.local/opt" "$HOME/.local/bin"
cp -r "$src" "$dst"
ln -sf "$dst/bin/gruvi" "$HOME/.local/bin/gruvi"
install -Dm644 app/icon.png "$HOME/.local/share/icons/hicolor/256x256/apps/gruvi.png"
mkdir -p "$HOME/.local/share/applications"
sed "s|^Exec=gruvi|Exec=$dst/bin/gruvi|" dist/gruvi.desktop > "$HOME/.local/share/applications/gruvi.desktop"
command -v update-desktop-database >/dev/null && update-desktop-database "$HOME/.local/share/applications" || true
command -v xdg-mime >/dev/null && xdg-mime default gruvi.desktop x-scheme-handler/gruvi || true
echo "gruvi instalado em $dst"
