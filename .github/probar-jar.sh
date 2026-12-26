#!/usr/bin/env bash
# Prueba el .jar que se descarga la gente, no el código: instala NeoForge de cero, pone en mods/ solo el mod y GeckoLib, y arranca un mundo normal.
# Las demás pruebas salen de Gradle y usan mundos planos: aquí se mira que las estructuras salgan en los biomas de Minecraft, que se puedan
# generar y que en el Puesto esté quien da el Examen. Se cierra con «stop», como haría cualquiera.
#   probar-jar.sh <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta vacía>
set -euo pipefail
trap '' PIPE # si el servidor se cae, que se diga por qué
jar=$(realpath "$1"); gecko=$(realpath "$2"); neo=$3; dir=$4
datos=$(realpath "$(dirname "$0")/../src/main/resources/data/myhunterxh/worldgen/structure")

mkdir -p "$dir/mods"
cp "$jar" "$gecko" "$dir/mods/"
cd "$dir"
if [ ! -f run.sh ]; then
  curl -fsSL --retry 3 -o instalador.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$neo/neoforge-$neo-installer.jar"
  java -jar instalador.jar --installServer . > instalar.log 2>&1 || { tail -40 instalar.log; echo "::error::NeoForge no se instala"; exit 1; }
fi
echo "eula=true" > eula.txt
printf 'online-mode=false\nmax-tick-time=-1\nlevel-seed=287\nview-distance=6\n' > server.properties

rm -f ordenes; mkfifo ordenes
bash run.sh nogui < ordenes > servidor.log 2>&1 &
pid=$!
exec 3> ordenes

fallos=0
falla() { echo "::error::$1"; fallos=$((fallos + 1)); }
vivo() { kill -0 "$pid" 2>/dev/null; }
# espera <segundos> <expresión>: a que salga en el registro a partir de donde se mandó la última orden
desde=0
espera() {
  for _ in $(seq 1 "$1"); do
    if [ -n "$(ultima "$2")" ]; then return 0; fi
    vivo || return 1
    sleep 1
  done
  return 1
}
manda() { desde=$(wc -l < servidor.log); echo "$1" >&3 || true; }
ultima() { tail -n +"$((desde + 1))" servidor.log | grep -E "$1" | tail -1 || true; }

if ! espera 300 'Done \('; then
  tail -60 servidor.log
  echo "::error::El .jar instalado no arranca"
  vivo && kill "$pid"
  exit 1
fi
echo "ARRANCA: $(ultima 'Done \(' | sed 's/.*Done/Done/')"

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

manda "stop"
espera 120 'All dimensions are saved' || falla "La partida no se cierra"
exec 3>&-
for _ in $(seq 1 30); do vivo || break; sleep 1; done
vivo && { falla "El servidor se queda abierto después de guardar"; kill "$pid"; }

# Un fallo del mod, aunque el servidor siga en pie.
if grep -nE '/(ERROR|FATAL)\]' servidor.log | grep -iE 'myhunterxh' | head -20 | grep .; then falla "El registro del servidor trae errores del mod"; fi
grep -E '/(ERROR|FATAL)\]' servidor.log | sort | uniq -c | sort -rn | head -10 || true
if [ "$fallos" -gt 0 ]; then tail -30 servidor.log; exit 1; fi
echo "JAR OK"
