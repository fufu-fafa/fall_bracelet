#include "button.h"

#include <Arduino.h>

#include "config.h"

namespace {
constexpr uint32_t OFF_WARN_MS = OFF_HOLD_MS - 1000;  // OffTick, 1 s before Off

bool stable = false;  // debounced: true = pressed
bool lastRaw = false;
uint32_t rawChangedAt = 0;

uint32_t pressedAt = 0;
uint8_t pressTaps = 0;    // taps right before the current press (0 or 1)
bool tapPending = false;  // a tap was released; waiting to see if a second press follows
uint32_t tapReleasedAt = 0;
bool sosTicked = false, offTicked = false, offFired = false, ignoring = false;
}  // namespace

namespace button {

void begin(bool ignoreUntilReleased) {
  pinMode(PIN_BUTTON, INPUT_PULLUP);
  stable = lastRaw = digitalRead(PIN_BUTTON) == LOW;
  ignoring = ignoreUntilReleased && stable;
  tapPending = false;
  pressTaps = 0;
}

bool isDown() { return digitalRead(PIN_BUTTON) == LOW; }

ButtonEvent update(uint32_t now) {
  bool raw = isDown();
  if (raw != lastRaw) {
    lastRaw = raw;
    rawChangedAt = now;
  }

  // A lone tap becomes Short once the double-tap window closes. Hold off while the button
  // reads down: that may be the second press still being debounced.
  if (tapPending && !stable && !raw && now - tapReleasedAt > DOUBLE_TAP_GAP_MS) {
    tapPending = false;
    return ButtonEvent::Short;
  }

  if (raw != stable && now - rawChangedAt >= DEBOUNCE_MS) {
    stable = raw;

    if (stable) {  // ---- press
      pressedAt = now;
      sosTicked = offTicked = offFired = false;
      pressTaps = 0;
      if (ignoring) return ButtonEvent::None;
      if (tapPending) {
        tapPending = false;
        // rawChangedAt is when this press physically started (before debouncing).
        if (rawChangedAt - tapReleasedAt <= DOUBLE_TAP_GAP_MS) {
          pressTaps = 1;
        } else {
          return ButtonEvent::Short;  // loop ran late: the earlier tap was a lone one
        }
      }
      return ButtonEvent::None;
    }

    // ---- release
    if (ignoring) {
      ignoring = false;
      return ButtonEvent::None;
    }
    uint32_t held = now - pressedAt;
    if (pressTaps == 0) {
      if (held < SHORT_PRESS_MAX_MS) {
        tapPending = true;
        tapReleasedAt = now;
        return ButtonEvent::None;
      }
      if (held >= SOS_HOLD_MS && held < SOS_HOLD_MAX_MS) return ButtonEvent::Sos;
      return ButtonEvent::None;  // 0.3–2 s and >= 4 s do nothing
    }
    // pressTaps == 1
    if (held < SHORT_PRESS_MAX_MS) return ButtonEvent::DoubleTap;
    return ButtonEvent::None;  // tap + hold let go before Off (or after it fired)
  }

  if (stable && !ignoring) {  // ---- still held
    uint32_t held = now - pressedAt;
    if (pressTaps == 0) {
      if (!sosTicked && held >= SOS_HOLD_MS) {
        sosTicked = true;
        return ButtonEvent::SosTick;
      }
    } else {
      if (!offTicked && held >= OFF_WARN_MS) {
        offTicked = true;
        return ButtonEvent::OffTick;
      }
      if (!offFired && held >= OFF_HOLD_MS) {
        offFired = true;
        return ButtonEvent::Off;
      }
    }
  }
  return ButtonEvent::None;
}

}  // namespace button
