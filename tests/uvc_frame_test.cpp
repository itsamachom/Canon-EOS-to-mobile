#include "../app/src/main/cpp/uvc_frame.h"
#include <cassert>
#include <iostream>
#include <random>
int main() {
  int delivered = 0;
  std::vector<uint8_t> last;
  auto sink = [&](const uint8_t *p, size_t n) {
    delivered++;
    last.assign(p, p + n);
  };
  UvcFrame jpeg(64, true, 0, sink);
  const uint8_t first[] = {2, 0, 0xff, 0xd8, 1, 2},
                end[] = {2, 2, 3, 0xff, 0xd9};
  jpeg.packet(first, sizeof first);
  jpeg.packet(end, sizeof end);
  assert(delivered == 1 && last.size() == 7);
  jpeg.packet(end, sizeof end);
  assert(delivered == 1); // duplicate EOF
  const uint8_t corrupt[] = {2, 0x41, 0xff, 0xd8, 0xff, 0xd9};
  jpeg.packet(corrupt, sizeof corrupt);
  jpeg.packet(end, sizeof end);
  assert(delivered == 1);
  jpeg.packet(first, sizeof first);
  jpeg.damage();
  jpeg.packet(end, sizeof end);
  assert(delivered == 1);
  const uint8_t good[] = {2, 3, 0xff, 0xd8, 0xff, 0xd9};
  jpeg.packet(good, sizeof good);
  assert(delivered == 2); // next FID recovers
  std::vector<uint8_t> large(100, 7);
  large[0] = 2;
  large[1] = 0;
  jpeg.packet(large.data(), large.size());
  jpeg.packet(end, sizeof end);
  assert(delivered == 2); // overflow
  const uint8_t malformed[] = {8, 1};
  jpeg.packet(malformed, sizeof malformed);
  jpeg.packet(good, sizeof good);
  assert(delivered == 3); // subsequent fid
  const uint8_t noEof[] = {2, 0, 0xff, 0xd8, 0xff, 0xd9};
  jpeg.packet(noEof, sizeof noEof);
  jpeg.packet(good, sizeof good);
  assert(delivered == 5); // FID can close a complete JPEG
  UvcFrame raw(8, false, 8, sink);
  uint8_t r[] = {2, 0, 1, 2, 3, 4, 5, 6, 7, 8};
  raw.packet(r, sizeof r);
  r[1] = 3;
  raw.packet(r, sizeof r);
  assert(delivered == 6 &&
         last.size() == 8); // skip unsynchronised initial raw frame
  r[1] = 0;
  raw.packet(r, 6);
  r[1] = 2;
  raw.packet(r, 2);
  assert(delivered == 6); // partial raw EOF
  std::mt19937 gen(600);
  UvcFrame fuzz(1024, true, 0, [](const uint8_t *, size_t) {});
  for (int n = 0; n < 10000; n++) {
    std::vector<uint8_t> packet(gen() % 2048);
    for (auto &v : packet)
      v = gen();
    fuzz.packet(packet.data(), packet.size());
  }
  std::cout << "PASS: UVC payload assembly, FID/EOF, error/overflow recovery, "
               "YUY2 sync; 10000 fuzz packets (ASan/UBSan host)\n";
}
