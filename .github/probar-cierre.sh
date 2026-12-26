#!/usr/bin/env bash
# Repite lo que hacía el servidor que se quedó en «Saving worlds» (.github/probar-jar.sh): buscar estructuras, generar su sitio, soltarlo y cerrar
# en seguida. Un mundo nuevo cada vez, con el mod y sin él: si también le pasa al que no lo lleva, es de Minecraft.
#   probar-cierre.sh <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta vacía> <con|sin> <tanda> <minutos>
set -euo pipefail
aqui=$(realpath "$(dirname "$0")")
source "$aqui/servidor.sh"
datos=$aqui/../src/main/resources/data/myhunterxh/worldgen/structure
quien=$5; tanda=$6; fin=$((SECONDS + $7 * 60))
instala "${@:1:4}"
if [ "$quien" = sin ]; then
  rm -f mods/*.jar
  todas=(minecraft:village_plains minecraft:village_taiga minecraft:pillager_outpost minecraft:ruined_portal minecraft:shipwreck minecraft:mineshaft
    minecraft:trial_chambers minecraft:buried_treasure minecraft:ocean_ruin_cold minecraft:ocean_ruin_warm minecraft:igloo minecraft:swamp_hut)
else
  todas=()
  for f in "$datos"/*.json; do
    if ! grep -q '"myhunterxh:\(porpora\|mar_\|confin\)' "$f"; then todas+=("myhunterxh:$(basename "$f" .json)"); fi
  done
fi
veces=0; colgados=0
while [ "$SECONDS" -lt "$fin" ]; do
  veces=$((veces + 1)); desde=0
  rm -rf world
  printf 'online-mode=false\nmax-tick-time=-1\nlevel-seed=%s\nview-distance=6\n' "$((tanda * 1000 + veces))" > server.properties
  arranca > /dev/null
  for s in $(printf '%s\n' "${todas[@]}" | shuf -n $((2 + veces % 4)) --random-source=<(yes "$tanda-$veces")); do
    manda "locate structure $s"
    espera 120 "nearest $s|Could not find" || { echo "no contesta al buscar $s"; continue; }
    sitio=$(ultima "nearest $s|Could not find")
    if [[ ! $sitio =~ \[(-?[0-9]+),\ ~,\ (-?[0-9]+)\] ]]; then continue; fi
    x=${BASH_REMATCH[1]}; z=${BASH_REMATCH[2]}
    manda "forceload add $((x - 40)) $((z - 40)) $((x + 40)) $((z + 40))"
    espera 120 'force loaded' || echo "no contesta al generar"
    manda "forceload remove all"
    espera 10 'force loaded' || true
  done
  manda "stop"
  if espera 40 'All dimensions are saved'; then
    exec 3>&-
    for _ in $(seq 1 60); do vivo || break; sleep 0.5; done
    if vivo; then echo "== vez $veces: guarda y no se apaga"; mata; fi
  else
    colgados=$((colgados + 1))
    echo "== vez $veces: colgado, semilla $((tanda * 1000 + veces))"
    grep -a 'locate\|nearest\|force loaded\|Stopping\|Saving' servidor.log | tail -14
    jstack "$(pgrep -P "$pid" java)" | grep -A 40 -E '^"(Server thread|Worker-Main|IO-Worker)' | head -260 || true
    if [ "$quien" = con ]; then espera 75 'hilo Worker' || true; sleep 5; grep -a CIERRE servidor.log | cut -c1-1200 | head -120 || true; fi
    exec 3>&-
    mata
  fi
  wait "$pid" 2>/dev/null || true
done
echo "CIERRES $quien mod, tanda $tanda: $colgados colgados de $veces"
