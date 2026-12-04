#!/usr/bin/env bash
# SPDX-FileCopyrightText: Orinasa Njarasoa
# SPDX-License-Identifier: AGPL-3.0-or-later
set -euo pipefail

# Automated F-Droid Release Script for maripànaTokana
# Usage: ./scripts/release_fdroid.sh VERSION_NAME [VERSION_CODE]
# Get VERSION_NAME first with scripts/next-version.sh (stable) or scripts/next-version.sh beta,
# and write its CHANGELOG.md entry. VERSION_CODE is the current versionCode + 1 when not given.
# Example: V=$(scripts/next-version.sh); (write the CHANGELOG entry); ./scripts/release_fdroid.sh "$V"

if [ $# -lt 1 ]; then
    echo "Usage: $0 VERSION_NAME [VERSION_CODE]; get the version with scripts/next-version.sh" >&2
    exit 2
fi
NEW_VERSION="$1"
if [[ ! $NEW_VERSION =~ ^[0-9]{4}\.[0-9]{2}\.[0-9]{2}\.[0-9]{2}(-beta[0-9]{2})?$ ]]; then
    echo "Error: ${NEW_VERSION} is not YYYY.MM.DD.NN or YYYY.MM.DD.NN-betaMM" >&2
    exit 1
fi
if [ $# -ge 2 ]; then
    NEW_CODE="$2"
else
    CURRENT_CODE=$(grep -E 'versionCode\s*=\s*[0-9]+' app/build.gradle.kts | sed -E 's/[^0-9]*([0-9]+).*/\1/')
    NEW_CODE=$((CURRENT_CODE + 1))
fi

echo "=========================================="
echo " Preparing F-Droid Release v${NEW_VERSION} (code ${NEW_CODE})"
echo "=========================================="

# 1. Update version strings
echo "1. Updating version in build configs & web..."
sed -i -E "s/versionCode = [0-9]+/versionCode = ${NEW_CODE}/" app/build.gradle.kts
sed -i -E "s/versionName = \"[^\"]+\"/versionName = \"${NEW_VERSION}\"/" app/build.gradle.kts
sed -i -E "s/\"version\": \"[^\"]+\"/\"version\": \"${NEW_VERSION}\"/" web/package.json
sed -i -E "s/<span class=\"version\">v[^<]+<\/span>/<span class=\"version\">v${NEW_VERSION}<\/span>/" web/src/lib/components/Footer.svelte

(cd web && npm install --package-lock-only)

# 2. Write the F-Droid changelog files (the same text in all 8 locales).
# Not for a beta: F-Droid never builds it, and CHANGELOG.md lists only stable versions.
if [[ $NEW_VERSION != *-beta* ]]; then
    LOCALES=("ar" "en-US" "es" "fr" "hi" "mg" "ne" "zh-CN")
    for loc in "${LOCALES[@]}"; do
        printf 'Version %s\nSee changelog at https://github.com/mpilasy/maripanaTokana/blob/main/CHANGELOG.md\n' "${NEW_VERSION}" \
            > "fastlane/metadata/android/${loc}/changelogs/${NEW_CODE}.txt"
    done
fi

# 3. Verify version sync and release notes
python3 scripts/check_version_sync.py

# 4. Commit version bump & feature changes
echo "2. Committing version bump & pending changes..."
git add -A
git commit -m "chore(release): v${NEW_VERSION}"

BUMP_COMMIT=$(git rev-parse HEAD)
echo "Bump commit: ${BUMP_COMMIT}"

# 5. Tag release on the bump commit (CRITICAL: tag must point to bump commit WITHOUT [skip ci])
echo "3. Tagging v${NEW_VERSION}..."
git tag -a "v${NEW_VERSION}" "${BUMP_COMMIT}" -m "Release v${NEW_VERSION}"

# 6 and 7. Update the F-Droid metadata YAML and commit it with [skip ci].
# Not for a beta: F-Droid builds only stable versions (its tag pattern skips -betaMM).
if [[ $NEW_VERSION == *-beta* ]]; then
    echo "4. Beta: the F-Droid metadata stays as it is."
else
    echo "4. Updating F-Droid metadata YAML..."
    python3 scripts/update_metadata.py "${NEW_VERSION}" "${NEW_CODE}" "${BUMP_COMMIT}" metadata/orinasa.njarasoa.maripanatokana.yml

    # Verify Binaries trailing space
    grep -P '^Binaries: $' metadata/orinasa.njarasoa.maripanatokana.yml >/dev/null || {
        echo "Error: Binaries line in metadata YAML is missing trailing space!" >&2
        exit 1
    }

    echo "5. Committing metadata update..."
    git add metadata/orinasa.njarasoa.maripanatokana.yml
    git commit -m "chore(fdroid): update metadata for v${NEW_VERSION} [skip ci]"
fi

# 8. Push main and tag
echo "6. Pushing main and tag v${NEW_VERSION} to origin..."
git push origin main
git push origin "v${NEW_VERSION}"

echo "=========================================="
echo " Release v${NEW_VERSION} successfully pushed!"
echo " CI workflow 'F-Droid Build' will run on tag v${NEW_VERSION}."
echo " Build takes ~10 minutes. Do NOT poll repeatedly."
echo "=========================================="
