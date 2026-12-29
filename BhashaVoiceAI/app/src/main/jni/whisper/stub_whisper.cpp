#include "stub_whisper.h"
#include <cmath>
#include <cstring>
#include <thread>

namespace whisper {

struct Context {
    bool initialized = false;
    std::string language = "en";
    std::string buffer;
    std::string accumulated;
};

Context* whisper_init(const char* model_path) {
    (void)model_path;
    auto* ctx = new Context();
    ctx->initialized = true;
    return ctx;
}

void whisper_free(Context* ctx) { delete ctx; }

void whisper_set_language(Context* ctx, const char* lang) {
    if (ctx) ctx->language = lang ? lang : "en";
}

void whisper_feed_pcm(Context* ctx, const float* samples, int n) {
    if (!ctx || !ctx->initialized) return;
    // Simple energy-based placeholder: if audio has energy, emit a placeholder phrase
    double energy = 0.0;
    for (int i = 0; i < n; ++i) energy += samples[i] * samples[i];
    energy = std::sqrt(energy / std::max(1, n));
    if (energy > 0.01) {
        ctx->buffer = "[speech detected] ";
    } else {
        ctx->buffer = "";
    }
}

std::string whisper_process(Context* ctx) {
    if (!ctx) return "";
    std::string out = ctx->buffer;
    if (!out.empty()) ctx->accumulated += out + " ";
    ctx->buffer.clear();
    return out;
}

std::string whisper_partial(Context* ctx) {
    if (!ctx) return "";
    return ctx->accumulated.empty() ? ctx->buffer : ctx->accumulated;
}

void whisper_reset(Context* ctx) {
    if (ctx) { ctx->buffer.clear(); ctx->accumulated.clear(); }
}

} // namespace whisper
