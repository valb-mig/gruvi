#!/bin/sh
set -eu

repo=valb-mig/gruvi
dst="$HOME/.local/opt/gruvi"
bin="$HOME/.local/bin"
apps="$HOME/.local/share/applications"
icons="$HOME/.local/share/icons/hicolor/256x256/apps"
tmp=
live=
[ ! -t 1 ] || [ -n "${NO_COLOR:-}" ] || live=1

say() { printf '%s\n' "$*"; }

die() {
  printf 'gruvi: %s\n' "$*" >&2
  exit 1
}

paint() {
  if [ -n "$live" ]; then printf '\033[%sm%s\033[0m' "$1" "$2"; else printf '%s' "$2"; fi
}

banner() {
  if [ -n "$live" ]; then
    printf '\033[1m'
    cat <<'ART'

                          _
    __ _ _ __ _   ___   _(_)
   / _` | '__| | | \ \ / / |
  | (_| | |  | |_| |\ V /| |
   \__, |_|   \__,_| \_/ |_|
   |___/
ART
    printf '\033[0m\n'
  fi
  say "  $1"
  [ -z "$live" ] || say ""
}

step() {
  label=$1
  shift
  if [ -z "$live" ]; then
    say "  $label"
    "$@" >"$tmp/log" 2>&1 || { cat "$tmp/log" >&2; die "parou em: $label."; }
    return
  fi
  "$@" >"$tmp/log" 2>&1 &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    for mark in '|' / - "\\"; do
      printf '\r  %s  %s' "$mark" "$label"
      sleep 0.1
    done
  done
  if wait "$pid"; then
    printf '\r  %s %s\n' "$(paint 32 ok)" "$label"
  else
    printf '\r  %s  %s\n' "$(paint 31 x)" "$label"
    cat "$tmp/log" >&2
    die "parou em: $label."
  fi
}

latest() {
  curl -fsSL "https://api.github.com/repos/$repo/releases?per_page=50" |
    grep -o '"tag_name": *"desktop-v[^"]*"' | head -n 1 | sed 's/.*"\(desktop-v[^"]*\)"/\1/'
}

download() {
  bar=-sS
  [ -z "$live" ] || bar=--progress-bar
  say "  Baixando"
  curl -fL "$bar" "https://github.com/$repo/releases/download/$1/gruvi-desktop.tar.gz" -o "$tmp/gruvi.tar.gz" ||
    die "não deu para baixar. Confira a internet e rode de novo."
}

place() {
  rm -rf "$dst"
  mkdir -p "$(dirname "$dst")" "$bin"
  mv "$tmp/gruvi" "$dst"
  ln -sf "$dst/bin/gruvi" "$bin/gruvi"
}

enlist() {
  install -Dm644 "$dst/gruvi.png" "$icons/gruvi.png"
  mkdir -p "$apps" "${XDG_CONFIG_HOME:-$HOME/.config}"
  sed "s|^Exec=gruvi|Exec=$dst/bin/gruvi|" "$dst/gruvi.desktop" >"$apps/gruvi.desktop"
  refresh
  if command -v xdg-mime >/dev/null; then
    xdg-mime default gruvi.desktop x-scheme-handler/gruvi || true
  fi
}

refresh() {
  if command -v update-desktop-database >/dev/null; then
    update-desktop-database "$apps" || true
  fi
}

lacks() {
  libs=$( { ldconfig -p 2>/dev/null || /sbin/ldconfig -p 2>/dev/null || true; } | grep -c 'libmpv\.so' || true)
  if [ "$libs" = 0 ]; then
    id=$(. /etc/os-release 2>/dev/null && echo "${ID:-} ${ID_LIKE:-}")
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
    *)
      say ""
      say "Para usar o comando gruvi no terminal, ponha $bin no PATH."
      ;;
  esac
}

add() {
  [ "$(uname -s)" = Linux ] || die "o instalador é só para Linux."
  [ "$(uname -m)" = x86_64 ] || die "por enquanto só existe build para x86_64."
  for tool in curl tar install sed; do
    command -v "$tool" >/dev/null || die "falta o comando $tool. Instale e rode de novo."
  done
  tag="${GRUVI_VERSION:-}"
  [ -n "$tag" ] || tag=$(latest) || true
  [ -n "$tag" ] || die "não achei a versão do PC no GitHub. Confira a internet e rode de novo."
  banner "gruvi ${tag#desktop-v}"
  download "$tag"
  step Extraindo tar -xzf "$tmp/gruvi.tar.gz" -C "$tmp"
  step Instalando place
  step "Criando a entrada no menu" enlist
  say ""
  say "Pronto. Abra o gruvi pelo menu de aplicativos ou rode: gruvi"
  lacks
}

erase() {
  rm -rf "$dst"
  rm -f "$bin/gruvi" "$apps/gruvi.desktop" "$icons/gruvi.png"
  refresh
}

remove() {
  [ -e "$dst" ] || [ -e "$bin/gruvi" ] || die "não achei o gruvi instalado."
  banner "Desinstalando o gruvi"
  step Removendo erase
  say ""
  say "gruvi removido. Seus dados continuam em ~/.local/share/gruvi e ~/.config/gruvi."
}

main() {
  tmp=$(mktemp -d)
  trap 'rm -rf "$tmp"' EXIT
  case "${1:-}" in
    "") add ;;
    --remove) remove ;;
    *) die "não conheço $1. Use --remove para desinstalar." ;;
  esac
}

main "$@"
