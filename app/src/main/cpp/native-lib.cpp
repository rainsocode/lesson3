#include <jni.h>
#include <string.h>
#include <fstream>
#include <android/log.h>
#include "zinnia.h"
#include "zinniamodel.h"

// for logging
#define TAG "zinnia-native"

// Global variables for callback
static JavaVM* g_jvm = nullptr;
static jobject g_callback_obj = nullptr;
static jmethodID g_mid = nullptr;

// C-style callback function
static int progress_callback(int current, int total, void *data) {
    if (!g_jvm || !g_callback_obj || !g_mid) {
        return 1; // Continue if callback is not set
    }

    JNIEnv* env = nullptr;
    // Attach the current thread to the JVM
    jint rs = g_jvm->AttachCurrentThread(&env, nullptr);
    if (rs != JNI_OK || !env) {
        return 1; // Failed to attach, continue training
    }

    // Call the Java method
    jboolean continue_training = env->CallBooleanMethod(g_callback_obj, g_mid, (jint)current, (jint)total);

    // Do NOT detach the current thread. WorkManager's thread will be detached automatically.
    // g_jvm->DetachCurrentThread();

    return continue_training ? 1 : 0; // 1 to continue, 0 to cancel
}


extern "C" {

// Store the JVM pointer when the library is loaded
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    g_jvm = vm;
    return JNI_VERSION_1_6;
}

JNIEXPORT jlong JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerNew(
        JNIEnv *env,
        jobject jobj) {
    zinnia_recognizer_t* p = zinnia_recognizer_new();
    return reinterpret_cast<jlong>(p);
}

JNIEXPORT jint JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerOpen(
        JNIEnv *env, 
        jobject jobj, 
        jlong recognizer) {
    zinnia_recognizer_t* p = reinterpret_cast<zinnia_recognizer_t*>(recognizer);
    return zinnia_recognizer_open_from_ptr(p, zinniamodel, zinniamodel_size);
}

JNIEXPORT jint JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerOpenFile(
        JNIEnv *env, 
        jobject jobj, 
        jlong recognizer,
        jstring filepath) {
    zinnia_recognizer_t* p = reinterpret_cast<zinnia_recognizer_t*>(recognizer);
    const char *fp = env->GetStringUTFChars(filepath,0);
    int result = zinnia_recognizer_open(p, fp);
    env->ReleaseStringUTFChars(filepath, fp);
    return result;
}

JNIEXPORT jlong JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerClassify(
JNIEnv *env, jobject jobj, jlong recognizer, jlong character, jlong nbest) {
    zinnia_recognizer_t* recog = reinterpret_cast<zinnia_recognizer_t*>(recognizer);
    zinnia_character_t* ch = reinterpret_cast<zinnia_character_t*>(character);
    zinnia_result_t* result = zinnia_recognizer_classify(recog, ch, nbest);
    
    return reinterpret_cast<jlong>(result);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerDestroy(
JNIEnv *env, jobject jobj, jlong recognizer) {
    zinnia_recognizer_t* p = reinterpret_cast<zinnia_recognizer_t*>(recognizer);
    zinnia_recognizer_destroy(p);
}


JNIEXPORT jlong JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterNew(
        JNIEnv *envenv,
        jobject jobj) {
    zinnia_character_t* p = zinnia_character_new();
    return reinterpret_cast<jlong>(p);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterClear(
        JNIEnv *env, 
        jobject jobj,
        jlong stroke) {
    zinnia_character_t* p = reinterpret_cast<zinnia_character_t*>(stroke);
    zinnia_character_clear(p);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterSetWidth(
        JNIEnv *env,
         jobject jobj,
         jlong character,
         jlong width) {
    zinnia_character_t* p = reinterpret_cast<zinnia_character_t*>(character);
    zinnia_character_set_width(p, width);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterSetHeight(
        JNIEnv *env,
         jobject jobj, 
         jlong character,
         jlong height) {
    zinnia_character_t* p = reinterpret_cast<zinnia_character_t*>(character);
    zinnia_character_set_height(p, height);
}

JNIEXPORT jint JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterAdd(
        JNIEnv *env,
        jobject jobj,
        jlong character,
        jlong id,
        jint x,
        jint y) {
    zinnia_character_t* p = reinterpret_cast<zinnia_character_t*>(character);
    return zinnia_character_add(p, id, x, y);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaCharacterDestroy(
        JNIEnv *env,
         jobject jobj,
         jlong character) {
    zinnia_character_t* p = reinterpret_cast<zinnia_character_t*>(character);
    zinnia_character_destroy(p);
}


JNIEXPORT jstring JNICALL
Java_lessons_lesson3_Zinnia_zinniaResultValue(
        JNIEnv *env,
        jobject jobj,
        jlong result,
        jlong index) {
    zinnia_result_t* p = reinterpret_cast<zinnia_result_t*>(result);
    return env->NewStringUTF(zinnia_result_value(p, index));
}


JNIEXPORT jbyteArray JNICALL
Java_lessons_lesson3_Zinnia_zinniaResultValueByteArray(
        JNIEnv *env,
        jobject jobj,
        jlong result,
        jlong index) {

    zinnia_result_t* p = reinterpret_cast<zinnia_result_t*>(result);
    const char* zr = zinnia_result_value(p, index);
    int n = strlen(zr);
    jbyteArray jba = env->NewByteArray(n);
    env->SetByteArrayRegion(jba, 0, n, (jbyte*)zr);

    return jba;
}


JNIEXPORT jfloat JNICALL
Java_lessons_lesson3_Zinnia_zinniaResultScore(
        JNIEnv *env,
        jobject jobj,
        jlong result,
        jlong index) {
    zinnia_result_t* p = reinterpret_cast<zinnia_result_t*>(result);
    return zinnia_result_score(p, index);
}

JNIEXPORT jlong JNICALL
Java_lessons_lesson3_Zinnia_zinniaResultSize(
JNIEnv *env, jobject jobj, jlong result) {
    zinnia_result_t* p = reinterpret_cast<zinnia_result_t*>(result);
    return zinnia_result_size(p);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaResultDestroy(
JNIEnv *env, jobject jobj, jlong result) {
    zinnia_result_t* p = reinterpret_cast<zinnia_result_t*>(result);
    zinnia_result_destroy(p);
}

JNIEXPORT jlong JNICALL
Java_lessons_lesson3_Zinnia_zinniaTrainerNew(
        JNIEnv *env,
        jobject jobj) {
    zinnia_trainer_t* trainer = zinnia_trainer_new();
    return reinterpret_cast<jlong>(trainer);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaTrainerDestroy(
        JNIEnv *env,
        jobject jobj,
        jlong trainer) {
    zinnia_trainer_t* p = reinterpret_cast<zinnia_trainer_t*>(trainer);
    zinnia_trainer_destroy(p);
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaTrainerSetProgressFunc(
        JNIEnv *env,
        jobject jobj,
        jlong trainer_ptr,
        jobject callback) {

    // Remove previous global reference
    if (g_callback_obj) {
        env->DeleteGlobalRef(g_callback_obj);
        g_callback_obj = nullptr;
    }

    if (callback) {
        // Create a new global reference to the callback object
        g_callback_obj = env->NewGlobalRef(callback);
        if (!g_callback_obj) {
            __android_log_print(ANDROID_LOG_ERROR, TAG, "Failed to create global ref for callback");
            return;
        }

        // Get the method ID for the callback method
        jclass clazz = env->GetObjectClass(g_callback_obj);
        if (!clazz) {
             __android_log_print(ANDROID_LOG_ERROR, TAG, "Failed to get callback class");
             return;
        }
        g_mid = env->GetMethodID(clazz, "onProgress", "(II)Z");
        if (!g_mid) {
            __android_log_print(ANDROID_LOG_ERROR, TAG, "Failed to get methodID for onProgress");
            return;
        }
    } else {
        g_mid = nullptr;
    }

    zinnia_trainer_t *trainer = reinterpret_cast<zinnia_trainer_t *>(trainer_ptr);
    if (callback) {
        zinnia_trainer_set_progress_func(trainer, &progress_callback, nullptr);
    } else {
        zinnia_trainer_set_progress_func(trainer, nullptr, nullptr);
    }
}

JNIEXPORT jboolean JNICALL
Java_lessons_lesson3_Zinnia_zinniaTrain(
        JNIEnv *env,
        jobject jobj,
        jlong trainer_ptr,
        jstring train_path_j,
        jstring model_path_j) {
    zinnia_trainer_t *trainer = reinterpret_cast<zinnia_trainer_t *>(trainer_ptr);
    if (!trainer) {
        return false;
    }

    const char *train_path = env->GetStringUTFChars(train_path_j, 0);
    const char *model_path = env->GetStringUTFChars(model_path_j, 0);

    zinnia_character_t *character = zinnia_character_new();
    if (!character) {
        env->ReleaseStringUTFChars(train_path_j, train_path);
        env->ReleaseStringUTFChars(model_path_j, model_path);
        return false;
    }

    std::ifstream ifs(train_path);
    if (!ifs) {
        __android_log_print(ANDROID_LOG_ERROR, TAG, "Failed to open training file: %s", train_path);
        zinnia_character_destroy(character);
        env->ReleaseStringUTFChars(train_path_j, train_path);
        env->ReleaseStringUTFChars(model_path_j, model_path);
        return false;
    }

    std::string line;
    while (std::getline(ifs, line)) {
        if (!zinnia_character_parse(character, line.c_str())) {
             __android_log_print(ANDROID_LOG_WARN, TAG, "Failed to parse line: %s", line.c_str());
            continue;
        }
        if (!zinnia_trainer_add(trainer, character)) {
             __android_log_print(ANDROID_LOG_WARN, TAG, "Failed to add character");
            continue;
        }
    }

    bool result = zinnia_trainer_train(trainer, model_path);

    zinnia_character_destroy(character);
    env->ReleaseStringUTFChars(train_path_j, train_path);
    env->ReleaseStringUTFChars(model_path_j, model_path);

    return result;
}

JNIEXPORT void JNICALL
Java_lessons_lesson3_Zinnia_zinniaRecognizerClose(
JNIEnv *env, jobject jobj, jlong recognizer) {
    zinnia_recognizer_t* p = reinterpret_cast<zinnia_recognizer_t*>(recognizer);
    zinnia_recognizer_close(p);
}

}