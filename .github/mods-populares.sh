#!/usr/bin/env bash
# Baja a una carpeta los mods más usados de la 1.21.1, para ver que el nuestro se lleva bien con ellos: casi todos tocan cómo se dibuja.
# Cuáles son está en mods-populares.txt: nombre en Modrinth, dirección y su sha512. Si a uno le falta la dirección, busca la última versión
# publicada y la dice (línea «FIJAR»), para dejarla escrita: así la CI no cambia sola cuando sale una nueva.
#   mods-populares.sh <carpeta mods>
set -euo pipefail
lista=$(realpath "$(dirname "$0")")/mods-populares.txt
mkdir -p "$1"
baja() { curl -fsSL --retry 3 -A "minecraft-mod-ci" "$@"; }

while read -r mod url suma; do
  [[ -z "$mod" || "$mod" == \#* ]] && continue
  if [ -z "$url" ]; then
    baja -G "https://api.modrinth.com/v2/project/$mod/version" --data-urlencode 'loaders=["neoforge"]' --data-urlencode 'game_versions=["1.21.1"]' > versiones.json
    read -r url suma < <(jq -r '[.[] | select(.version_type == "release")][0] // .[0] | (.files | map(select(.primary))[0]) // .files[0] | "\(.url) \(.hashes.sha512)"' versiones.json)
    rm versiones.json
    echo "FIJAR $mod $url $suma"
  fi
  archivo="$1/$mod.jar"
  baja -o "$archivo" "$url"
  echo "$suma  $archivo" | sha512sum -c --quiet - || { echo "::error::$mod no es el que se esperaba"; exit 1; }
  echo "MOD $mod: $(basename "$url")"
done < "$lista"
