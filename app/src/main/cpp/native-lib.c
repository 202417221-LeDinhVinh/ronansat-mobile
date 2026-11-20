#include <jni.h>
#include <android/log.h>
#include <math.h>
#include <stdio.h>

#define LOG_TAG "RonanSAT-Native"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

/**
 * Syllabus: Ch12 NDK/JNI - ABI reported by the compiled C library.
 */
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

/**
 * Syllabus: Ch12 NDK/JNI - returns a greeting that includes the ABI of this .so.
 */
JNIEXPORT jstring JNICALL
Java_com_ronansat_mobile_nativelib_NativeScore_helloFromC(JNIEnv *env, jclass clazz) {
    char message[128];
    snprintf(message, sizeof(message), "Hello from C on %s", abi_name());
    LOGI("helloFromC: %s", message);
    return (*env)->NewStringUTF(env, message);
}

/**
 * Syllabus: Ch12 NDK/JNI - 200-800 scaling on a 10-point grid, identical to the Kotlin
 * reference for unweighted input: 200 + round(60 * correct / total) * 10.
 */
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

/**
 * Syllabus: Ch12 NDK/JNI - population mean and standard deviation of an IntArray, returned as
 * {mean, stddev}. Uses GetIntArrayElements / ReleaseIntArrayElements as required by JNI.
 */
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
