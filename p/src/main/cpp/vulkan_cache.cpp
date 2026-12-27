#include <vulkan/vulkan.h>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>

struct CacheHeader {
    uint32_t magic = 0x50533243;
    uint32_t version = 1;
    uint32_t dataSize;
    uint32_t checksum;
    uint8_t driverUUID[VK_UUID_SIZE];
};

static uint32_t fnv1a(const uint8_t* data, size_t len) {
    uint32_t h = 2166136261u;
    for (size_t i = 0; i < len; ++i) {
        h ^= data[i];
        h *= 16777619u;
    }
    return h;
}

VkPipelineCache ps2_load_pipeline_cache(
        VkDevice dev, const VkPhysicalDeviceProperties& props, const char* path) {
    std::vector<uint8_t> initial;
    if (FILE* f = fopen(path, "rb")) {
        CacheHeader h;
        if (fread(&h, sizeof(h), 1, f) == 1 &&
            h.magic == 0x50533243 && h.version == 1 &&
            memcmp(h.driverUUID, props.pipelineCacheUUID, VK_UUID_SIZE) == 0) {
            initial.resize(h.dataSize);
            if (fread(initial.data(), 1, h.dataSize, f) == h.dataSize &&
                fnv1a(initial.data(), h.dataSize) == h.checksum) {
                // valid
            } else {
                initial.clear();
            }
        }
        fclose(f);
    }
    VkPipelineCacheCreateInfo ci{ VK_STRUCTURE_TYPE_PIPELINE_CACHE_CREATE_INFO };
    ci.initialDataSize = initial.size();
    ci.pInitialData = initial.empty() ? nullptr : initial.data();
    VkPipelineCache cache = VK_NULL_HANDLE;
    vkCreatePipelineCache(dev, &ci, nullptr, &cache);
    return cache;
}

void ps2_save_pipeline_cache(
        VkDevice dev, VkPipelineCache cache,
        const VkPhysicalDeviceProperties& props, const char* path) {
    size_t sz = 0;
    vkGetPipelineCacheData(dev, cache, &sz, nullptr);
    if (sz == 0) return;

    size_t oldSize = 0;
    if (FILE* chk = fopen(path, "rb")) {
        CacheHeader h;
        if (fread(&h, sizeof(h), 1, chk) == 1) oldSize = h.dataSize;
        fclose(chk);
    }
    if (oldSize == sz) return;

    std::vector<uint8_t> data(sz);
    vkGetPipelineCacheData(dev, cache, &sz, data.data());

    CacheHeader h;
    h.dataSize = (uint32_t)sz;
    h.checksum = fnv1a(data.data(), sz);
    memcpy(h.driverUUID, props.pipelineCacheUUID, VK_UUID_SIZE);

    std::string tmp = std::string(path) + ".tmp";
    if (FILE* f = fopen(tmp.c_str(), "wb")) {
        fwrite(&h, sizeof(h), 1, f);
        fwrite(data.data(), 1, sz, f);
        fclose(f);
        rename(tmp.c_str(), path);
    }
}
