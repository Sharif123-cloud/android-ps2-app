#include <libchdr/chd.h>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>
#include <cstring>
#include <cstdio>
#include <mutex>
#include <vector>

static constexpr uint32_t kSectorSize = 2048;

struct Disc {
    int fd = -1;
    bool isChd = false;
    chd_file* chd = nullptr;
    uint32_t hunkBytes = 0;
    uint32_t totalHunks = 0;
    std::mutex lock;
    std::vector<uint8_t> hunkCache;
    uint32_t cachedHunk = ~0u;

    ~Disc() {
        if (chd) chd_close(chd);
        if (fd >= 0) close(fd);
    }
};

Disc* disc_open(const char* path) {
    auto* d = new Disc();
    d->fd = open(path, O_RDONLY);
    if (d->fd < 0) {
        delete d;
        return nullptr;
    }

    char magic[8];
    if (pread(d->fd, magic, 8, 0) == 8 && memcmp(magic, "MComprHD", 8) == 0) {
        close(d->fd);
        d->fd = -1;
        if (chd_open(path, CHD_OPEN_READ, nullptr, &d->chd) != CHDERR_OK) {
            delete d;
            return nullptr;
        }
        const chd_header* h = chd_get_header(d->chd);
        d->hunkBytes = h->hunkbytes;
        d->totalHunks = (uint32_t)h->totalhunks;
        d->hunkCache.resize(d->hunkBytes);
        d->isChd = true;
    }
    return d;
}

void disc_close(Disc* d) {
    delete d;
}

int disc_read_sector(Disc* d, uint32_t lba, uint8_t* out) {
    if (!d->isChd) {
        ssize_t n = pread(d->fd, out, kSectorSize, (off_t)lba * kSectorSize);
        return n == kSectorSize ? 0 : -1;
    }
    std::lock_guard<std::mutex> g(d->lock);
    off_t byteOffset = (off_t)lba * kSectorSize;
    uint32_t hunkIdx = (uint32_t)(byteOffset / d->hunkBytes);
    uint32_t inHunk = (uint32_t)(byteOffset % d->hunkBytes);
    if (hunkIdx >= d->totalHunks) return -1;

    if (hunkIdx != d->cachedHunk) {
        if (chd_read(d->chd, hunkIdx, d->hunkCache.data(), nullptr) != CHDERR_OK)
            return -2;
        d->cachedHunk = hunkIdx;
    }
    memcpy(out, d->hunkCache.data() + inHunk, kSectorSize);
    return 0;
}

int disc_read_serial(Disc* d, char* out, size_t outLen) {
    uint8_t sector[kSectorSize];
    if (disc_read_sector(d, 16, sector) != 0) return -1;
    const char* p = (const char*)memmem(sector, kSectorSize, "BOOT2", 5);
    if (!p) return -2;
    const char* eq = (const char*)memchr(p, '=', kSectorSize - (p - (const char*)sector));
    if (!eq) return -3;
    const char* s = strchr(eq, '\\');
    if (!s) s = strchr(eq, ':');
    if (!s) s = eq + 1;
    else s += 1;
    size_t slen = 0;
    while (s[slen] && s[slen] != ';' && slen < 20) ++slen;
    if (slen < 10) return -4;
    char buf[32] = {0};
    int o = 0;
    for (size_t i = 0; i < slen && o < 31; ++i) {
        char c = s[i];
        if (c == '_') buf[o++] = '-';
        else if (c == '.') { /* skip */ }
        else buf[o++] = c;
    }
    buf[o] = 0;
    strncpy(out, buf, outLen - 1);
    out[outLen - 1] = 0;
    return 0;
}
