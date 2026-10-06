#!/bin/bash
# Vigila los nodos de Nyx desde la Mac y avisa con una notificación cuando uno falla DE VERDAD.
#
# Por qué no basta con programar check-nodes.sh: el 6 oct 2026 São Paulo dejó de responder desde
# la Mac y se reinició sin necesidad — la caja estaba bien y lo roto era la ruta Starlink →
# Cirion → Vultr (ver OPERACION.md, "No responde: ¿la caja o el camino?"). Un vigilante que solo
# mire desde aquí habría dado "nodo caído" durante horas por algo que no es nuestro ni se arregla
# reiniciando. Así que, antes de avisar, cada fallo se clasifica:
#
#   falla    la Mac SÍ llega al 4001 pero alguna sonda falla → problema del nodo (binario,
#            protocolo, disco…). Avisa.
#   caido    la Mac no llega y la OTRA caja tampoco → la caja está caída. Avisa.
#   camino   la Mac no llega pero la otra caja sí → ruta rota entre operadores. Solo registro:
#            la app ya lo esquiva con el otro nodo y no hay nada que hacer en la caja.
#   sin-confirmar  la Mac no llega y tampoco puede preguntar a la otra caja. Avisa: puede ser
#            que caigan las dos, y eso es lo peor que puede pasar.
#
# Sin internet en la Mac no hace nada: un portátil cerrado en un tren no es una avería.
#
# Avisa solo al CAMBIAR de estado (y una vez al recuperarse). Repetir el mismo aviso cada media
# hora es la forma más rápida de que se ignore — mismo criterio que comprobar-denuncias.sh.
#
# Instalación: bash infra/nyx-node/aviso/instalar.sh
set -uo pipefail

DIR="$(cd "$(dirname "$0")" && pwd)"
CHECK="$DIR/../check-nodes.sh"
ESTADO_DIR="$HOME/Library/Application Support/Nyx/vigilancia"
mkdir -p "$ESTADO_DIR"

log() { echo "$(date '+%F %T') $*"; }

avisar() {
  osascript -e "display notification \"$1\" with title \"Nyx · nodos\" sound name \"Basso\"" 2>/dev/null
  log "AVISO: $1"
}

# ¿Llega la Mac al puerto? (nc de macOS: -G = timeout de conexión)
llega() { nc -z -G 8 "$1" "$2" >/dev/null 2>&1; }

# Sin internet, callar.
llega 1.1.1.1 443 || llega 8.8.8.8 53 || exit 0

salida=$(bash "$CHECK" 2>&1)
codigo=$?
[ "$codigo" -eq 2 ] && { log "check-nodes no pudo arrancar: $salida"; exit 0; }

# Los nombres de todos los nodos, de la misma constante que usa la app (vía check-nodes -v sería
# otra pasada de sondas; aquí basta con el formato de su cabecera y sus filas).
KT="$DIR/../../../native-bridge/src/main/java/chat/neto/nyx/nativebridge/Libp2pNode.kt"
NODOS=()
while IFS= read -r n; do NODOS+=("$n"); done < <(
  sed -n '/const val DEFAULT_BOOTSTRAP/,/^$/p' "$KT" | grep -oE '/dns4/[^/]+' | cut -d/ -f3
)

for nodo in "${NODOS[@]}"; do
  if ! grep -qE "^  !!  $nodo " <<<"$salida"; then
    estado=ok
  elif llega "$nodo" 4001; then
    estado=falla
  else
    estado=sin-confirmar
    for otro in "${NODOS[@]}"; do
      [ "$otro" = "$nodo" ] && continue
      r=$(ssh -o BatchMode=yes -o ConnectTimeout=15 "root@$otro" \
            "timeout 8 bash -c '</dev/tcp/$nodo/4001' && echo si || echo no" 2>/dev/null)
      case "$r" in
        si) estado=camino; break ;;
        no) estado=caido; break ;;
      esac
    done
  fi

  fichero="$ESTADO_DIR/$nodo"
  previo=$(cat "$fichero" 2>/dev/null || echo ok)
  [ "$estado" = "$previo" ] && continue
  echo "$estado" > "$fichero"

  case "$estado" in
    ok)
      log "$nodo: recuperado (antes: $previo)"
      # Solo se avisa de la recuperación si antes se avisó del fallo.
      [ "$previo" != camino ] && avisar "$nodo vuelve a responder."
      ;;
    camino)
      log "$nodo: no llega desde la Mac pero sí desde la otra caja — ruta rota, no se avisa" ;;
    falla)
      detalle=$(grep -A3 -E "^  !!  $nodo " <<<"$salida" | head -2 | tail -1 | sed 's/^ *//' | cut -c1-90)
      avisar "$nodo responde pero falla una sonda: $detalle" ;;
    caido)
      avisar "$nodo no responde ni desde la otra caja: parece caído." ;;
    sin-confirmar)
      avisar "$nodo no responde y no se pudo confirmar desde la otra caja." ;;
  esac
done
exit 0
