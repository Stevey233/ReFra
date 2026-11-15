# Stevey's ReFra fork

ReFra is the renamed Gallery app by IacobIonut01. Branch `stevey` starts at upstream tag `5.2.2` and adds tag search. `origin` is upstream `IacobIonut01/Gallery`, cloned with `--filter=blob:none`, so the branch has no remote of its own. Upstream `main` is the unreleased 6.0.0, which moved the search code into `app/feature/search`; port the change there when moving past 5.2.x.

## Tag search

`TagIndex` reads a `tags.tsv` from each album folder and its parent folders. Each line is `relative/path<TAB>space separated tags`, with the path relative to the folder that holds `tags.tsv`. `SearchViewModel.setQuery` adds a media item with score 1 when every space-separated term is in its file name or its tags, ignoring case. A `tags.tsv` is re-read when its mtime changes.

Reading `tags.tsv` needs All Files Access. ColorOS refuses `appops set` and `pm grant` over adb, so turn it on in the phone's Settings: `adb shell am start -a android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION -d package:com.dot.gallery.staging` opens the page.

The phone's `/sdcard/DCIM/MyAlbums/2x3/tags.tsv` comes from `~/project/gallery/tools/anime-rating`.

## Build and install

```sh
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ANDROID_HOME=$HOME/Android/Sdk \
  ./gradlew :app:assembleArm64-v8aNoMLStaging
adb install app/build/outputs/apk/arm64-v8aNoML/staging/ReFra-5.2.2-52201-arm64-v8a-NoML-staging.apk
```

The staging build is package `com.dot.gallery.staging`, not debuggable and not minified, signed with this PC's `~/.android/debug.keystore` (the one line this fork adds to `app/build.gradle.kts`). It installs beside the official `com.dot.gallery`.

The native libraries need SDK CMake 3.31.6 (`sdkmanager "cmake;3.31.6"`). Without it the scripts in `scripts/native` fall back to the system CMake 4.x, which rejects libde265 and libheif. Gradle downloads NDK 29.0.14206865 itself. Measured 2026-11-15: the first build that compiled the native libraries took 3 min 18 s with a 15.1 GB memory peak, so run it as a `systemd-run --user` unit with `Nice=10`.
