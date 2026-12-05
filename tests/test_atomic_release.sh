#!/usr/bin/env bash
set -euo pipefail

project_root="$(cd "$(dirname "$0")/.." && pwd -P)"
build_script="$project_root/scripts/build_release.sh"

rg -q 'signed_apk="\$build_dir/' "$build_script"
rg -q -- '--out "\$signed_apk"' "$build_script"
rg -q 'mv "\$signed_apk" "\$final_apk"' "$build_script"
! rg -q -- '--out "\$final_apk"' "$build_script"

printf '%s\n' "Atomic release-output contract passed"
