#include "uvc_frame.h"
#include <array>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <jni.h>
#include <linux/usbdevice_fs.h>
#include <new>
#include <poll.h>
#include <sys/ioctl.h>
#include <unistd.h>
namespace {
struct Handle {
  int fd;
  std::atomic<bool> stopped{false};
  explicit Handle(int f) : fd(f) {}
  ~Handle() { close(fd); }
};
void error(JNIEnv *env, const char *text) {
  jclass c = env->FindClass("java/io/IOException");
  if (c)
    env->ThrowNew(c, text);
}
struct Transfer {
  usbdevfs_urb *urb = nullptr;
  std::vector<uint8_t> buffer;
  bool pending = false;
  ~Transfer() { free(urb); }
};
using Clock = std::chrono::steady_clock;
} // namespace
extern "C" JNIEXPORT jlong JNICALL
Java_art_photoui_companion_UvcNative_create(JNIEnv *env, jclass, jint fd) {
  int owned = dup(fd);
  if (owned < 0) {
    error(env, "Cannot duplicate granted USB fd");
    return 0;
  }
  Handle *handle = new (std::nothrow) Handle(owned);
  if (!handle) {
    close(owned);
    error(env, "UVC handle allocation failed");
    return 0;
  }
  return reinterpret_cast<jlong>(handle);
}
extern "C" JNIEXPORT void JNICALL
Java_art_photoui_companion_UvcNative_stop(JNIEnv *, jclass, jlong ptr) {
  if (ptr)
    reinterpret_cast<Handle *>(ptr)->stopped = true;
}
extern "C" JNIEXPORT void JNICALL
Java_art_photoui_companion_UvcNative_destroy(JNIEnv *, jclass, jlong ptr) {
  delete reinterpret_cast<Handle *>(ptr);
}
extern "C" JNIEXPORT jint JNICALL Java_art_photoui_companion_UvcNative_run(
    JNIEnv *env, jclass, jlong ptr, jint endpoint, jint kind, jint packet,
    jint payload, jint maxFrame, jint encoding, jint expected,
    jobject sink) try {
  auto *h = reinterpret_cast<Handle *>(ptr);
  if (!h || !sink || (kind != 1 && kind != 2) || !(endpoint & 128) ||
      endpoint > 255 || packet < 1 || packet > 3072 || payload < 1 ||
      payload > 1024 * 1024 || maxFrame < 1 || maxFrame > 8 * 1024 * 1024 ||
      (encoding != 0 && encoding != 1) || expected < 1 ||
      expected > 8 * 1024 * 1024) {
    error(env, "Invalid UVC transport bounds");
    return -1;
  }
  constexpr int isoPackets = 16, queue = 8;
  std::array<Transfer, queue> transfers;
  jclass clazz = env->GetObjectClass(sink);
  jmethodID callback = env->GetMethodID(clazz, "frame", "([B)V");
  if (!callback)
    return -1;
  auto lastFrame = Clock::now();
  bool failed = false;
  int result = 0;
  char failure[256] = {};
  auto setFailure = [&](const char *text, bool withErrno = false) {
    if (withErrno)
      std::snprintf(failure, sizeof(failure), "%s: %s", text, strerror(errno));
    else
      std::snprintf(failure, sizeof(failure), "%s", text);
  };
  UvcFrame assembler(
      static_cast<size_t>(maxFrame), encoding == 0,
      static_cast<size_t>(expected), [&](const uint8_t *data, size_t size) {
        if (h->stopped || env->ExceptionCheck())
          return;
        jbyteArray b = env->NewByteArray(static_cast<jsize>(size));
        if (!b) {
          failed = true;
          return;
        }
        env->SetByteArrayRegion(b, 0, static_cast<jsize>(size),
                                reinterpret_cast<const jbyte *>(data));
        env->CallVoidMethod(sink, callback, b);
        env->DeleteLocalRef(b);
        lastFrame = Clock::now();
        if (env->ExceptionCheck())
          failed = true;
      });
  int pending = 0;
  for (auto &transfer : transfers) {
    size_t extra =
        kind == 1 ? isoPackets * sizeof(usbdevfs_iso_packet_desc) : 0;
    transfer.urb =
        static_cast<usbdevfs_urb *>(calloc(1, sizeof(usbdevfs_urb) + extra));
    if (!transfer.urb) {
      failed = true;
      setFailure("UVC URB allocation failed");
      break;
    }
    transfer.buffer.resize(kind == 1 ? packet * isoPackets : payload);
    auto *u = transfer.urb;
    u->type = kind == 1 ? USBDEVFS_URB_TYPE_ISO : USBDEVFS_URB_TYPE_BULK;
    u->endpoint = endpoint;
    u->buffer = transfer.buffer.data();
    u->buffer_length = static_cast<int>(transfer.buffer.size());
    u->usercontext = &transfer;
    if (kind == 1) {
      u->flags = USBDEVFS_URB_ISO_ASAP;
      u->number_of_packets = isoPackets;
      for (int i = 0; i < isoPackets; i++)
        u->iso_frame_desc[i].length = packet;
    }
  }
  // Allocate every transfer buffer before handing any address to the kernel.
  for (auto &transfer : transfers) {
    if (failed)
      break;
    auto *u = transfer.urb;
    if (ioctl(h->fd, USBDEVFS_SUBMITURB, u) < 0) {
      failed = true;
      setFailure("UVC submit", true);
      break;
    }
    transfer.pending = true;
    pending++;
  }
  while (!h->stopped && !failed) {
    usbdevfs_urb *done = nullptr;
    if (ioctl(h->fd, USBDEVFS_REAPURBNDELAY, &done) < 0) {
      if (errno == EINTR)
        continue;
      if (errno != EAGAIN) {
        failed = true;
        setFailure("UVC reap", true);
        break;
      }
      pollfd p{h->fd, POLLOUT, 0};
      int polled = poll(&p, 1, 40);
      if (polled < 0 && errno != EINTR) {
        failed = true;
        setFailure("UVC poll failed");
        break;
      }
      if (Clock::now() - lastFrame > std::chrono::seconds(3)) {
        result = 1;
        break;
      }
      continue;
    }
    if (!done) {
      failed = true;
      setFailure("Null UVC completion");
      break;
    }
    auto *owner = static_cast<Transfer *>(done->usercontext);
    bool valid = false;
    for (auto &t : transfers)
      if (&t == owner && t.urb == done)
        valid = true;
    if (!valid) {
      failed = true;
      setFailure("Unexpected UVC completion");
      break;
    }
    owner->pending = false;
    pending--;
    if (done->status != 0) {
      assembler.damage();
      if (done->status == -ENODEV || done->status == -ESHUTDOWN) {
        failed = true;
        setFailure("UVC device disconnected");
        break;
      }
    }
    if (kind == 1) {
      size_t offset = 0;
      for (int i = 0; i < isoPackets; i++) {
        const auto &d = done->iso_frame_desc[i];
        if (d.status == 0 && d.actual_length <= d.length &&
            offset + d.actual_length <= owner->buffer.size())
          assembler.packet(owner->buffer.data() + offset, d.actual_length);
        else
          assembler.damage();
        offset += d.length;
      }
    } else if (done->status == 0 && done->actual_length >= 0 &&
               static_cast<size_t>(done->actual_length) <= owner->buffer.size())
      assembler.packet(owner->buffer.data(), done->actual_length);
    else
      assembler.damage();
    if (h->stopped || failed)
      break;
    done->status = 0;
    done->actual_length = 0;
    done->error_count = 0;
    if (kind == 1)
      for (int i = 0; i < isoPackets; i++) {
        done->iso_frame_desc[i].actual_length = 0;
        done->iso_frame_desc[i].status = 0;
      }
    if (ioctl(h->fd, USBDEVFS_SUBMITURB, done) < 0) {
      failed = true;
      setFailure("UVC resubmit", true);
      break;
    }
    owner->pending = true;
    pending++;
    if (Clock::now() - lastFrame > std::chrono::seconds(3)) {
      result = 1;
      break;
    }
  }
  // URB buffers must remain alive until cancellation has been reaped.
  for (auto &t : transfers)
    if (t.pending)
      ioctl(h->fd, USBDEVFS_DISCARDURB, t.urb);
  while (pending > 0) {
    usbdevfs_urb *done = nullptr;
    if (ioctl(h->fd, USBDEVFS_REAPURB, &done) < 0) {
      if (errno == EINTR)
        continue;
      break;
    }
    if (done) {
      auto *t = static_cast<Transfer *>(done->usercontext);
      for (auto &owned : transfers)
        if (&owned == t && owned.pending) {
          owned.pending = false;
          pending--;
          break;
        }
    }
  }
  if (failed && !h->stopped && !env->ExceptionCheck())
    error(env, failure[0] == 0 ? "UVC callback/allocation failure" : failure);
  return result;
} catch (const std::bad_alloc &) {
  error(env, "Native UVC buffer allocation failed");
  return -1;
}
