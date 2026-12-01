#!/bin/bash
# SPDX-FileCopyrightText: 2026 Christoph Langner
# SPDX-License-Identifier: GPL-3.0-or-later
#
# Release commit and tag: tools/release-commit.sh X.Y.Z
#
# Writes PLANETFOSS_VERSION and PLANETFOSS_VERSION_CODE (commit count of the release commit + 140) into
# gradle.properties, commits "Release X.Y.Z" and tags vX.Y.Z. F-Droid's update check reads the code from the tag.
# The store changelogs fastlane/metadata/android/{de-DE,en-US}/changelogs/<code>.txt must exist; if they are not
# committed yet, they go into the release commit. Nothing is pushed.
#
#   tools/release-commit.sh --code    prints the versionCode the next commit will get
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

OFFSET=140
code=$(( $(git rev-list --count HEAD) + 1 + OFFSET ))
if [[ ${1:-} == --code ]]; then echo "$code"; exit 0; fi

version=${1:?usage: tools/release-commit.sh X.Y.Z | --code}
[[ $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "not a version: $version" >&2; exit 1; }
[[ $(git branch --show-current) == main ]] || { echo "release only from main" >&2; exit 1; }
git rev-parse -q --verify "refs/tags/v$version" >/dev/null && { echo "tag v$version exists" >&2; exit 1; }

changelogs=()
for lang in de-DE en-US; do
    f=fastlane/metadata/android/$lang/changelogs/$code.txt
    [[ -s $f ]] || { echo "missing $f (versionCode $code)" >&2; exit 1; }
    changelogs+=("$f")
done

# only the changelogs may be uncommitted
dirty=$(git status --porcelain | grep -vF -e "${changelogs[0]}" -e "${changelogs[1]}" || true)
[[ -z $dirty ]] || { echo "uncommitted changes:" >&2; echo "$dirty" >&2; exit 1; }

grep -q "^## \[$version\]" CHANGELOG.md || { echo "CHANGELOG.md has no heading ## [$version]" >&2; exit 1; }

sed -i -e "s/^PLANETFOSS_VERSION=.*/PLANETFOSS_VERSION=$version/" \
       -e "s/^PLANETFOSS_VERSION_CODE=.*/PLANETFOSS_VERSION_CODE=$code/" gradle.properties
grep -qx "PLANETFOSS_VERSION_CODE=$code" gradle.properties || { echo "gradle.properties lacks PLANETFOSS_VERSION_CODE" >&2; exit 1; }

git add gradle.properties "${changelogs[@]}"
git commit -q -m "Release $version"
git tag -a "v$version" -m "PlanetFOSS for Android $version"

actual=$(( $(git rev-list --count HEAD) + OFFSET ))
[[ $actual == "$code" ]] || { echo "versionCode $code expected, commit has $actual" >&2; exit 1; }
echo "v$version tagged, versionCode $code. Not pushed."
