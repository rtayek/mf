#!/bin/sh
set -eu

[ "$#" -eq 1 ] || { printf '%s\n' 'Usage: sh scripts/download-katago-model.sh destination-directory' >&2; exit 1; }
modelName=kata1-tf3-b10c512-s3203M-d5937M.bin.gz
modelSha=c04db4a503721d948bb720324f3cbdac6088cc9eb243632f020e4b6846f58995
mkdir -p "$1"
destination=$(CDPATH= cd -P "$1" && pwd)
model=$destination/$modelName
if [ ! -f "$model" ]; then
    curl --fail --location --proto '=https' --tlsv1.2 --retry 3 \
        --connect-timeout 30 --max-time 600 \
        "https://media.katagotraining.org/uploaded/networks/models/kata1/$modelName" -o "$model"
fi
actual=$(shasum -a 256 "$model")
actual=${actual%% *}
[ "$actual" = "$modelSha" ] || { printf '%s\n' "Model checksum mismatch: $model" >&2; exit 1; }
gzip -t "$model"
printf '%s\n' "$model"
