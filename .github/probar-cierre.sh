#!/usr/bin/env bash
# Abre y cierra un servidor muchas veces con terreno a medio hacer, para cazar el cuelgue en «Saving worlds». Con el mod y sin él: si también le
# pasa al que no lo lleva, es de Minecraft.
#   probar-cierre.sh <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta vacía> <con|sin> <tanda> <veces>
set -euo pipefail
source "$(realpath "$(dirname "$0")")/servidor.sh"
quien=$5; tanda=$6; veces=$7
instala "${@:1:4}"
if [ "$quien" = sin ]; then rm -f mods/*.jar; fi
printf 'online-mode=false\nmax-tick-time=-1\nlevel-seed=287\nview-distance=6\n' > server.properties
colgados=0
for i in $(seq 1 "$veces"); do
  desde=0
  arranca > /dev/null
  # Cada vez en un sitio sin estrenar, y con el terreno de alrededor todavía haciéndose.
  x=$((tanda * 20000 + i * 900)); z=$((i * 700 - 9000))
  manda "forceload add $x $z $((x + 80)) $((z + 80))"
  espera 120 'force loaded' || echo "no contesta"
  manda "forceload remove all"
  if [ "$((i % 2))" = 0 ]; then espera 10 'force loaded' || true; fi
  manda "stop"
  if espera 40 'All dimensions are saved'; then
    exec 3>&-
    for _ in $(seq 1 60); do vivo || break; sleep 0.5; done
    if vivo; then mata; fi
  else
    colgados=$((colgados + 1))
    echo "== vez $i: colgado"
    tail -4 servidor.log
    jstack "$(pgrep -P "$pid" java)" | grep -A 40 -E '^"(Server thread|Worker-Main|IO-Worker)' | head -260 || true
    if [ "$quien" = con ]; then espera 75 'hilo Worker' || true; sleep 5; grep -a CIERRE servidor.log | cut -c1-1200 | head -80 || true; fi
    exec 3>&-
    mata
    rm -f world/session.lock
  fi
  wait "$pid" 2>/dev/null || true
done
echo "CIERRES $quien mod, tanda $tanda: $colgados colgados de $veces"
