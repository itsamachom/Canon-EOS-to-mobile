#pragma once
#include <cstddef>
#include <cstdint>
#include <functional>
#include <vector>
/** Original bounded UVC payload assembler, shared by Android and host tests. */
class UvcFrame {
  std::vector<uint8_t> bytes;
  size_t limit, expected;
  bool jpeg, damaged = false, first = true, finished = false;
  int fid = -1;
  std::function<void(const uint8_t *, size_t)> deliver;
  void finish() {
    if (!damaged && !finished && !bytes.empty()) {
      size_t n = bytes.size();
      if (jpeg) {
        while (n > 2 && (bytes[n - 2] != 0xff || bytes[n - 1] != 0xd9))
          --n;
        if (n > 2 && bytes[0] == 0xff && bytes[1] == 0xd8)
          deliver(bytes.data(), n);
      } else if (n == expected)
        deliver(bytes.data(), n);
    }
    bytes.clear();
    finished = true;
  }

public:
  UvcFrame(size_t maxFrame, bool mjpeg, size_t rawBytes,
           std::function<void(const uint8_t *, size_t)> output)
      : limit(maxFrame), expected(rawBytes), jpeg(mjpeg), deliver(output) {
    bytes.reserve(maxFrame);
  }
  void damage() {
    damaged = true;
    bytes.clear();
  }
  void packet(const uint8_t *data, size_t n) {
    if (n == 0)
      return;
    if (n < 2 || data[0] < 2 || data[0] > n) {
      damage();
      return;
    }
    int id = data[1] & 1;
    size_t head = data[0];
    if (id != fid) {
      if (fid >= 0)
        finish();
      fid = id;
      bytes.clear();
      finished = false;
      damaged = first && !jpeg;
      first = false;
    }
    if (data[1] & 0x40) {
      damage();
      return;
    }
    if (!damaged && !finished) {
      if (n - head > limit - bytes.size())
        damage();
      else
        bytes.insert(bytes.end(), data + head, data + n);
    }
    if (data[1] & 2)
      finish();
  }
};
