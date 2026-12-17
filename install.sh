#!/bin/sh
set -eu

repo=valb-mig/gruvi
dst="$HOME/.local/opt/gruvi"
bin="$HOME/.local/bin"
apps="$HOME/.local/share/applications"
icons="$HOME/.local/share/icons/hicolor/256x256/apps"

say() { printf '%s\n' "$*"; }
die() {
  printf 'gruvi: %s\n' "$*" >&2
  exit 1
}

if [ "${1:-}" = "--remove" ]; then
  rm -rf "$dst" "$bin/gruvi" "$apps/gruvi.desktop" "$icons/gruvi.png"
  say "gruvi removido. Seus dados continuam em ~/.local/share/gruvi e ~/.config/gruvi."
  exit 0
fi

[ "$(uname -s)" = Linux ] || die "o instalador é só para Linux"
[ "$(uname -m)" = x86_64 ] || die "por enquanto só existe build para x86_64"
command -v curl >/dev/null || die "precisa do curl"
command -v tar >/dev/null || die "precisa do tar"

tag="${GRUVI_VERSION:-}"
if [ -z "$tag" ]; then
  tag=$(curl -fsSL "https://api.github.com/repos/$repo/releases?per_page=50" |
    grep -o '"tag_name": *"desktop-v[^"]*"' | head -n 1 | sed 's/.*"\(desktop-v[^"]*\)"/\1/')
fi
[ -n "$tag" ] || die "não achei nenhuma release do PC em github.com/$repo/releases"

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
say "Baixando gruvi $tag..."
curl -fL --progress-bar "https://github.com/$repo/releases/download/$tag/gruvi-desktop.tar.gz" -o "$tmp/gruvi.tar.gz"
tar -xzf "$tmp/gruvi.tar.gz" -C "$tmp"

rm -rf "$dst"
mkdir -p "$(dirname "$dst")" "$bin"
mv "$tmp/gruvi" "$dst"
ln -sf "$dst/bin/gruvi" "$bin/gruvi"
install -Dm644 "$dst/gruvi.png" "$icons/gruvi.png"
mkdir -p "$apps"
sed "s|^Exec=gruvi|Exec=$dst/bin/gruvi|" "$dst/gruvi.desktop" > "$apps/gruvi.desktop"
command -v update-desktop-database >/dev/null && update-desktop-database "$apps" || true
mkdir -p "${XDG_CONFIG_HOME:-$HOME/.config}"
command -v xdg-mime >/dev/null && xdg-mime default gruvi.desktop x-scheme-handler/gruvi 2>/dev/null || true

say "gruvi $tag instalado. Abra pelo menu de aplicativos ou rode: gruvi"

libs=$( { ldconfig -p 2>/dev/null || /sbin/ldconfig -p 2>/dev/null || true; } | grep -c 'libmpv\.so' || true)
if [ "$libs" = 0 ]; then
  id=$(. /etc/os-release 2>/dev/null && echo "$ID ${ID_LIKE:-}")
  case "$id" in
    *arch*) hint="sudo pacman -S mpv" ;;
    *debian* | *ubuntu*) hint="sudo apt install libmpv2" ;;
    *fedora* | *rhel*) hint="sudo dnf install mpv-libs" ;;
    *suse*) hint="sudo zypper install libmpv2" ;;
    *) hint="instale o mpv (libmpv) pelo gerenciador de pacotes da sua distro" ;;
  esac
  say ""
  say "Falta a libmpv, que o gruvi usa para tocar. Instale com:"
  say "  $hint"
fi

case ":$PATH:" in
  *":$bin:"*) ;;
  *) say "Para usar o comando gruvi no terminal, ponha $bin no PATH." ;;
esac
