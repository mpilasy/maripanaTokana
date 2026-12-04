#!/bin/bash
# SPDX-FileCopyrightText: Orinasa Njarasoa
# SPDX-License-Identifier: AGPL-3.0-or-later
# Prints the next version name for a release.
#
#   scripts/next-version.sh          stable: YYYY.MM.DD.NN        (NN: the day's next stable number)
#   scripts/next-version.sh beta     beta:   YYYY.MM.DD.NN-betaMM (NN: the stable it leads to; MM from 00)
#   scripts/next-version.sh --self-test
#
# The date is the UTC date. A beta is a pre-release of the next stable number: 2026.12.04.04-beta00
# and -beta01 come before 2026.12.04.04. Numbers already used count wherever they were recorded,
# in a tag or in a `## [version]` heading of CHANGELOG.md, so a deleted beta's number is never
# reused. The same rule as scripts/next-version.sh in the Fijerena repo.
set -euo pipefail
cd "$(dirname "$0")/.."

used() {
    { git tag; grep -hE '^## \[v?[0-9]' CHANGELOG.md 2>/dev/null || true; } |
        sed -E 's/^## \[//; s/\].*$//; s/^v//' | sort -u
}

compute() { # $1 kind, $2 day; stdin: used versions
    local kind=$1 day=$2 list stable_max=0 beta_max=-1 base v nn mm
    list=$(cat)
    while IFS= read -r v; do
        [[ $v =~ ^${day//./\\.}\.([0-9]{2})$ ]] || continue
        nn=$((10#${BASH_REMATCH[1]}))
        ((nn > stable_max)) && stable_max=$nn
    done <<<"$list"
    base=$((stable_max + 1))
    if [[ $kind == stable ]]; then
        printf '%s.%02d\n' "$day" "$base"
        return
    fi
    while IFS= read -r v; do
        [[ $v =~ ^${day//./\\.}\.([0-9]{2})-beta([0-9]{2})$ ]] || continue
        nn=$((10#${BASH_REMATCH[1]}))
        mm=$((10#${BASH_REMATCH[2]}))
        ((nn == base && mm > beta_max)) && beta_max=$mm
    done <<<"$list"
    printf '%s.%02d-beta%02d\n' "$day" "$base" "$((beta_max + 1))"
}

self_test() {
    local fail=0
    check() { # expected kind day used...
        local want=$1 kind=$2 day=$3
        shift 3
        local got
        got=$(printf '%s\n' "$@" | compute "$kind" "$day")
        [[ $got == "$want" ]] || { echo "FAIL: $kind $day [$*] gave $got, wanted $want"; fail=1; }
    }
    check 2026.12.04.01 stable 2026.12.04
    check 2026.12.04.01-beta00 beta 2026.12.04
    check 2026.12.04.04 stable 2026.12.04 2026.12.04.01 2026.12.04.03 2026.12.04.02-beta00
    check 2026.12.04.04-beta00 beta 2026.12.04 2026.12.04.01 2026.12.04.02 2026.12.04.03
    check 2026.12.04.04-beta02 beta 2026.12.04 2026.12.04.03 2026.12.04.04-beta00 2026.12.04.04-beta01
    check 2026.12.04.05-beta00 beta 2026.12.04 2026.12.04.04 2026.12.04.04-beta01
    check 2026.12.04.10 stable 2026.12.04 2026.12.04.09 2026.12.04.02
    check 2026.12.05.01 stable 2026.12.05 2026.12.04.07 1.7.20261205010101
    check 2026.12.04.01 stable 2026.12.04 1.7.20261204015757
    return $fail
}

case "${1:-stable}" in
    --self-test) self_test && echo "next-version: OK" ;;
    stable | beta) used | compute "${1:-stable}" "$(date -u +%Y.%m.%d)" ;;
    *) echo "usage: $0 [stable|beta|--self-test]" >&2; exit 2 ;;
esac
