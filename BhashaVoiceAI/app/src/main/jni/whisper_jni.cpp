#include <jni.h>
#include <string>
#include <vector>
#include <cstring>
#include <android/log.h>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "BhashaVoiceJNI", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "BhashaVoiceJNI", __VA_ARGS__)

// whisper.cpp API (real or stub)
// Real: #include "whisper.h" from whisper.cpp
// Stub fallback below:
struct WhisperCtx;
extern "C" {
WhisperCtx* whisper_init(const char* model_path);
void whisper_free(WhisperCtx* ctx);
void whisper_set_language(WhisperCtx* ctx, const char* lang);
void whisper_feed_pcm(WhisperCtx* ctx, const float* samples, int n);
std::string whisper_process(WhisperCtx* ctx);
std::string whisper_partial(WhisperCtx* ctx);
void whisper_reset(WhisperCtx* ctx);
const char* whisper_version();
}

namespace {

thread_local WhisperCtx* g_ctx = nullptr;

std::string jstring_to_std(JNIEnv* env, jstring s) {
    if (!s) return "";
    const jsize len = env->GetStringUTFLength(s);
    const char* chars = env->GetStringUTFChars(s, nullptr);
    std::string out(chars, len);
    env->ReleaseStringUTFChars(s, chars);
    return out;
}

jbyteArray to_byte_array(JNIEnv* env, const std::string& s) {
    jbyteArray arr = env->NewByteArray((jsize)s.size());
    if (arr) env->SetByteArrayRegion(arr, 0, (jsize)s.size(), (const jbyte*)s.data());
    return arr;
}

} // namespace

extern "C" JNIEXPORT jboolean JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperInit(JNIEnv* env, jobject /*thiz*/, jstring modelPath) {
    if (g_ctx) whisper_free(g_ctx);
    std::string path = jstring_to_std(env, modelPath);
    LOGI("whisperInit model=%s", path.c_str());
    g_ctx = whisper_init(path.c_str());
    return g_ctx != nullptr;
}

extern "C" JNIEXPORT void JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperRelease(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (g_ctx) { whisper_free(g_ctx); g_ctx = nullptr; }
}

extern "C" JNIEXPORT void JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperSetLanguage(JNIEnv* env, jobject /*thiz*/, jstring lang) {
    if (!g_ctx) return;
    whisper_set_language(g_ctx, jstring_to_std(env, lang).c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperFeedPcm(JNIEnv* env, jobject /*thiz*/,
        jfloatArray samples, jint offset, jint length) {
    if (!g_ctx) return;
    jsize arrLen = env->GetArrayLength(samples);
    jint end = offset + length;
    if (end > arrLen) end = arrLen;
    std::vector<float> buf(end - offset);
    env->GetFloatArrayRegion(samples, offset, end - offset, buf.data());
    whisper_feed_pcm(g_ctx, buf.data(), (int)buf.size());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperProcess(JNIEnv* env, jobject /*thiz*/) {
    if (!g_ctx) return env->NewStringUTF("");
    std::string out = whisper_process(g_ctx);
    return env->NewStringUTF(out.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperPartial(JNIEnv* env, jobject /*thiz*/) {
    if (!g_ctx) return env->NewStringUTF("");
    std::string out = whisper_partial(g_ctx);
    return env->NewStringUTF(out.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperReset(JNIEnv* /*env*/, jobject /*thiz*/) {
    if (g_ctx) whisper_reset(g_ctx);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_bhashavoiceai_asr_WhisperEngine_whisperVersion(JNIEnv* env, jobject /*thiz*/) {
    return env->NewStringUTF("bhashavoiceai-asr-stub/1.0 (replace with real whisper.cpp)");
}
