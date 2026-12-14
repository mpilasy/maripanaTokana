# Releases

This document describes the version scheme, release steps, beta pre-releases and GitHub Actions release workflow for maripànaTokana. For F-Droid build rules, metadata and publishing after the tag, see [FDROID.md](./FDROID.md).

## Version Names

A stable version is `YYYY.MM.DD.NN`: the UTC date, then the day's next number from 01, for example `2026.12.04.03`. A beta is a pre-release of the next stable number: `YYYY.MM.DD.NN-betaMM` from `-beta00`, for example `2026.12.04.04-beta00`, then `2026.12.04.04`. The tag is `v` and the version name. `versionCode` adds 1 for each release, betas included.

`scripts/next-version.sh` (or `scripts/next-version.sh beta`) prints the next version. It counts the numbers in the tags and in the `CHANGELOG.md` headings, so get the version before you write its `CHANGELOG.md` heading.

## Steps

1. Audit the dependencies: `gradle/libs.versions.toml`, and `npm outdated` and `npm audit` in `web/`. Apply small updates.
2. Get the version: `V=$(scripts/next-version.sh)`.
3. For a stable version, add an entry at the top of `CHANGELOG.md`, with all the changes since the previous stable version (betas included). Write it for users who are not technical: what they can see or do, and on which platform (phone, TV, web). Add a short "Technical" list only when needed. Do not change older entries.
4. Run `./scripts/release_fdroid.sh "$V" [VERSION_CODE]`. Without `VERSION_CODE`, the code adds 1.

The script:

1. Stops if the version is not `YYYY.MM.DD.NN` or `YYYY.MM.DD.NN-betaMM`.
2. Sets the version in `app/build.gradle.kts`, `web/package.json`, `web/package-lock.json` and `web/src/lib/components/Footer.svelte`.
3. For a stable version, writes `fastlane/metadata/android/*/changelogs/{versionCode}.txt` in all 8 locales, with these two lines:
   ```
   Version 2026.12.04.03
   See changelog at https://github.com/mpilasy/maripanaTokana/blob/main/CHANGELOG.md
   ```
   The F-Droid client does not show the version near "What's new", so the first line gives it.
4. Runs `python3 scripts/check_version_sync.py`. It fails when the version strings differ, or when a stable version has no `CHANGELOG.md` entry or no changelog file.
5. Commits as `chore(release): v$V` and tags `v$V` on that commit.
6. For a stable version, updates the F-Droid metadata with `scripts/update_metadata.py` and commits it with `[skip ci]`.
7. Pushes `main` and the tag.

F-Droid reads the changelog files from the tagged commit. A change to the notes after the tag goes into the next version.

## Betas

F-Droid builds only stable versions, because of its tag pattern (`^v[0-9.]+$`). Without the pattern, it would pick a beta, which has the highest `versionCode`.

A beta has no `CHANGELOG.md` entry and no fastlane changelog files. Its GitHub release is a pre-release that is not the latest release, so Obtainium (with its default settings) and the GitHub "Latest" link stay on the stable version. The release gets a fixed note from `scripts/release_notes.py`. The script and the workflow do not change the F-Droid metadata for a beta.

## Release Workflow

The tag push starts `.github/workflows/fdroid-build.yml`. It takes about 10 minutes and has four jobs:

1. `build`: stops if `CHANGELOG.md` has no entry for a stable tag (`scripts/release_notes.py`), then builds both Android flavors.
2. `fdroid`: at the same time, does F-Droid's build of the tag (`scripts/fdroid_check.sh --build-only`).
3. `scan`: scans both APKs on VirusTotal.
4. `release`: compares our F-Droid APK with F-Droid's build (`scripts/fdroid_compare.py`). For a stable tag, it updates the metadata on the newest `main` and pushes a `chore(fdroid): update metadata for v$V [skip ci]` commit if the file changed (up to three tries). Then it makes the GitHub release, with the `CHANGELOG.md` entry and two APKs: `maripanaTokana-v$V.apk` (F-Droid flavor) and `maripanaTokana-standard-v$V.apk`.

The release script already pushes the metadata commit, so the workflow usually has nothing to push. If it pushes a commit, pull it before the next change. A manual run (`workflow_dispatch`) does the same jobs on `main`, without the metadata update and the release. Each push to `main` also starts `ci.yml` (i18n parity, Android unit tests and lint, web check, tests and build) and `version-sync-check.yml`.

Do not push more than 3 tags at the same time: GitHub then starts no workflow.
