# F-Droid and Releases

maripànaTokana is on F-Droid as [`orinasa.njarasoa.maripanatokana`](https://f-droid.org/packages/orinasa.njarasoa.maripanatokana/). This document gives the build rules that F-Droid needs, the metadata, and the release process.

## Build Rules

F-Droid's build server has OpenJDK 21 and does not let a build download a JDK or a Gradle plugin that it does not trust. Keep these settings. The error that each one prevents is in brackets.

| File | Rule |
|---|---|
| `app/build.gradle.kts` | Keep `kotlin { jvmToolchain(21) }` ("Cannot find a Java installation matching: {languageVersion=21, vendor=JetBrains}"). |
| `app/build.gradle.kts` | Do not add `id("org.jetbrains.kotlin.android")`. AGP 9 and the Compose plugin already register the `kotlin` extension ("Cannot add extension with name 'kotlin'"). The root `build.gradle.kts` declares it with `apply false`, which is correct. |
| `app/build.gradle.kts` | Keep `dependenciesInfo { includeInApk = false; includeInBundle = false }`. F-Droid's scanner rejects the "Dependency metadata" signing block (`check apk` fails). `gradle.properties` has the same two settings; keep them too. |
| `settings.gradle.kts` | No `plugins {}` block, and no foojay or other toolchain download plugin. `fdroid-suss` blocks it (`check source code` fails). |
| `gradle.properties` | Keep `org.gradle.java.installations.auto-provisioning=disabled`. F-Droid blocks JDK downloads. `org.gradle.parallel` and `org.gradle.caching` are on; they do not change the APK. |
| `gradle/gradle-daemon-jvm.properties` | Only `toolchainVersion=21`, with no `toolchainVendor` or `toolchainUrl` line, or Gradle does not start. `./gradlew updateDaemonJvm` can add these lines; remove them. |
| `app/proguard-rules.pro` | Keep the R8 keep rules for Room and WorkManager (`NoSuchMethodException: WorkDatabase_Impl.<init>` crash at startup), for the location classes of the F-Droid flavor, and for the `@Serializable` classes in `data.remote` (the API responses do not parse) and in `widget` (the widget cache). |

The metadata needs no `prebuild` steps. Do not use `sed` steps in it.

### Reproducible Builds

F-Droid builds the tag and compares its APK with ours, without the signature. Then it publishes our signed APK. So:

- `COMMIT_TIME` (the commit time of `HEAD` in UTC) and `GIT_HASH` (the first 7 characters of the hash of `HEAD`) are the same for each build of a commit. Because the APK holds the hash, a rewritten commit does not give the same APK.
- `isCrunchPngs = false` in release builds.
- The versions are fixed in `gradle/libs.versions.toml`.
- All release APKs use the same key. The metadata has its SHA-256 fingerprint in `AllowedAPKSigningKeys`. The release workflow gets the key from the GitHub secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. A local release build is signed only when `keystore.properties` exists or `KEYSTORE_FILE` is set.

`scripts/test_fdroid_build.sh` checks the build locally: no Google classes, the metadata, the fastlane files, and two builds that are the same.

### Build Flavors

The table is in [DESIGN.md](./DESIGN.md#15-build-flavors-android). F-Droid builds the `fdroid` flavor (`./gradlew assembleFdroidRelease`), which has no Play Services. The `standard` flavor is only on the GitHub releases, for Obtainium. The app is not on Google Play.

The location providers differ:

- `PlayServicesLocationProvider` (standard): the fused provider with balanced power accuracy, 10 s timeout for a fresh fix.
- `NativeLocationProvider` (fdroid): `LocationManager`. The last location is the newer of the GPS and network fixes, if it is less than 24 hours old. A fresh fix is the first one from the GPS, network or passive provider, with a 30 s timeout. After a timeout, it uses a fix that is less than 24 hours old.

## Metadata

### `metadata/orinasa.njarasoa.maripanatokana.yml`

This is a local copy of the file in `fdroid/fdroiddata`. The two are the same, but the local copy keeps only the build entry of the newest version. It has:

- The app fields: license, `Weather` category, author, URLs (with `WebSite` and `Changelog`), and the `TetheredNet` anti-feature text in en-US and mg-MG.
- The build entry: `subdir: app`, gradle flavor `fdroid`.
- `AutoUpdateMode: Version` and `UpdateCheckMode: Tags ^v[0-9.]+$`. The pattern makes F-Droid skip the beta tags.
- `Binaries:`, the URL of `maripanaTokana-v%v.apk` (the F-Droid flavor) on the GitHub release.
- `AllowedAPKSigningKeys`.

Do not edit the build entry by hand: the release script updates it, and the release workflow updates it if `main` does not have it yet.

**The `Binaries:` line must end with a space**, with the URL on the next line, indented two spaces:

```
Binaries: 
  https://github.com/mpilasy/maripanaTokana/releases/download/v%v/maripanaTokana-v%v.apk
```

Without the space, the GitLab `fdroid rewritemeta` job fails. The release workflow checks it with `grep -P '^Binaries: $'`.

The release workflow runs `fdroid rewritemeta` to find real errors, but it does not keep its output. A local `fdroid rewritemeta` changed this file into a form that the GitLab job then rejected (the `Binaries:` line, and the line wrap of the mg-MG text). Only the changes of `scripts/update_metadata.py` go into the file.

To change a field that is not a build entry, change it here first. Then open a merge request from the fork `mpilasy/fdroiddata` with only that field. A merge request that also changes build entries fails its `checkupdates` job after each new tag. Do not use the old fork branch `add-maripanatokana`.

### Fastlane Files

`fastlane/metadata/android/` has 8 locales: ar, en-US, es, fr, hi, mg, ne and zh-CN. Each has:

- `title.txt` (at most 50 characters), `short_description.txt` (at most 80) and `full_description.txt`.
- `changelogs/{versionCode}.txt` for each stable release (see the release steps).
- `images/phoneScreenshots/1.png` to `6.png`.

Only en-US has `images/icon.png` (512×512) and `images/tvScreenshots/1.png` to `3.png`, which F-Droid also shows for the other locales. Screenshots reach F-Droid with the next release tag. See [SCREENSHOTS.md](./SCREENSHOTS.md).

## Releases

### Version Names

A stable version is `YYYY.MM.DD.NN`: the UTC date, then the day's next number from 01, for example `2026.12.04.03`. A beta is a pre-release of the next stable number: `YYYY.MM.DD.NN-betaMM` from `-beta00`, for example `2026.12.04.04-beta00`, then `2026.12.04.04`. The tag is `v` and the version name. `versionCode` adds 1 for each release, betas included.

`scripts/next-version.sh` (or `scripts/next-version.sh beta`) prints the next version. It counts the numbers in the tags and in the `CHANGELOG.md` headings, so get the version before you write its `CHANGELOG.md` heading.

### Steps

1. Audit the dependencies: `gradle/libs.versions.toml`, and `npm outdated` and `npm audit` in `web/`. Apply small updates.
2. Get the version: `V=$(scripts/next-version.sh)`.
3. For a stable version, add an entry at the top of `CHANGELOG.md`, with all the changes since the previous stable version (betas included). Write it for users who are not technical: what they can see or do, and on which platform (phone, TV, web). Add a short "Technical" list only when needed. Do not change older entries.
4. Run `./scripts/release_fdroid.sh "$V" [VERSION_CODE]`. Without `VERSION_CODE`, the code adds 1.

The script:

1. Stops if the version is not `YYYY.MM.DD.NN` or `YYYY.MM.DD.NN-betaMM`.
2. Sets the version in `app/build.gradle.kts`, `web/package.json`, `web/package-lock.json` and `web/src/lib/components/Footer.svelte`.
3. For a stable version, writes `changelogs/{versionCode}.txt` in all 8 locales, with these two lines:
   ```
   Version 2026.12.04.03
   See changelog at https://github.com/mpilasy/maripanaTokana/blob/main/CHANGELOG.md
   ```
   The F-Droid client does not show the version near "What's new", so the first line gives it.
4. Runs `python3 scripts/check_version_sync.py`. It fails when the version strings differ, or when a stable version has no `CHANGELOG.md` entry or no changelog file.
5. Commits as `chore(release): v$V` and tags `v$V` on that commit.
6. For a stable version, updates the metadata with `scripts/update_metadata.py` and commits it with `[skip ci]`.
7. Pushes `main` and the tag.

F-Droid reads the changelog files from the tagged commit. A change to the notes after the tag goes into the next version.

### Betas

F-Droid builds only stable versions, because of its tag pattern. Without the pattern, it would pick a beta, which has the highest `versionCode`.

A beta has no `CHANGELOG.md` entry and no fastlane changelog files. Its GitHub release is a pre-release that is not the latest release, so Obtainium (with its default settings) and the GitHub "Latest" link stay on the stable version. The release gets a fixed note from `scripts/release_notes.py`. The script and the workflow do not change the F-Droid metadata for a beta.

A beta goes to the phone, the TVs and the web only when the maintainer asks for it.

### Release Workflow

The tag push starts `.github/workflows/fdroid-build.yml`. It takes about 10 minutes and has four jobs:

1. `build`: stops if `CHANGELOG.md` has no entry for a stable tag (`scripts/release_notes.py`), then builds both flavors.
2. `fdroid`: at the same time, does F-Droid's build of the tag (`scripts/fdroid_check.sh --build-only`).
3. `scan`: scans both APKs on VirusTotal.
4. `release`: compares our F-Droid APK with F-Droid's build (`scripts/fdroid_compare.py`). For a stable tag, it updates the metadata on the newest `main` and pushes a `chore(fdroid): update metadata for v$V [skip ci]` commit if the file changed (up to three tries). Then it makes the GitHub release, with the `CHANGELOG.md` entry and two APKs: `maripanaTokana-v$V.apk` (F-Droid flavor) and `maripanaTokana-standard-v$V.apk`.

The release script already pushes the metadata commit, so the workflow usually has nothing to push. If it pushes a commit, pull it before the next change. A manual run (`workflow_dispatch`) does the same jobs on `main`, without the metadata update and the release. Each push to `main` also starts `ci.yml` (i18n parity, Android unit tests and lint, web check, tests and build) and `version-sync-check.yml`.

Do not push more than 3 tags at the same time: GitHub then starts no workflow.

### F-Droid After the Tag

F-Droid's bot runs once a day, at about 05:00 UTC. It finds the newest stable tag, and opens and merges a `bot: Update maripànaTokana to {versionCode}` merge request in `fdroid/fdroiddata`. It adds only the newest tag, so F-Droid skips a version when two tags come between two runs. Check it with:

```
curl -s "https://gitlab.com/api/v4/projects/fdroid%2Ffdroiddata/merge_requests?search=Tokana&in=title&per_page=5&order_by=updated_at"
curl -s https://f-droid.org/api/v1/packages/orinasa.njarasoa.maripanatokana
```

Then F-Droid builds the version in its next build cycle, and signs and publishes the cycle. A cycle takes some days, and the next one starts only when it ends. A version is usually live 3 to 4 days after the tag, and can take a week if it misses a cycle. The build status is at `https://f-droid.org/repo/status/running.json`. Obtainium users get each release from GitHub at once.

## When a Build Fails

GitHub Actions or a local build:

1. `jvmToolchain(21)` is missing: JetBrains JDK error.
2. `kotlin.android` is applied in `app/build.gradle.kts`: extension conflict.
3. `gradle-daemon-jvm.properties` has `toolchainVendor`: Gradle does not start.
4. An R8 keep rule is missing: crash at startup, or the API responses do not parse.
5. `Binaries:` has no space at the end.

A GitLab job in `fdroid/fdroiddata`:

- `fdroid build`: a Gradle error; read the log. A 404 on the `Binaries` URL means that the GitHub release is not there yet. Wait for the workflow, then run the job again.
- `checkupdates`: a tag is newer than `CurrentVersion`. Let the bot add it, then rebase the merge request.
- `check apk`: the `dependenciesInfo` block is missing, or a Google Play library is in the APK.
- `check source code`: `fdroid-suss` found a blocked library or plugin.
- `fdroid lint` or `schema validation`: a YAML error or a missing field.
- `fdroid rewritemeta`: the file is not in the canonical format, usually the `Binaries:` line. The job saves the file that it expects as an artifact (`tmp/orinasa.njarasoa.maripanatokana.yml`). Compare it with yours:
  ```
  GET https://gitlab.com/api/v4/projects/mpilasy%2Ffdroiddata/pipelines/<id>/jobs
  GET https://gitlab.com/api/v4/projects/mpilasy%2Ffdroiddata/jobs/<job_id>/artifacts
  ```

## Translations

After a change to `shared/i18n/locales/*.json`, run `node shared/i18n/generate-android-strings.js` and `node scripts/check_i18n_parity.js`. Commit the JSON files and the generated `app/src/main/res/values*/strings.xml` files: Gradle does not run the generator, and F-Droid builds from the committed files.

## References

- [Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/)
- [Reproducible Builds](https://f-droid.org/en/docs/Reproducible_Builds/)
- [Descriptions, Graphics and Screenshots](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/)
