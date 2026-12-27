#include <jni.h>
#include <dlfcn.h>
#include <string>
#include <vector>
#include <android/log.h>
#include <android/sharedmem.h>

#define LOG_TAG "PS2AppNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

bool audio_start(int sampleRate);
void audio_stop();
void audio_push(const int16_t* frames, size_t n);
void input_detach();
int input_attach(JNIEnv* env, jobject jSharedMemory);
void input_read(uint32_t outButtons[16], float* lx, float* ly, float* rx, float* ry);

struct Disc;
Disc* disc_open(const char* path);
void disc_close(Disc* d);
int disc_read_sector(Disc* d, uint32_t lba, uint8_t* out);
int disc_read_serial(Disc* d, char* out, size_t outLen);

extern "C" int save_state_read(
        const char* path, size_t(*push)(void*, const void*, size_t), void* ctx);
extern "C" int save_state_write(
        const char* path, const void*(*next)(void*, size_t*), void* ctx);

static void* g_core_handle = nullptr;

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeDlopenCore(
        JNIEnv* env, jobject, jstring jPath) {
    if (g_core_handle) {
        dlclose(g_core_handle);
        g_core_handle = nullptr;
    }
    const char* path = env->GetStringUTFChars(jPath, nullptr);
    g_core_handle = dlopen(path, RTLD_NOW | RTLD_GLOBAL);
    if (!g_core_handle) {
        LOGE("dlopen(%s) failed: %s", path, dlerror());
        env->ReleaseStringUTFChars(jPath, path);
        return -1;
    }
    LOGI("Core loaded: %s", path);
    env->ReleaseStringUTFChars(jPath, path);
    return 0;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_androidps2_app_NativeBridge_nativeCoreHasSymbol(
        JNIEnv* env, jobject, jstring jName) {
    if (!g_core_handle) return JNI_FALSE;
    const char* name = env->GetStringUTFChars(jName, nullptr);
    void* sym = dlsym(g_core_handle, name);
    env->ReleaseStringUTFChars(jName, name);
    return sym ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeCallVoid(
        JNIEnv* env, jobject, jstring jName) {
    if (!g_core_handle) return -1;
    const char* name = env->GetStringUTFChars(jName, nullptr);
    void* sym = dlsym(g_core_handle, name);
    env->ReleaseStringUTFChars(jName, name);
    if (!sym) return -2;
    ((void(*)())sym)();
    return 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeAudioStart(JNIEnv*, jobject, jint sampleRate) {
    return audio_start(sampleRate) ? 0 : -1;
}

extern "C" JNIEXPORT void JNICALL
Java_com_androidps2_app_NativeBridge_nativeAudioStop(JNIEnv*, jobject) {
    audio_stop();
}

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeAttachInput(JNIEnv* env, jobject, jobject shm) {
    return input_attach(env, shm);
}

extern "C" JNIEXPORT void JNICALL
Java_com_androidps2_app_NativeBridge_nativeDetachInput(JNIEnv*, jobject) {
    input_detach();
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_androidps2_app_NativeBridge_nativeOpenDisc(JNIEnv* env, jobject, jstring jPath) {
    const char* p = env->GetStringUTFChars(jPath, nullptr);
    Disc* d = disc_open(p);
    env->ReleaseStringUTFChars(jPath, p);
    return reinterpret_cast<jlong>(d);
}

extern "C" JNIEXPORT void JNICALL
Java_com_androidps2_app_NativeBridge_nativeCloseDisc(JNIEnv*, jobject, jlong h) {
    if (h) disc_close(reinterpret_cast<Disc*>(h));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_androidps2_app_NativeBridge_nativeReadSerial(JNIEnv* env, jobject, jlong h) {
    auto* d = reinterpret_cast<Disc*>(h);
    if (!d) return nullptr;
    char buf[32] = {0};
    if (disc_read_serial(d, buf, sizeof(buf)) != 0) return nullptr;
    return env->NewStringUTF(buf);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeReadSector(
        JNIEnv* env, jobject, jlong h, jint lba, jbyteArray jOut) {
    auto* d = reinterpret_cast<Disc*>(h);
    if (!d) return -1;
    jbyte buf[2048];
    if (disc_read_sector(d, (uint32_t)lba, (uint8_t*)buf) != 0) return -2;
    env->SetByteArrayRegion(jOut, 0, 2048, buf);
    return 0;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_androidps2_app_NativeBridge_nativeSaveStateWrite(
        JNIEnv* env, jobject, jstring jPath, jbyteArray jData) {
    const char* p = env->GetStringUTFChars(jPath, nullptr);
    jsize len = env->GetArrayLength(jData);
    jbyte* bytes = env->GetByteArrayElements(jData, nullptr);

    struct Ctx {
        const void* data;
        size_t len;
        bool done;
    };
    Ctx c{ bytes, (size_t)len, false };
    auto next = [](void* ctx, size_t* outLen) -> const void* {
        auto* c = static_cast<Ctx*>(ctx);
        if (c->done) {
            *outLen = 0;
            return nullptr;
        }
        c->done = true;
        *outLen = c->len;
        return c->data;
    };
    int rc = save_state_write(p, next, &c);
    env->ReleaseByteArrayElements(jData, bytes, JNI_ABORT);
    env->ReleaseStringUTFChars(jPath, p);
    return rc;
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_androidps2_app_NativeBridge_nativeSaveStateRead(
        JNIEnv* env, jobject, jstring jPath) {
    const char* p = env->GetStringUTFChars(jPath, nullptr);
    std::vector<uint8_t> accum;
    auto push = [](void* ctx, const void* data, size_t len) -> size_t {
        auto* v = static_cast<std::vector<uint8_t>*>(ctx);
        v->insert(v->end(), (const uint8_t*)data, (const uint8_t*)data + len);
        return len;
    };
    int rc = save_state_read(p, push, &accum);
    env->ReleaseStringUTFChars(jPath, p);
    if (rc != 0) return nullptr;
    jbyteArray out = env->NewByteArray((jsize)accum.size());
    env->SetByteArrayRegion(out, 0, (jsize)accum.size(), (const jbyte*)accum.data());
    return out;
}
