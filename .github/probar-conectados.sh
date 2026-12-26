#!/usr/bin/env bash
# Dos personas en un servidor con el .jar instalado: dos clientes de verdad, cada uno en su programa, que entran por la red.
# En una partida de un jugador Minecraft no escribe los mensajes, así que lo que solo falla en red no se ve en las demás pruebas.
# Qué hacen y qué se mira está en com.myhunterxh.client.dev.ConnectedCheck.
#   probar-conectados.sh <el .jar> <el .jar de GeckoLib> <versión de NeoForge> <carpeta vacía>
set -euo pipefail
aqui=$(realpath "$(dirname "$0")")
source "$aqui/servidor.sh"
raiz=$(realpath "$aqui/..")

instala "$@"
printf 'online-mode=false\nmax-tick-time=-1\nlevel-type=minecraft\\:flat\nlevel-seed=287\nview-distance=5\nsimulation-distance=5\nspawn-protection=0\n' > server.properties
arranca
for orden in "gamerule doMobSpawning false" "gamerule doDaylightCycle false" "time set 4000"; do manda "$orden"; sleep 1; done

# cliente <guion que deja Gradle> <registro>
cliente() {
  LIBGL_ALWAYS_SOFTWARE=1 GALLIUM_DRIVER=llvmpipe timeout 1100 xvfb-run -a -s "-screen 0 1280x720x24" bash "$1" > "$2" 2>&1 || true
}
uno=$(ls "$raiz"/build/moddev/*lient*heck*.sh | grep -vi otra | head -1)
dos=$(ls "$raiz"/build/moddev/*lient*heck*tra*.sh | head -1)
cliente "$uno" "$PWD/uno.log" & a=$!
sleep 5 # los dos a la vez no caben al arrancar
cliente "$dos" "$PWD/dos.log" & b=$!
# Los permisos, cuando ya ha entrado: antes, el servidor pregunta a Mojang por el nombre y se los da a la cuenta que haya con él.
espera 600 'Prueba joined the game' || falla "La primera persona no llega a entrar"
manda "op Prueba"
wait "$a"
sleep 2
cierra
wait "$b"

grep -a -h -o 'CLIENTE_JPG:.*' uno.log dos.log || true
grep -a -h -E 'CLIENTE (OK|ERROR|con)|RED en|VIAJE en red|VUELTA:' uno.log dos.log || true
grep -a -q 'CLIENTE OK' uno.log || falla "La primera persona no termina bien"
grep -a -q 'CLIENTE OK' dos.log || falla "La segunda persona no termina bien"
if grep -a -h -q 'CLIENTE ERROR' uno.log dos.log; then falla "Algo no va en red. Busca «CLIENTE ERROR» en el registro de este paso."; fi
if [ "$fallos" -gt 0 ]; then
  for f in uno.log dos.log; do echo "== $f"; grep -a -v CLIENTE_JPG "$f" | tail -120; done
  echo "== servidor.log"; tail -60 servidor.log
  exit 1
fi
echo "RED OK"
