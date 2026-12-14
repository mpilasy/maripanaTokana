# F-Droid

maripànaTokana is on F-Droid as [`orinasa.njarasoa.maripanatokana`](https://f-droid.org/packages/orinasa.njarasoa.maripanatokana/). This document covers the F-Droid build rules, metadata, and what happens on F-Droid after a release tag. For the release steps, version names and GitHub Actions workflow, see [RELEASES.md](./RELEASES.md).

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
| `app/src/main/res/values*/strings.xml` | Commit the generated XML files after editing `shared/i18n/locales/*.json`. Gradle does not run the i18n generator, and F-Droid builds from the committed files. |

F-Droid builds the `fdroid` flavor (`./gradlew assembleFdroidRelease`), which has no Play Services (see [DESIGN.md](./DESIGN.md#15-build-flavors-android)). The metadata needs no `prebuild` steps; do not use `sed` steps in it.

### Reproducible Builds

F-Droid builds the tag and compares its APK with ours, without the signature. Then it publishes our signed APK. So:

- `COMMIT_TIME` (the commit time of `HEAD` in UTC) and `GIT_HASH` (the first 7 characters of the hash of `HEAD`) are the same for each build of a commit. Because the APK holds the hash, a rewritten commit does not give the same APK.
- `isCrunchPngs = false` in release builds.
- The versions are fixed in `gradle/libs.versions.toml`.
- All release APKs use the same key. The metadata has its SHA-256 fingerprint in `AllowedAPKSigningKeys`. The release workflow gets the key from the GitHub secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. A local release build is signed only when `keystore.properties` exists or `KEYSTORE_FILE` is set.

`scripts/test_fdroid_build.sh` checks the build locally: no Google classes, the metadata, the fastlane files, and two builds that are the same.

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

To change a field that is not a build entry, change it here first. Then open a merge request from the fork `mpilasy/fdroiddata` with only that field. A merge request that also changes build entries fails its `checkupdates` job after each new tag.

### Fastlane Files

`fastlane/metadata/android/` has 8 locales: ar, en-US, es, fr, hi, mg, ne and zh-CN. Each has:

- `title.txt` (at most 50 characters), `short_description.txt` (at most 80) and `full_description.txt`.
- `changelogs/{versionCode}.txt` for each stable release (see [RELEASES.md](./RELEASES.md)).
- `images/phoneScreenshots/1.png` to `6.png`.

Only en-US has `images/icon.png` (512×512) and `images/tvScreenshots/1.png` to `3.png`, which F-Droid also shows for the other locales. Screenshots reach F-Droid with the next release tag. See [SCREENSHOTS.md](./SCREENSHOTS.md).

## After the Tag

F-Droid's bot runs once a day, at about 05:00 UTC. It finds the newest stable tag, and opens and merges a `bot: Update maripànaTokana to {versionCode}` merge request in `fdroid/fdroiddata`. It adds only the newest tag, so F-Droid skips a version when two tags come between two runs. Check it with:

```
curl -s "https://gitlab.com/api/v4/projects/fdroid%2Ffdroiddata/merge_requests?search=Tokana&in=title&per_page=5&order_by=updated_at"
curl -s https://f-droid.org/api/v1/packages/orinasa.njarasoa.maripanatokana
```

Then F-Droid builds the version in its next build cycle, and signs and publishes the cycle. A cycle takes some days, and the next one starts only when it ends. A version is usually live 3 to 4 days after the tag, and can take a week if it misses a cycle. The build status is at `https://f-droid.org/repo/status/running.json`. Obtainium users get each release from GitHub at once.

## GitLab Failures (`fdroid/fdroiddata`)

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

## References

- [Build Metadata Reference](https://f-droid.org/docs/Build_Metadata_Reference/)
- [Reproducible Builds](https://f-droid.org/en/docs/Reproducible_Builds/)
- [Descriptions, Graphics and Screenshots](https://f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots/)
