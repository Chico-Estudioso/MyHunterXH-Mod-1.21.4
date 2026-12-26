# Un servidor de NeoForge recién instalado, con solo el mod y GeckoLib. Lo usan probar-jar.sh y probar-conectados.sh con «source».
trap '' PIPE # si el servidor se cae, que se diga por qué

fallos=0
falla() { echo "::error::$1"; fallos=$((fallos + 1)); }

# instala <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta>: deja la carpeta lista y se queda en ella
instala() {
  local jar gecko
  jar=$(realpath "$1"); gecko=$(realpath "$2")
  mkdir -p "$4/mods"
  cp "$jar" "$gecko" "$4/mods/"
  cd "$4"
  if [ ! -f run.sh ]; then
    curl -fsSL --retry 3 -o instalador.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$3/neoforge-$3-installer.jar"
    java -jar instalador.jar --installServer . > instalar.log 2>&1 || { tail -40 instalar.log; echo "::error::NeoForge no se instala"; exit 1; }
  fi
  echo "eula=true" > eula.txt
  # Si no se cierra, el mod dice en qué se ha quedado parado (gametest/ClosingWatch) y lo corta a los 90 segundos.
  echo "-Dmyhunterxh.cierre=true" > user_jvm_args.txt
}

# arranca: hasta que se puede entrar. Las órdenes se le mandan con «manda»
arranca() {
  rm -f ordenes; mkfifo ordenes
  bash run.sh nogui < ordenes > servidor.log 2>&1 &
  pid=$!
  exec 3> ordenes
  if ! espera 300 'Done \('; then
    tail -60 servidor.log
    echo "::error::El .jar instalado no arranca"
    mata
    exit 1
  fi
  echo "ARRANCA: $(ultima 'Done \(' | sed 's/.*Done/Done/')"
}

vivo() { kill -0 "$pid" 2>/dev/null; }
# El que se guarda es el del guion de NeoForge; Java va dentro.
mata() { pkill -9 -P "$pid" 2>/dev/null || true; kill -9 "$pid" 2>/dev/null || true; }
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

# cierra: como haría cualquiera, con «stop», y mira que se guarde todo y que no queden errores del mod
cierra() {
  manda "stop"
  if ! espera 150 'All dimensions are saved'; then
    falla "La partida no se cierra"
    grep -a -A 45 -E 'SERVIDOR ERROR|CIERRE' servidor.log | cut -c1-900 | head -400 || true
  fi
  exec 3>&-
  for _ in $(seq 1 30); do vivo || break; sleep 1; done
  vivo && { falla "El servidor se queda abierto después de guardar"; mata; }
  # Un fallo del mod, aunque el servidor siga en pie.
  if grep -nE '/(ERROR|FATAL)\]' servidor.log | grep -iE 'myhunterxh' | head -20 | grep .; then falla "El registro del servidor trae errores del mod"; fi
  grep -E '/(ERROR|FATAL)\]' servidor.log | sort | uniq -c | sort -rn | head -10 || true
}
