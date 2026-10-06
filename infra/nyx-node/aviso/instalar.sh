#!/bin/bash
# Instala los dos avisos del operador como LaunchAgents del usuario. Idempotente.
#
#   chat.neto.nyx.denuncias  cada 6 h: ¿hay denuncias nuevas en alguna caja?
#   chat.neto.nyx.nodos      cada 30 min: ¿falla de verdad algún nodo? (vigilar-nodos.sh)
set -euo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
mkdir -p "$HOME/Library/LaunchAgents" "$HOME/Library/Logs" "$HOME/keys/nyx-operator"

# instalar <etiqueta> <script> <log>
instalar() {
  local label="$1" script="$2" log="$3"
  local dest="$HOME/Library/LaunchAgents/$label.plist"
  sed -e "s|__RUTA__|$script|" -e "s|__LOG__|$log|" "$DIR/$label.plist" > "$dest"
  launchctl unload "$dest" 2>/dev/null || true
  launchctl load "$dest"
  echo "Instalado $label"
  echo "  registro:   $log"
  echo "  quitarlo:   launchctl unload $dest && rm $dest"
}

instalar chat.neto.nyx.denuncias "$DIR/comprobar-denuncias.sh" "$HOME/Library/Logs/nyx-denuncias.log"
instalar chat.neto.nyx.nodos "$DIR/vigilar-nodos.sh" "$HOME/Library/Logs/nyx-nodos.log"

echo
echo "Los dos arrancan ya (RunAtLoad) y callan si no hay nada que contar."
echo "Prueba del de denuncias, ahora:"
bash "$DIR/comprobar-denuncias.sh" && echo "(sin denuncias nuevas, o ninguna caja alcanzable: en ambos casos calla)"
