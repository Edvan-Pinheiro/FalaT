#include "transcribe.h"
#include "transcribe/vad.h"

#include <android/api-level.h>
#include <android/log.h>
#include <dlfcn.h>
#include <jni.h>
#include <malloc.h>

#include <atomic>
#include <cstdint>
#include <cstring>
#include <mutex>
#include <string>
#include <vector>

#define LOG_TAG "FalaTJNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

std::mutex g_error_mtx;
std::string g_last_error;

void set_last_error(const std::string & msg) {
    std::lock_guard<std::mutex> lock(g_error_mtx);
    g_last_error = msg;
}

void clear_last_error() {
    std::lock_guard<std::mutex> lock(g_error_mtx);
    g_last_error.clear();
}

void trim_native_heaps() {
    const int api = android_get_device_api_level();
#ifdef M_PURGE_ALL
    if (api >= 34) {
        (void) ::mallopt(M_PURGE_ALL, 0);
    }
#endif
#ifdef M_PURGE
    if (api >= 28) {
        (void) ::mallopt(M_PURGE, 0);
    }
#endif
    using malloc_trim_fn = int (*)(size_t);
    if (auto fn = reinterpret_cast<malloc_trim_fn>(::dlsym(RTLD_DEFAULT, "malloc_trim"))) {
        (void) fn(0);
    }
}

// Convert standard UTF-8 (including 4-byte supplementary scalars) to UTF-16
// so ART NewString never aborts on CheckJNI MUTF-8 validation.
jstring new_jstring_from_utf8(JNIEnv * env, const char * utf8) {
    if (utf8 == nullptr) {
        return env->NewStringUTF("");
    }
    const uint8_t * p = reinterpret_cast<const uint8_t *>(utf8);
    std::vector<jchar> utf16;
    utf16.reserve(std::strlen(utf8));

    while (*p != '\0') {
        uint32_t cp = 0xFFFD;
        if (*p < 0x80) {
            cp = *p++;
        } else if ((*p & 0xE0) == 0xC0 && (p[1] & 0xC0) == 0x80) {
            cp = ((*p & 0x1F) << 6) | (p[1] & 0x3F);
            p += 2;
        } else if ((*p & 0xF0) == 0xE0 && (p[1] & 0xC0) == 0x80 && (p[2] & 0xC0) == 0x80) {
            cp = ((*p & 0x0F) << 12) | ((p[1] & 0x3F) << 6) | (p[2] & 0x3F);
            p += 3;
        } else if ((*p & 0xF8) == 0xF0 && (p[1] & 0xC0) == 0x80 &&
                   (p[2] & 0xC0) == 0x80 && (p[3] & 0xC0) == 0x80) {
            cp = ((*p & 0x07) << 18) | ((p[1] & 0x3F) << 12) |
                 ((p[2] & 0x3F) << 6) | (p[3] & 0x3F);
            p += 4;
        } else {
            ++p;
        }

        if (cp <= 0xFFFF) {
            utf16.push_back(static_cast<jchar>(cp));
        } else {
            cp -= 0x10000;
            utf16.push_back(static_cast<jchar>(0xD800 + (cp >> 10)));
            utf16.push_back(static_cast<jchar>(0xDC00 + (cp & 0x3FF)));
        }
    }
    return env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
}

std::string from_jstring(JNIEnv * env, jstring s) {
    if (s == nullptr) {
        return {};
    }
    const char * raw = env->GetStringUTFChars(s, nullptr);
    if (raw == nullptr) {
        return {};
    }
    std::string out(raw);
    env->ReleaseStringUTFChars(s, raw);
    return out;
}

struct AsrHandle {
    transcribe_model * model = nullptr;
    transcribe_session * session = nullptr;
    std::mutex mtx;
    std::atomic<bool> abort_flag{false};
};

struct VadHandle {
    transcribe_model * model = nullptr;
    transcribe_vad_session * session = nullptr;
    std::mutex mtx;
};

bool asr_abort_cb(void * user_data) {
    auto * h = static_cast<AsrHandle *>(user_data);
    return h != nullptr && h->abort_flag.load(std::memory_order_relaxed);
}

jlong create_asr_handle(transcribe_model * model, int n_threads) {
    transcribe_session_params sp{};
    transcribe_session_params_init(&sp);
    sp.n_threads = n_threads > 0 ? n_threads : 4;

    transcribe_session * session = nullptr;
    const transcribe_status st = transcribe_session_init(model, &sp, &session);
    if (st != TRANSCRIBE_OK || session == nullptr) {
        set_last_error(std::string("transcribe_session_init failed: ") + transcribe_status_string(st));
        LOGE("ASR session init failed: %s", transcribe_status_string(st));
        transcribe_model_free(model);
        return 0;
    }

    auto * h = new AsrHandle();
    h->model = model;
    h->session = session;
    transcribe_set_abort_callback(h->session, asr_abort_cb, h);
    return reinterpret_cast<jlong>(h);
}

jlong create_vad_handle(transcribe_model * model) {
    transcribe_vad_session_params vp{};
    transcribe_vad_session_params_init(&vp);
    vp.n_threads = 1;

    transcribe_vad_session * session = nullptr;
    const transcribe_status st = transcribe_vad_session_init(model, &vp, &session);
    if (st != TRANSCRIBE_OK || session == nullptr) {
        set_last_error(std::string("transcribe_vad_session_init failed: ") + transcribe_status_string(st));
        LOGE("VAD session init failed: %s", transcribe_status_string(st));
        transcribe_model_free(model);
        return 0;
    }

    auto * h = new VadHandle();
    h->model = model;
    h->session = session;
    return reinterpret_cast<jlong>(h);
}

}  // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeGetLastError(JNIEnv * env, jclass) {
    std::lock_guard<std::mutex> lock(g_error_mtx);
    return new_jstring_from_utf8(env, g_last_error.c_str());
}

JNIEXPORT jlong JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeLoadAsrFd(
        JNIEnv *, jclass, jint fd, jlong offset, jlong length, jint n_threads) {
    transcribe_model_load_params lp{};
    transcribe_model_load_params_init(&lp);
    lp.backend = TRANSCRIBE_BACKEND_CPU;

    transcribe_model * model = nullptr;
    const transcribe_status st = transcribe_model_load_fd(
        fd, static_cast<uint64_t>(offset), static_cast<uint64_t>(length), &lp, &model);
    if (st != TRANSCRIBE_OK || model == nullptr) {
        set_last_error(std::string("ASR FD load failed: ") + transcribe_status_string(st));
        LOGE("ASR FD load failed: %s", transcribe_status_string(st));
        return 0;
    }
    LOGI("Loaded ASR model from FD offset=%lld size=%lld threads=%d",
         static_cast<long long>(offset), static_cast<long long>(length), static_cast<int>(n_threads));
    clear_last_error();
    return create_asr_handle(model, n_threads);
}

JNIEXPORT jlong JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeLoadAsrFile(
        JNIEnv * env, jclass, jstring path_str, jint n_threads) {
    const std::string path = from_jstring(env, path_str);
    transcribe_model_load_params lp{};
    transcribe_model_load_params_init(&lp);
    lp.backend = TRANSCRIBE_BACKEND_CPU;

    transcribe_model * model = nullptr;
    const transcribe_status st = transcribe_model_load_file(path.c_str(), &lp, &model);
    if (st != TRANSCRIBE_OK || model == nullptr) {
        set_last_error(std::string("ASR file load failed: ") + transcribe_status_string(st));
        LOGE("ASR file load failed: %s", transcribe_status_string(st));
        return 0;
    }
    LOGI("Loaded ASR model from file %s threads=%d", path.c_str(), static_cast<int>(n_threads));
    clear_last_error();
    return create_asr_handle(model, n_threads);
}

JNIEXPORT void JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeUnloadAsr(JNIEnv *, jclass, jlong ptr) {
    auto * h = reinterpret_cast<AsrHandle *>(ptr);
    if (h == nullptr) return;
    h->abort_flag.store(true, std::memory_order_relaxed);
    {
        std::lock_guard<std::mutex> lock(h->mtx);
        if (h->session != nullptr) {
            transcribe_session_free(h->session);
            h->session = nullptr;
        }
        if (h->model != nullptr) {
            transcribe_model_free(h->model);
            h->model = nullptr;
        }
    }
    delete h;
    trim_native_heaps();
    LOGI("Unloaded ASR session and model (munmap + heap purge)");
}

JNIEXPORT void JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeAbortAsr(JNIEnv *, jclass, jlong ptr) {
    auto * h = reinterpret_cast<AsrHandle *>(ptr);
    if (h != nullptr) {
        h->abort_flag.store(true, std::memory_order_relaxed);
    }
}

JNIEXPORT jstring JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeTranscribe(
        JNIEnv * env, jclass, jlong ptr, jfloatArray pcm_arr, jstring lang_str, jboolean clean_style) {
    auto * h = reinterpret_cast<AsrHandle *>(ptr);
    if (h == nullptr || pcm_arr == nullptr) {
        set_last_error("Invalid ASR handle or PCM array");
        return nullptr;
    }
    const jsize n_samples = env->GetArrayLength(pcm_arr);
    if (n_samples <= 0) {
        return env->NewStringUTF("");
    }

    std::vector<float> pcm(static_cast<size_t>(n_samples));
    env->GetFloatArrayRegion(pcm_arr, 0, n_samples, pcm.data());
    if (env->ExceptionCheck()) {
        return nullptr;
    }

    const std::string lang = from_jstring(env, lang_str);

    std::lock_guard<std::mutex> lock(h->mtx);
    h->abort_flag.store(false, std::memory_order_relaxed);

    transcribe_run_params rp{};
    transcribe_run_params_init(&rp);
    rp.task = TRANSCRIBE_TASK_TRANSCRIBE;
    rp.timestamps = TRANSCRIBE_TIMESTAMPS_NONE;
    rp.language = (lang.empty() || lang == "auto") ? nullptr : lang.c_str();
    rp.transcript_style = clean_style ? TRANSCRIBE_TRANSCRIPT_STYLE_CLEAN : TRANSCRIBE_TRANSCRIPT_STYLE_VERBATIM;

    const transcribe_status st = transcribe_run(h->session, pcm.data(), static_cast<int>(n_samples), &rp);
    // Explicitly release intermediate native PCM buffer immediately after inference
    std::vector<float>().swap(pcm);
    if (st != TRANSCRIBE_OK) {
        if (h->abort_flag.load(std::memory_order_relaxed)) {
            set_last_error("TRANSCRIBE_ABORTED");
            LOGI("ASR transcription aborted by caller");
        } else {
            const std::string err = std::string("transcribe_run failed: ") + transcribe_status_string(st);
            set_last_error(err);
            LOGE("%s", err.c_str());
        }
        return nullptr;
    }

    const char * text = transcribe_full_text(h->session);
    clear_last_error();
    return new_jstring_from_utf8(env, text != nullptr ? text : "");
}

JNIEXPORT jlong JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeLoadVadFd(
        JNIEnv *, jclass, jint fd, jlong offset, jlong length) {
    transcribe_model_load_params lp{};
    transcribe_model_load_params_init(&lp);
    lp.backend = TRANSCRIBE_BACKEND_CPU;

    transcribe_model * model = nullptr;
    const transcribe_status st = transcribe_model_load_fd(
        fd, static_cast<uint64_t>(offset), static_cast<uint64_t>(length), &lp, &model);
    if (st != TRANSCRIBE_OK || model == nullptr) {
        set_last_error(std::string("VAD FD load failed: ") + transcribe_status_string(st));
        LOGE("VAD FD load failed: %s", transcribe_status_string(st));
        return 0;
    }
    return create_vad_handle(model);
}

JNIEXPORT jlong JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeLoadVadFile(
        JNIEnv * env, jclass, jstring path_str) {
    const std::string path = from_jstring(env, path_str);
    transcribe_model_load_params lp{};
    transcribe_model_load_params_init(&lp);
    lp.backend = TRANSCRIBE_BACKEND_CPU;

    transcribe_model * model = nullptr;
    const transcribe_status st = transcribe_model_load_file(path.c_str(), &lp, &model);
    if (st != TRANSCRIBE_OK || model == nullptr) {
        set_last_error(std::string("VAD file load failed: ") + transcribe_status_string(st));
        LOGE("VAD file load failed: %s", transcribe_status_string(st));
        return 0;
    }
    return create_vad_handle(model);
}

JNIEXPORT void JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeUnloadVad(JNIEnv *, jclass, jlong ptr) {
    auto * h = reinterpret_cast<VadHandle *>(ptr);
    if (h == nullptr) return;
    {
        std::lock_guard<std::mutex> lock(h->mtx);
        if (h->session != nullptr) {
            transcribe_vad_session_free(h->session);
            h->session = nullptr;
        }
        if (h->model != nullptr) {
            transcribe_model_free(h->model);
            h->model = nullptr;
        }
    }
    delete h;
    trim_native_heaps();
}

JNIEXPORT void JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeVadReset(JNIEnv *, jclass, jlong ptr) {
    auto * h = reinterpret_cast<VadHandle *>(ptr);
    if (h == nullptr || h->session == nullptr) return;
    std::lock_guard<std::mutex> lock(h->mtx);
    transcribe_vad_stream_reset(h->session);
}

JNIEXPORT jlong JNICALL
Java_com_edvan_falat_engine_NativeTranscribeEngine_nativeVadFeedChunk(
        JNIEnv * env, jclass, jlong ptr, jfloatArray pcm_arr, jfloat threshold) {
    auto * h = reinterpret_cast<VadHandle *>(ptr);
    if (h == nullptr || h->session == nullptr || pcm_arr == nullptr) {
        return 0;
    }
    const jsize n_samples = env->GetArrayLength(pcm_arr);
    if (n_samples <= 0) {
        return 0;
    }
    std::vector<float> pcm(static_cast<size_t>(n_samples));
    env->GetFloatArrayRegion(pcm_arr, 0, n_samples, pcm.data());
    if (env->ExceptionCheck()) {
        return 0;
    }

    std::lock_guard<std::mutex> lock(h->mtx);
    const transcribe_status st = transcribe_vad_stream_feed(h->session, pcm.data(), static_cast<int>(n_samples));
    if (st != TRANSCRIBE_OK) {
        return -1;
    }

    transcribe_vad_result res{};
    transcribe_vad_result_init(&res);
    if (transcribe_vad_get_result(h->session, &res) != TRANSCRIBE_OK) {
        return -1;
    }
    const float * probs = transcribe_vad_probs(h->session);
    int speech_frames = 0;
    if (probs != nullptr) {
        for (int i = 0; i < res.n_probs; ++i) {
            if (probs[i] >= threshold) {
                ++speech_frames;
            }
        }
    }
    const uint64_t packed =
        (static_cast<uint64_t>(static_cast<uint32_t>(res.n_probs)) << 32) |
        static_cast<uint64_t>(static_cast<uint32_t>(speech_frames));
    return static_cast<jlong>(packed);
}

}  // extern "C"
