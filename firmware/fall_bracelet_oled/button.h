// SW2: taps and holds, decoded by a non-blocking state machine driven by update(now).
//
//   tap         = press released before SHORT_PRESS_MAX_MS
//   single tap  -> Short, emitted only after DOUBLE_TAP_GAP_MS passes with no second press
//   double tap  -> DoubleTap: the second press starts within DOUBLE_TAP_GAP_MS of the first
//                  release and is itself a tap
//   fresh hold  -> SosTick at SOS_HOLD_MS, Sos on release between SOS_HOLD_MS and
//                  SOS_HOLD_MAX_MS (only with zero taps right before the press)
//   tap + hold  -> OffTick 1 s before OFF_HOLD_MS, then Off at OFF_HOLD_MS of the second
//                  press, while still held (only with exactly one tap right before it)
//
// A fresh hold can never turn into Off, and a tap + hold can never turn into Sos.
#pragma once
#include <stdint.h>

enum class ButtonEvent : uint8_t {
  None,
  Short,      // single tap, once the double-tap window has closed: status check
  DoubleTap,  // two quick taps: cancel a fall countdown
  SosTick,    // fresh press held SOS_HOLD_MS: "release now for SOS"
  Sos,        // fresh press released between SOS_HOLD_MS and SOS_HOLD_MAX_MS
  OffTick,    // tap + hold, 1 s before Off: "about to switch off"
  Off,        // tap + hold for OFF_HOLD_MS: soft off (fires while still held)
};

namespace button {
// ignoreUntilReleased: the press that woke the chip shouldn't count as a new press.
void begin(bool ignoreUntilReleased);
ButtonEvent update(uint32_t now);
bool isDown();
}  // namespace button
