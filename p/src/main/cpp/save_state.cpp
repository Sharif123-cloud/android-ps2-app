#include <zstd.h>
#include <cstdio>
#include <vector>

static constexpr size_t kChunk = 128 * 1024;

struct ZstdWriter {
    FILE* fp = nullptr;
    ZSTD_CStream* cs = nullptr;
    bool open(const char* path) {
        fp = fopen(path, "wb");
        if (!fp) return false;
        cs = ZSTD_createCStream();
        return cs && !ZSTD_isError(ZSTD_initCStream(cs, 3));
    }
    void write(const void* data, size_t len) {
        ZSTD_inBuffer in{ data, len, 0 };
        std::vector<uint8_t> out(kChunk);
        while (in.pos < in.size) {
            ZSTD_outBuffer ob{ out.data(), out.size(), 0 };
            ZSTD_compressStream(cs, &ob, &in);
            fwrite(out.data(), 1, ob.pos, fp);
        }
    }
    void close() {
        std::vector<uint8_t> out(kChunk);
        ZSTD_outBuffer ob{ out.data(), out.size(), 0 };
        ZSTD_endStream(cs, &ob);
        fwrite(out.data(), 1, ob.pos, fp);
        ZSTD_freeCStream(cs);
        fclose(fp);
        cs = nullptr;
        fp = nullptr;
    }
};

struct ZstdReader {
    FILE* fp = nullptr;
    ZSTD_DStream* ds = nullptr;
    std::vector<uint8_t> inBuf;
    size_t inStart = 0, inEnd = 0;
    bool eof = false;

    bool open(const char* path) {
        fp = fopen(path, "rb");
        if (!fp) return false;
        ds = ZSTD_createDStream();
        if (!ds) {
            fclose(fp);
            fp = nullptr;
            return false;
        }
        ZSTD_initDStream(ds);
        inBuf.resize(kChunk);
        return true;
    }
    ssize_t read(void* dst, size_t len) {
        ZSTD_outBuffer out{ dst, len, 0 };
        while (out.pos < out.size && !eof) {
            if (inStart == inEnd) {
                size_t n = fread(inBuf.data(), 1, inBuf.size(), fp);
                inStart = 0;
                inEnd = n;
                if (n == 0) {
                    eof = true;
                    break;
                }
            }
            ZSTD_inBuffer in{ inBuf.data(), inEnd, inStart };
            size_t ret = ZSTD_decompressStream(ds, &out, &in);
            if (ZSTD_isError(ret)) return -1;
            inStart = in.pos;
        }
        return (ssize_t)out.pos;
    }
    void close() {
        if (ds) ZSTD_freeDStream(ds);
        if (fp) fclose(fp);
        ds = nullptr;
        fp = nullptr;
    }
};

using SaveChunkFn = const void* (*)(void* ctx, size_t* len);
using LoadChunkFn = size_t (*)(void* ctx, const void* data, size_t len);

extern "C" int save_state_write(const char* path, SaveChunkFn next, void* ctx) {
    ZstdWriter w;
    if (!w.open(path)) return -1;
    size_t len;
    while (const void* p = next(ctx, &len)) {
        if (len == 0) break;
        w.write(p, len);
    }
    w.close();
    return 0;
}

extern "C" int save_state_read(const char* path, LoadChunkFn push, void* ctx) {
    ZstdReader r;
    if (!r.open(path)) return -1;
    std::vector<uint8_t> buf(kChunk);
    while (true) {
        ssize_t n = r.read(buf.data(), buf.size());
        if (n < 0) {
            r.close();
            return -2;
        }
        if (n == 0) break;
        if (push(ctx, buf.data(), (size_t)n) != (size_t)n) {
            r.close();
            return -3;
        }
    }
    r.close();
    return 0;
}
