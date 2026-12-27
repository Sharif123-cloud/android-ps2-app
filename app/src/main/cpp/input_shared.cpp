#include <jni.h>
#include <android/sharedmem.h>
#include <dlfcn.h>
#include <sys/mman.h>
#include <unistd.h>
#include <atomic>
#include <cstdint>

struct InputState {
    uint32_t buttons[16];
    float lx, ly, rx, ry;
    std::atomic<uint32_t> seq;
};

static InputState* g_input = nullptr;
static int g_inputFd = -1;

int input_attach(JNIEnv* env, jobject jSharedMemory) {
    using DupFromJava = int (*)(JNIEnv*, jobject);
    auto dupFromJava = reinterpret_cast<DupFromJava>(
            dlsym(RTLD_DEFAULT, "ASharedMemory_dupFromJava"));
    if (!dupFromJava) return -1;
    g_inputFd = dupFromJava(env, jSharedMemory);
    if (g_inputFd < 0) return -1;
    size_t sz = ASharedMemory_getSize(g_inputFd);
    if (sz < sizeof(InputState)) return -2;
    void* p = mmap(nullptr, sizeof(InputState),
                   PROT_READ | PROT_WRITE, MAP_SHARED, g_inputFd, 0);
    if (p == MAP_FAILED) return -3;
    g_input = static_cast<InputState*>(p);
    return 0;
}

void input_detach() {
    if (g_input) {
        munmap(g_input, sizeof(InputState));
        g_input = nullptr;
    }
    if (g_inputFd >= 0) {
        close(g_inputFd);
        g_inputFd = -1;
    }
}

void input_read(uint32_t outButtons[16], float* lx, float* ly,
                float* rx, float* ry) {
    if (!g_input) {
        for (int i = 0; i < 16; ++i) outButtons[i] = 0;
        *lx = *ly = *rx = *ry = 0.0f;
        return;
    }
    g_input->seq.load(std::memory_order_acquire);
    for (int i = 0; i < 16; ++i) outButtons[i] = g_input->buttons[i];
    *lx = g_input->lx; *ly = g_input->ly;
    *rx = g_input->rx; *ry = g_input->ry;
}
