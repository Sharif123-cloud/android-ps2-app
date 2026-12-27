#include <oboe/Oboe.h>
#include <atomic>
#include <cstring>
#include <mutex>

static constexpr uint32_t kRingFrames = 4096;
static constexpr uint32_t kRingMask   = kRingFrames - 1;
static constexpr uint32_t kChannels   = 2;
static int16_t g_ring[kRingFrames * kChannels];
static std::atomic<uint32_t> g_writePos{0};
static std::atomic<uint32_t> g_readPos{0};

void audio_push(const int16_t* frames, size_t nFrames) {
    uint32_t w = g_writePos.load(std::memory_order_relaxed);
    uint32_t r = g_readPos.load(std::memory_order_acquire);
    uint32_t used = (w - r) & kRingMask;
    uint32_t freeSlots = (kRingFrames - 1) - used;
    if (nFrames > freeSlots) nFrames = freeSlots;
    for (size_t i = 0; i < nFrames; ++i) {
        uint32_t idx = (w + (uint32_t)i) & kRingMask;
        g_ring[idx * kChannels + 0] = frames[i * 2 + 0];
        g_ring[idx * kChannels + 1] = frames[i * 2 + 1];
    }
    g_writePos.store(w + (uint32_t)nFrames, std::memory_order_release);
}

class AudioCallback : public oboe::AudioStreamDataCallback {
public:
    oboe::DataCallbackResult onAudioReady(
            oboe::AudioStream*, void* audioData, int32_t numFrames) override {
        auto* out = static_cast<int16_t*>(audioData);
        uint32_t r = g_readPos.load(std::memory_order_relaxed);
        uint32_t w = g_writePos.load(std::memory_order_acquire);
        uint32_t avail = (w - r) & kRingMask;
        uint32_t n = avail < (uint32_t)numFrames ? avail : (uint32_t)numFrames;
        for (uint32_t i = 0; i < n; ++i) {
            uint32_t idx = (r + i) & kRingMask;
            out[i * 2 + 0] = g_ring[idx * kChannels + 0];
            out[i * 2 + 1] = g_ring[idx * kChannels + 1];
        }
        if (n < (uint32_t)numFrames)
            std::memset(out + n * 2, 0, (numFrames - n) * 2 * sizeof(int16_t));
        g_readPos.store(r + n, std::memory_order_release);
        return oboe::DataCallbackResult::Continue;
    }
};

static std::shared_ptr<oboe::AudioStream> g_stream;
static AudioCallback g_cb;
static std::mutex g_audioMu;

bool audio_start(int sampleRate) {
    std::lock_guard<std::mutex> lk(g_audioMu);
    if (g_stream) return true;
    oboe::AudioStreamBuilder b;
    b.setDirection(oboe::Direction::Output)
     ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
     ->setSharingMode(oboe::SharingMode::Exclusive)
     ->setFormat(oboe::AudioFormat::I16)
     ->setChannelCount(kChannels)
     ->setSampleRate(sampleRate)
     ->setDataCallback(&g_cb);
    oboe::Result r = b.openStream(g_stream);
    if (r != oboe::Result::OK) return false;
    return g_stream->requestStart() == oboe::Result::OK;
}

void audio_stop() {
    std::lock_guard<std::mutex> lk(g_audioMu);
    if (!g_stream) return;
    g_stream->requestStop();
    g_stream->close();
    g_stream.reset();
}
