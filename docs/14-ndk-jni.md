# Chapter 12: NDK / JNI

This chapter covers native Android development in this app: what the NDK and JNI are, why native
code is used and when it is not worth it, how the build wires it up, what `native-lib.c` does
function by function, the Kotlin bridge `NativeScore`, the Native lab screen, why the JVM unit
tests cannot exercise the real `.so` and how it is tested instead, and how to verify the `.so`
files ended up in the APK. Toolchain versions in this repo: NDK 27.0.12077973 and CMake 3.22.1
(`app/build.gradle.kts:12, 30`), app compiled for `minSdk 24`, `compileSdk 35` / `targetSdk 35`
(`app/build.gradle.kts:11-17`).

## 1. What the NDK and JNI are, and why native code is used

- **The NDK (Native Development Kit)** is the toolchain that compiles C/C++ code for Android: the
  compiler, the `liblog` and `libm` libraries, and the JNI headers (`<jni.h>`,
  `<android/log.h>`). The NDK version this app builds with is set in
  `app/build.gradle.kts:12` (`ndkVersion = "27.0.12077973"`).
- **JNI (Java Native Interface)** is the calling convention between Java/Kotlin and native code:
  a C function whose name encodes the Java method it implements, called through a pointer that the
  JVM provides (`JNIEnv`).
- **Why native code at all?** The app uses it for the Native lab benchmark and for the small
  score/statistics computations the lab compares against Kotlin: the scaled section score
  (`scaleSection`) and the mean/standard deviation of a set of values (`meanAndStdDev`). For a
  practice app these are the "real" computations a teacher can compare with a C implementation,
  which is the pedagogical point of the lab: timing C versus Kotlin on 100,000 iterations
  (`NativeLabFragment.ITERATIONS`, `app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabFragment.kt:157-159`).
  In production this pattern is used when a computation is hot enough (heavy loops over big data
  sets, image processing, cryptographic kernels) that the speed of native code matters.
- **When it is not worth it:** most Android work is not CPU-bound on a hot path. Serial code, UI
  rendering, networking and database access gain little from C, and C costs portability
  (three ABIs to build and test), harder debugging, and security review burden. A good rule: reach
  for the NDK only when a profile shows the bottleneck inside a loop, and keep everything else in
  Kotlin/Java.

## 2. Setup: externalNativeBuild, abiFilters, CMakeLists.txt

### 2.1 Version and ABI filters

The app is built with three ABIs — `arm64-v8a`, `armeabi-v7a`, `x86_64` — declared in
`app/build.gradle.kts:22-24`:

```kotlin
// Source: app/build.gradle.kts:22-24
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
```

So on a phone, Android loads the `.so` matching the device ABI (see `System.loadLibrary` below);
on the x86_64 emulator the `x86_64` library is used.

### 2.2 externalNativeBuild — where the native library is built from

`app/build.gradle.kts:27-32` points the Android Gradle plugin at the CMake project:

```kotlin
// Source: app/build.gradle.kts:27-32
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
```

`path` is the CMake project file; `version` pins the CMake toolchain version (3.22.1), matching the
CMake installed in this toolchain. `assembleDebug` runs this build and produces the
`libronansat-native.so` files (see section 8 for how to verify).

### 2.3 CMakeLists.txt — line by line

```cmake
# Source: app/src/main/cpp/CMakeLists.txt:1-18
cmake_minimum_required(VERSION 3.22.1)

project(RonanSatNative)

add_library(
        ronansat-native
        SHARED
        native-lib.c
)

find_library(log-lib log)
find_library(m-lib m)

target_link_libraries(
        ronansat-native
        ${log-lib}
        ${m-lib}
)
```

Reading it line by line:

- `cmake_minimum_required(VERSION 3.22.1)` (line 1): the project needs CMake 3.22.1 or newer.
- `project(RonanSatNative)` (line 3): names the CMake project `RonanSatNative`.
- `add_library(ronansat-native SHARED native-lib.c)` (lines 5-9): builds a shared library named
  `ronansat-native` (CMake turns it into `libronansat-native.so`) from the single source file
  `app/src/main/cpp/native-lib.c`. The name matters: `NativeScore` calls
  `System.loadLibrary("ronansat-native")`.
- `find_library(log-lib log)` (line 11): locates Android's `liblog.so` (the log library used by
  `__android_log_print`).
- `find_library(m-lib m)` (line 12): locates the C math library `libm.so`.
- `target_link_libraries(ronansat-native ${log-lib} ${m-lib})` (lines 14-17): links the native
  library against both — `libm` for `sqrt`, `liblog` for the logging used in
  `native-lib.c:7` (`LOGI`).

## 3. native-lib.c — function by function

### 3.1 Includes and logging macro

```c
// Source: app/src/main/cpp/native-lib.c:1-7
#include <jni.h>
#include <android/log.h>
#include <math.h>
#include <stdio.h>

#define LOG_TAG "RonanSAT-Native"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
```

`<jni.h>` declares the JNI types (`JNIEnv`, `jstring`, `jintArray`, ...) and the `JNIEXPORT` /
`JNICALL` macros. `<android/log.h>` declares `__android_log_print` for writing to Logcat;
`LOG_TAG` is the tag that shows up in Logcat, and `LOGI` is a convenience macro that logs at Info
level. `<math.h>` gives `floor` and `sqrt`; `<stdio.h>` gives `snprintf`.

### 3.2 `abi_name()` — the ABI this .so was compiled for

```c
// Source: app/src/main/cpp/native-lib.c:12-24
static const char *abi_name(void) {
#if defined(__aarch64__)
    return "arm64-v8a";
#elif defined(__arm__)
    return "armeabi-v7a";
#elif defined(__x86_64__)
    return "x86_64";
#elif defined(__i386__)
    return "x86";
#else
    return "unknown";
#endif
}
```

This uses the C preprocessor: the compiler defines `__aarch64__` on 64-bit ARM, `__arm__` on 32-bit
ARM, `__x86_64__` on x86-64, and `__i386__` on x86-32. Each maps to the ABI string that
`abiFilters` uses. Because the function is called at runtime, the `.so` can be built once per ABI
and report which one it is — the same ABI set is served by the `arm64-v8a` / `armeabi-v7a` /
`x86_64` builds.

### 3.3 `Java_com_ronansat_mobile_nativelib_NativeScore_helloFromC` — the greeting

```c
// Source: app/src/main/cpp/native-lib.c:29-35
JNIEXPORT jstring JNICALL
Java_com_ronansat_mobile_nativelib_NativeScore_helloFromC(JNIEnv *env, jclass clazz) {
    char message[128];
    snprintf(message, sizeof(message), "Hello from C on %s", abi_name());
    LOGI("helloFromC: %s", message);
    return (*env)->NewStringUTF(env, message);
}
```

Reading it:

- The name is the JNI naming convention: `Java_` + the fully qualified Java method name with dots
  replaced by underscores. The method is `NativeScore.helloFromC` in package
  `com.ronansat.mobile.nativelib`, so the native symbol is
  `Java_com_ronansat_mobile_nativelib_NativeScore_helloFromC`. JNI finds the implementation by this
  name, which is why Kotlin can declare `external fun helloFromC()` and it resolves to this C
  function.
- The signature `(JNIEnv *env, jclass clazz)` is what JNI passes for a static native method:
  `env` is a pointer to the JNI interface table (the API the native side uses to talk back to the
  Java world), and `clazz` is the `jclass` of the native method's class.
- `jstring` is the JNI type for a Java `String`. Inside the function we build a C string
  ("Hello from C on arm64-v8a") and convert it to a Java string with
  `(*env)->NewStringUTF(env, message)` — the `->` follows the `env` pointer into the JNI function
  table; `NewStringUTF` is the table entry that creates a `jstring` from a C UTF-8 string.
- `snprintf` writes into a local buffer; `LOGI` writes the message to Logcat under the
  `RonanSAT-Native` tag.

### 3.4 `Java_com_ronansat_mobile_nativelib_NativeScore_scaleSection` — the 200–800 scaled score

```c
// Source: app/src/main/cpp/native-lib.c:41-52
JNIEXPORT jint JNICALL
Java_com_ronansat_mobile_nativelib_NativeScore_scaleSection(JNIEnv *env, jclass clazz,
                                                            jint correct, jint total) {
    if (total <= 0) {
        return 200;
    }
    double fraction = (double) correct / (double) total;
    double steps = floor(60.0 * fraction + 0.5);
    jint score = 200 + (jint) (steps * 10.0);
    LOGI("scaleSection(%d, %d) = %d", correct, total, score);
    return score;
}
```

- Signature for a static method with two parameters: `(JNIEnv *env, jclass clazz, jint correct,
  jint total)` — after the two implicit parameters, every Kotlin `Int` parameter arrives as a
  JNI `jint`.
- `total <= 0` returns the minimum score 200 (the app guards this case, and the C code defends
  against division by zero).
- `fraction = correct / total` as a `double`.
- `steps = floor(60.0 * fraction + 0.5)`: the number of 10-point steps above 200, i.e. round-half-up
  of `60 * fraction`. This mirrors the Kotlin reference `scaleSectionKotlin`
  (`app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:31-34`).
- `score = 200 + steps * 10` — the final 10-point grid scale. For example 5/10 correct: fraction
  0.5, steps = floor(30 + 0.5) = 30, score = 200 + 300 = 500.

### 3.5 `Java_com_ronansat_mobile_nativelib_NativeScore_meanAndStdDev` — population mean and standard deviation of an IntArray

```c
// Source: app/src/main/cpp/native-lib.c:58-94
JNIEXPORT jdoubleArray JNICALL
Java_com_ronansat_mobile_nativelib_NativeScore_meanAndStdDev(JNIEnv *env, jclass clazz,
                                                             jintArray values) {
    jsize length = (*env)->GetArrayLength(env, values);
    jdoubleArray result = (*env)->NewDoubleArray(env, 2);
    if (result == NULL) {
        return NULL;
    }

    double mean = 0.0;
    double stddev = 0.0;
    if (length > 0) {
        jint *elements = (*env)->GetIntArrayElements(env, values, NULL);
        if (elements != NULL) {
            double sum = 0.0;
            for (jsize i = 0; i < length; i++) {
                sum += elements[i];
            }
            mean = sum / (double) length;

            double variance = 0.0;
            for (jsize i = 0; i < length; i++) {
                double delta = (double) elements[i] - mean;
                variance += delta * delta;
            }
            variance /= (double) length;
            stddev = sqrt(variance);

            (*env)->ReleaseIntArrayElements(env, values, elements, JNI_ABORT);
        }
    }

    jdouble output[2] = {mean, stddev};
    (*env)->SetDoubleArrayRegion(env, result, 0, 2, output);
    LOGI("meanAndStdDev(length=%d) = {%f, %f}", length, mean, stddev);
    return result;
}
```

Walking it through:

1. `GetArrayLength` returns the number of elements as `jsize` (an `int` typedef).
2. `NewDoubleArray(env, 2)` allocates the Java `double[]` result; `NULL` (allocation failure) is
   returned early.
3. `GetIntArrayElements(env, values, NULL)`: this is the JNI function that hands the native code a
   pointer to the Java `int[]`'s elements — either a direct pointer into the heap or a copy; the
   second argument, when non-NULL, receives an `isCopy` flag. Passing `NULL` means we do not care
   whether the VM gives a copy. On modern Android this typically pins the original array without
   copying, but the contract requires the native side to eventually release it.
4. Two-pass computation: the first loop sums the elements to get `mean`; the second loop accumulates
   `(element - mean)^2` into `variance`, then divides by `length`. Dividing by `n` (not `n - 1`) is
   the definition of the **population** variance and standard deviation — the same as
   `meanAndStdDevKotlin`
   (`app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:37-42`) and the same as the
   numbers asserted in `NativeScoreKotlinTest.meanAndStdDevUsePopulationStatistics`
   (`app/src/test/java/com/ronansat/mobile/nativelib/NativeScoreKotlinTest.kt:39-43`: the array
   2, 4, 4, 4, 5, 5, 7, 9 has mean 5.0 and stddev 2.0).
5. `ReleaseIntArrayElements(env, values, elements, JNI_ABORT)`: returns the pinned/copied elements.
   `JNI_ABORT` means "do not copy the native buffer back into the Java array" — appropriate here
   because the function only reads the input. A real write-back case would pass the elements or 0
   as the mode.
6. `SetDoubleArrayRegion(env, result, 0, 2, output)` copies the C stack array `{mean, stddev}` into
   the Java `double[]` at offset 0, length 2.
7. The result `jdoubleArray` is returned to Kotlin as `DoubleArray`.
8. For an empty input (`length == 0`), mean and stddev stay 0.0 and the function returns `{0.0, 0.0}`
   — the Kotlin reference mirrors this (`meanAndStdDevKotlin` returns `doubleArrayOf(0.0, 0.0)` for
   empty input, `NativeScore.kt:38`).

## 4. NativeScore.kt — the JNI bridge from Kotlin

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:15-25
    val isAvailable: Boolean = try {
        System.loadLibrary("ronansat-native")
        true
    } catch (error: Throwable) {
        AppLogger.w("Native library unavailable: ${error.message}")
        false
    }

    external fun helloFromC(): String
    external fun scaleSection(correct: Int, total: Int): Int
    external fun meanAndStdDev(values: IntArray): DoubleArray
```

- `System.loadLibrary("ronansat-native")` finds `libronansat-native.so` in the app's native library
  directory (the ABI-specific folder for the device) and loads it into the process; the Kotlin
  `external` declarations then bind to the C functions by the JNI names above.
- If the `.so` cannot be loaded (e.g. it is missing from the APK, the ABI is unsupported, or the
  library is corrupt), the `try/catch` sets `isAvailable = false` and logs a warning instead of
  letting the app crash. That is the "safe fallback" the student sees in the app: features stay
  available through the Kotlin references.
- The Kotlin references (`helloFromKotlin`, `scaleSectionKotlin`, `meanAndStdDevKotlin`,
  `NativeScore.kt:28, 31-34, 37-42`) implement the same formulas in pure Kotlin so the app keeps
  working when the native path is unavailable.

The Kotlin reference for the greeting names the runtime ABI:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/nativelib/NativeScore.kt:28
    fun helloFromKotlin(): String = "Hello from Kotlin on ${Build.SUPPORTED_ABIS.firstOrNull().orEmpty()}"
```

So "Hello from C on arm64-v8a" (native) and "Hello from Kotlin on arm64-v8a" (fallback) both
report the ABI of the running device.

## 5. NativeLabFragment — the Native lab screen

The screen opens with the greeting in `helloText` and shows the benchmark. `onViewCreated`
(`app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabFragment.kt:45-52`):

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabFragment.kt:45-52
        b.helloText.text = if (NativeScore.isAvailable) NativeScore.helloFromC() else NativeScore.helloFromKotlin()
        b.nativeNote.text = getString(if (NativeScore.isAvailable) R.string.native_lab_note else R.string.native_lab_unavailable)
        b.iterationsLabel.text = getString(R.string.native_lab_iterations, ITERATIONS)
        if (!NativeScore.isAvailable) {
            renderTable(b.benchmarkTable, computeRows(emptyList()))
        }
        b.runBenchmarkButton.setOnClickListener { refresh() }
        refresh()
```

- `helloText` (`app/src/main/res/layout/fragment_native_lab.xml:20-24`) shows the native greeting
  when the library loaded.
- `iterationsLabel` shows the iteration count of the benchmark (`100000 iterations`,
  `R.string.native_lab_iterations`).
- **The benchmark.** `refresh()` (`NativeLabFragment.kt:55-66`) loads the student's real past
  attempts from Room (`app.container.attemptRepository.observeAll().first()`), then builds the
  table rows on `Dispatchers.Default`. `computeRows` (`NativeLabFragment.kt:68-95`) maps each
  attempt's `total` into a list of `Int` scores and, for every metric, computes a C number and a
  Kotlin number side by side:
  - `NativeScore.meanAndStdDev(values)` (C) vs `NativeScore.meanAndStdDevKotlin(values)` — mean and
    population standard deviation of the attempt scores.
  - For each attempt: `NativeScore.scaleSection(correct, total)` (C) vs
    `NativeScore.scaleSectionKotlin(correct, total)` — the 200–800 section scale.
- **Timing.** `timeNanos` (`NativeLabFragment.kt:141-148`) repeats the call `ITERATIONS` = 100,000
  times (`NativeLabFragment.ITERATIONS = 100_000`, line 158) and measures the total with
  `System.nanoTime()`:

```kotlin
// Source: app/src/main/java/com/ronansat/mobile/ui/nativelab/NativeLabFragment.kt:141-148
    private fun <T> timeNanos(block: () -> T): Long {
        var sink: Any? = null
        val start = System.nanoTime()
        repeat(ITERATIONS) { sink = block() }
        val elapsed = System.nanoTime() - start
        if (sink == null) Unit
        return elapsed
    }
```

  The elapsed nanos are formatted by `timing()` (`NativeLabFragment.kt:135-136`) into
  `R.string.native_lab_nanos` (`"%1$d ns"`).
- **Table rendering.** `renderTable` (`NativeLabFragment.kt:97-118`) builds a `TableLayout` with a
  header row (`Metric`, `C`, `Kotlin`, plus `C time`/`Kotlin time` when C is available) and one row
  per metric/attempt via `addRow` (`NativeLabFragment.kt:120-133`): mean, standard deviation, then
  `Attempt %1$d` rows for each past attempt with the scaled section scores. Strings:
  Row labels: `R.string.native_lab_row_mean` ("Mean"), `R.string.native_lab_row_std_dev` ("Standard deviation") and
  `R.string.native_lab_attempt` ("Attempt %1$d"); headers: `native_lab_col_metric`, `native_lab_col_c`,
  `native_lab_col_kotlin`, `native_lab_col_time_c`, `native_lab_col_time_kotlin` (`app/src/main/res/values/strings.xml:156-160,
  223-231`).
- **Empty state:** when there are no past attempts the screen shows "Finish a test to see your
  statistics." (`R.string.native_lab_empty`, `app/src/main/res/layout/fragment_native_lab.xml:31`, `strings.xml:159`).
- **Unavailable note:** when the library did not load, the screen reads
  "The native library is unavailable here. Showing the Kotlin reference only."
  (`R.string.native_lab_unavailable`, `NativeLabFragment.kt:46`, `strings.xml:226`) and the C
  columns read "C: not loaded in this environment" (`R.string.native_lab_c_unavailable`).

## 6. Why JVM unit tests cannot load the .so, and how the Kotlin reference is tested instead

`NativeScoreKotlinTest` (`app/src/test/java/com/ronansat/mobile/nativelib/NativeScoreKotlinTest.kt:11-19`)
documents this directly:

> JVM unit tests cannot load the device-specific .so built by CMake, so these exercise the Kotlin
> reference implementations that mirror every JNI function. The native path itself is compiled for
> all three ABIs by assembleDebug and displayed by NativeLabFragment on a device.

The reasoning: `System.loadLibrary` in a JVM unit test would throw — the `.so` is built for ARM64
(or x86_64) and the JVM is an x86_64 Java process on the developer machine; Android-specific
libraries (`liblog`, the NDK sysroot) are not on the classpath. So `NativeScore` falls back
(`isAvailable == false`) and the tests exercise the Kotlin mirror functions instead. The tests:

- `nativeLibraryFailsClosedOnJvm` (lines 22-24): asserts `NativeScore.isAvailable` is false on the
  JVM — "the library fails closed".
- `scaleSectionMatchesThe200To800Rounding` (lines 27-36):

```kotlin
// Source: app/src/test/java/com/ronansat/mobile/nativelib/NativeScoreKotlinTest.kt:26-36
    @Test
    fun scaleSectionMatchesThe200To800Rounding() {
        assertEquals(200, NativeScore.scaleSectionKotlin(0, 10))
        assertEquals(200, NativeScore.scaleSectionKotlin(5, 0))
        assertEquals(500, NativeScore.scaleSectionKotlin(5, 10))
        assertEquals(560, NativeScore.scaleSectionKotlin(6, 10))
        assertEquals(620, NativeScore.scaleSectionKotlin(7, 10))
        assertEquals(400, NativeScore.scaleSectionKotlin(1, 3))
        assertEquals(600, NativeScore.scaleSectionKotlin(2, 3))
        assertEquals(800, NativeScore.scaleSectionKotlin(10, 10))
    }
```

- `meanAndStdDevUsePopulationStatistics` (lines 39-43): the 8-value array above yields mean 5.0,
  stddev 2.0.
- `meanAndStdDevHandleEmptyAndSingleValues` (lines 46-54): empty → (0.0, 0.0); a single value
  (1300) → (1300.0, 0.0).
- `kotlinGreetingNamesTheRuntimeAbi` (lines 57-61): the greeting starts with "Hello from Kotlin"
  and contains the first entry of `Build.SUPPORTED_ABIS`.

The native path itself is verified on a device: `assembleDebug` compiles the C library for all
three ABIs and `NativeLabFragment` displays the C results on the device.

## 7. How to verify the .so files are in the APK

The APK is built at `app/build/outputs/apk/debug/app-debug.apk`; the compiled native objects also
live in `app/build/intermediates/cxx/Debug/<hash>/obj/<abi>/libronansat-native.so`.

**With Android Studio:** *File → Profile or Debug APK…*, select `app-debug.apk`, and look in the
**Lib** section — you should see `lib/arm64-v8a/libronansat-native.so`,
`lib/armeabi-v7a/libronansat-native.so` and `lib/x86_64/libronansat-native.so` (plus
`libdatastore_shared_counter.so`, which comes from DataStore).

**With PowerShell** from the project root (Expand-Archive only accepts `.zip`, so copy the APK to a
`.zip` first):

```powershell
$tmp = 'C:\Users\MHC\AppData\Local\Temp\opencode\apk-lib-check'
Remove-Item $tmp -Recurse -Force -ErrorAction SilentlyContinue
$zipPath = Join-Path $tmp 'app-debug.zip'
New-Item -ItemType Directory -Path $tmp -Force | Out-Null
Copy-Item -LiteralPath (Resolve-Path 'app\build\outputs\apk\debug\app-debug.apk') -Destination $zipPath -Force
Expand-Archive -LiteralPath $zipPath -DestinationPath $tmp
Get-ChildItem "$tmp\lib" -Recurse -File | Select-Object FullName
```

**With unzip:**

```powershell
unzip -l app\build\outputs\apk\debug\app-debug.apk | findstr /i "libronansat-native"
```

**Verified in this repo:** the debug APK contains

- `lib/arm64-v8a/libronansat-native.so`
- `lib/armeabi-v7a/libronansat-native.so`
- `lib/x86_64/libronansat-native.so`

So the native library is packaged for every ABI the app supports.

## 8. How to demo this (Ch12)

On a device (or emulator):

1. Open the drawer and tap **Native lab** (`R.string.menu_native_lab`, `strings.xml:29`; the
   screen is `NativeLabFragment`).
2. Read the greeting line: **"Hello from C on arm64-v8a"** (or your device's ABI). This is
   `helloFromC()` from `native-lib.c:29-35`. On the emulator it shows **"Hello from C on
   x86_64"**.
3. Tap **Run benchmark** (`R.string.native_lab_run`, `strings.xml:216`).
4. Read the `TableLayout` under the "C versus Kotlin" card: the header row (Metric, C, Kotlin,
   C time, Kotlin time) plus **Mean** and **Standard deviation** rows over the student's past
   attempt totals, and one row per attempt ("Attempt 1", "Attempt 2", ...) with C and Kotlin
   "Scaled section" numbers, and the C/Kotlin nanosecond timings of each call.
5. Rotate the screen or reopen the screen while there are no attempts: the empty state "Finish a
   test to see your statistics." appears (`NativeLabFragment.kt:62`).
6. In Logcat, watch for the `RonanSAT-Native` tag: every native call logs a line (e.g.
   `scaleSection(...) = ...`, `meanAndStdDev(length=...) = {...}`) from `native-lib.c:50, 92`.
7. In a JVM-only environment (e.g. while running unit tests), the C columns read "C: not loaded
   in this environment" and the note reads "The native library is unavailable here..."
   (`NativeLabFragment.kt:46-49`) — the Kotlin fallback keeps every feature working.

## 9. Questions the lecturer may ask (Ch12)

1. **Q: What is the difference between the NDK and JNI?**
   A: The NDK is the toolchain (compiler, `liblog`, `libm`, JNI headers, sysroot) that builds
   Android binaries; JNI is the calling convention — the `JNIEXPORT`/`JNICALL` C functions whose
   names encode the Java method they implement. `native-lib.c` is a JNI library built by the NDK.
2. **Q: Why does the function name in C look like `Java_com_ronansat_mobile_nativelib_NativeScore_scaleSection`?**
   A: The JNI naming convention: `Java_` + fully qualified class name with `.` replaced by `_` +
   `_` + method name (plus the signature for overloads). JVM looks the method up by this name, so
   Kotlin's `external fun` resolves to the C function.
3. **Q: What is `JNIEnv *env` and `jclass clazz`?**
   A: For a static native method, JNI passes `env` — the pointer to the interface table through
   which the native code calls back into the JVM world (`(*env)->NewStringUTF(...)` is an example)
   — and `clazz`, the `jclass` object of the class containing the native method. Native code in
   this app only reads from the JVM (making arrays) and returns values.
4. **Q: Why does `scaleSection` return 200 when `total <= 0`?**
   A: It avoids division by zero and defines the minimum score of the 10-point grid as 200; the
   Kotlin reference returns 200 in the same case (`NativeScore.kt:31-34`).
5. **Q: Why `floor(60.0 * fraction + 0.5)` instead of `round`?**
   A: `floor(x + 0.5)` is round-half-up for positive values — the standard way to get "round to
   nearest" without a round-to-even tie-break, and it matches the formula documented in the C
   comment (`native-lib.c:38-40`) and implemented in `scaleSectionKotlin`.
6. **Q: What does `GetIntArrayElements` / `ReleaseIntArrayElements` do?**
   A: They are the standard JNI pair for reading a Java `int[]` from native code: the first hands
   the native side a pointer to the array's elements (a direct pointer or a copy), and the second
   returns it. The release must happen after the native code is done, and `JNI_ABORT` tells the VM
   not to copy the buffer back since the function only reads the array. Not releasing leaks the
   pinned array.
7. **Q: Why does `meanAndStdDev` compute variance as `sum of squared deltas / length`?**
   A: That is the definition of population variance (divide by n, not n-1). The app compares this
   with `meanAndStdDevKotlin`, which uses `values.sumOf { (it - mean) * (it - mean) } / values.size`
   (`NativeScore.kt:40`), so both implementations agree by design.
8. **Q: How can unit tests test JNI functions on a laptop?**
   A: They cannot run the real functions — `System.loadLibrary` cannot load the Android
   `.so` on a JVM (`NativeScoreKotlinTest.kt:12-15`). So the tests exercise the Kotlin reference
   implementations that mirror every JNI function, and the real native path is verified on a device
   through `NativeLabFragment` after `assembleDebug`.
9. **Q: What are `abiFilters` for?**
   A: They tell the build system which ABIs to compile the native library for — here
   `arm64-v8a`, `armeabi-v7a`, `x86_64` (`app/build.gradle.kts:22-24`). Android installs the
   matching `libronansat-native.so` per device, and `System.loadLibrary("ronansat-native")`
   resolves to it.
10. **Q: What is the significance of the `ronansat-native` name?**
    A: `add_library(ronansat-native SHARED ...)` produces `libronansat-native.so`
    (`app/src/main/cpp/CMakeLists.txt:5-9`), and `NativeScore` calls
    `System.loadLibrary("ronansat-native")` (`NativeScore.kt:16`); the names match.
11. **Q: Why is `isAvailable` false on the JVM?**
    A: The `try/catch` in `NativeScore` catches the `Throwable` from `System.loadLibrary` when no
    ABI-specific `.so` is on the classpath, logs a warning, and sets `isAvailable = false`
    (`NativeScore.kt:15-21`); the `NativeScoreKotlinTest.nativeLibraryFailsClosedOnJvm` test
    asserts this behaviour.

## 10. Key takeaways

- The NDK builds C code for Android; JNI is the calling convention between Kotlin and C.
- `abiFilters` lists the three supported ABIs; `externalNativeBuild` + `CMakeLists.txt` describe the
  CMake project and the `libronansat-native.so` shared library built from `native-lib.c`.
- `native-lib.c` contains three JNI functions: `helloFromC` (greeting with the ABI), `scaleSection`
  (200–800 scoring) and `meanAndStdDev` (population mean/stddev using
  Get/ReleaseIntArrayElements + SetDoubleArrayRegion).
- `NativeScore` loads the library with `System.loadLibrary` and provides external declarations plus
  pure-Kotlin reference implementations used as a fallback when the load fails.
- `NativeLabFragment` benchmarks C against Kotlin for 100,000 iterations using
  `System.nanoTime()` and renders a `TableLayout`.
- JVM unit tests cannot load the device `.so`, so `NativeScoreKotlinTest` tests the Kotlin
  reference functions; the real native path is compiled by `assembleDebug` and shown by the
  Native lab on a device.
- The `.so` files are packaged under `lib/<abi>/libronansat-native.so` in the APK (verified:
  `lib/arm64-v8a`, `lib/armeabi-v7a`, `lib/x86_64`) and can be checked with the APK Analyzer or by
  unzipping `app-debug.apk`.
