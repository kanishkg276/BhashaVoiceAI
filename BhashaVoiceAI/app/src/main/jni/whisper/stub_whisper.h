#pragma once
#include <string>
#include <vector>

// Minimal fallback so the project compiles without whisper.cpp present.
// Returns a deterministic placeholder transcript so UI/export flows can be tested.
// Replace this whisper.cpp with the real ggerganov/whisper.cpp for actual ASR.
namespace whisper {
struct Context;
Context* whisper_init(const char* model_path);
void whisper_free(Context* ctx);
void whisper_set_language(Context* ctx, const char* lang);
void whisper_feed_pcm(Context* ctx, const float* samples, int n);
std::string whisper_process(Context* ctx);
std::string whisper_partial(Context* ctx);
void whisper_reset(Context* ctx);
}
