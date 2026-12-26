#!/usr/bin/env bash
# Prueba el .jar que se descarga la gente, no el código: instala NeoForge de cero, pone en mods/ solo el mod y GeckoLib, y arranca un mundo normal.
# Las demás pruebas salen de Gradle y usan mundos planos: aquí se mira que las estructuras salgan en los biomas de Minecraft, que se puedan
# generar y que en el Puesto esté quien da el Examen. Se cierra con «stop», como haría cualquiera.
#   probar-jar.sh <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta vacía>
set -euo pipefail
aqui=$(realpath "$(dirname "$0")")
source "$aqui/servidor.sh"
datos=$aqui/../src/main/resources/data/myhunterxh/worldgen/structure

instala "$@"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-seed=287\nview-distance=6\n' > server.properties
arranca

# Las de los biomas de Minecraft. Las de la Pórpora y el Continente las recorre entera la prueba de la isla.
for f in "$datos"/*.json; do
  s=$(basename "$f" .json)
  grep -q '"myhunterxh:\(porpora\|mar_\|confin\)' "$f" && continue
  manda "locate structure myhunterxh:$s"
  if ! espera 240 "nearest myhunterxh:$s|Could not find"; then falla "No contesta al buscar $s"; continue; fi
  sitio=$(ultima "nearest myhunterxh:$s|Could not find")
  if [[ ! $sitio =~ \[(-?[0-9]+),\ ~,\ (-?[0-9]+)\]\ \(([0-9]+) ]]; then falla "No sale ninguna estructura $s"; continue; fi
  x=${BASH_REMATCH[1]}; z=${BASH_REMATCH[2]}; lejos=${BASH_REMATCH[3]}
  manda "forceload add $((x - 40)) $((z - 40)) $((x + 40)) $((z + 40))"
  if ! espera 120 'force loaded'; then falla "No se genera $s en $x, $z"; continue; fi
  echo "ESTRUCTURA $s: en $x, $z, a $lejos bloques"
  if [ "$s" = exam_post ]; then
    hay=
    for _ in $(seq 1 15); do
      manda "execute positioned $x 80 $z if entity @e[type=myhunterxh:examiner,distance=..250]"
      espera 10 'Test (passed|failed)' || true
      if [[ $(ultima 'Test (passed|failed)') == *passed* ]]; then hay=1; break; fi
      sleep 1
    done
    if [ -n "$hay" ]; then echo "EXAMEN: hay quien lo dé"; else falla "En el Puesto no hay nadie que dé el Examen"; fi
  fi
  manda "forceload remove all"
  espera 10 'force loaded' || true
done

cierra
if [ "$fallos" -gt 0 ]; then tail -30 servidor.log; exit 1; fi
echo "JAR OK"
