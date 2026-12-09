# firmware — bracelet firmware (template)

## Purpose

Arduino sketches for the bracelet: Seeed XIAO ESP32-C3, MPU6050, vibration motor, SW2 button,
400 mAh LiPo. They implement the spec's five states, the three-phase detector, the button and
buzz patterns, the battery rules, and **alerts over BLE to the Android app** (spec option B).
The wire format is in [`../PROTOCOL.md`](../PROTOCOL.md).

## Contents

| Directory | What it is |
|---|---|
| [`fall_bracelet/`](fall_bracelet/README.md) | The bracelet firmware (XIAO ESP32-C3; also builds for an ESP32 DevKit) |
| [`fall_bracelet_oled/`](fall_bracelet_oled/README.md) | Copy of `fall_bracelet/` with a 0.96" OLED status display, DevKit / breadboard only |
| [`ble_msg_test/`](ble_msg_test/README.md) | Sensorless stand-in bracelet: type commands to send events to the app |

**`ble_protocol.h` exists in all three folders** (Arduino sketches can't include files outside
their own folder). Change them together with `app/.../ble/BleProtocol.kt` and `PROTOCOL.md`.
`fall_bracelet_oled/` also copies every other shared file.

## Build

1. Arduino IDE 2 (or `arduino-cli`), board package **esp32 by Espressif 3.x**, board
   **XIAO_ESP32C3**.
2. Libraries: **NimBLE-Arduino 2.x** (h2zero) and **Adafruit MPU6050** (pulls in Adafruit
   Unified Sensor and BusIO).
3. Open `fall_bracelet/fall_bracelet.ino` and upload.

```bash
arduino-cli compile --fqbn esp32:esp32:XIAO_ESP32C3 firmware/fall_bracelet
```

### Prototyping on an ESP32 DevKit

The sketch also builds for a classic ESP32 DevKit (ESP32-WROOM-32): pick the board
**ESP32 Dev Module** and `config.h` switches to the DevKit pins. The silkscreen "Dx" means GPIOx.

| MPU6050 | DevKit | Other parts (optional) | DevKit |
|---|---|---|---|
| VCC | 3V3 | Button to GND (10k pull-up to 3V3) | D4 |
| GND | GND | Motor transistor (or LED + resistor) | D18 |
| SDA | D21 | Battery divider | D34 |
| SCL | D22 | | |
| INT | D19 | | |
| AD0 | GND | | |

INT on D19 isn't an RTC GPIO, so in Idle only the button wakes the chip, not motion. Move INT
to D32 or D27 (and `PIN_MPU_INT` in `config.h`) if you need motion wake.

`PROTOTYPE_NO_BATTERY` is on for the DevKit build, so an empty D34 doesn't read as a flat battery; set it to 0 in `config.h` if you wire a divider there. The XIAO build always reads its real battery. If an upload won't start, hold BOOT while it connects.

### DevKit with a 0.96" I2C OLED (`fall_bracelet_oled/`)

A copy of `fall_bracelet/` that adds a 128×64 SSD1306 status display (`display.*`). The rest of
the firmware and the BLE protocol are the same, so it works with the app unchanged. Fixes to
the shared files need making in both folders.

| OLED | DevKit |
|---|---|
| VCC | 3V3 |
| GND | GND |
| SDA | D21 (with the MPU6050's SDA) |
| SCL | D22 (with the MPU6050's SCL) |

It needs the **Adafruit SSD1306** and **Adafruit GFX** libraries as well.

```bash
arduino-cli compile --fqbn esp32:esp32:esp32 firmware/fall_bracelet_oled
```

The header shows BLE link, time (once the phone has set it) and battery ("USB" with
`PROTOTYPE_NO_BATTERY`). Below it is the current state: a scrolling graph while monitoring, the
countdown after a fall, or the alert's delivery status. The graph plots total acceleration
over the last 6.4 s, from 0 g at the bottom to 4 g at the top, with dotted lines at 1 g (at
rest) and the impact threshold. The text shows the current value and the peak on screen. If the screen stays blank and the
serial port says `OLED not found`, try `OLED_ADDR` 0x3D. The bracelet keeps running without
the display. The panel draws several mA while on, so this build is for the breadboard only.

## Before trusting it

- **Pins follow the current PCB:** SW2 on D0 (GPIO2, 10 kΩ external pull-up R4), battery
  divider on D1 (GPIO3), INT on D2, motor on D3, SDA/SCL on D4/D5. A board made before the
  12 Nov GPIO swap has SW2 and the divider the other way round. SW2 and INT must stay on
  GPIO0–5 to wake the chip from deep sleep. GPIO2 is a strapping pin, so don't hold the
  button while powering on.
- **Thresholds are untuned.** Use the app's Live tab to stream and record labelled trials
  (spec test plan, step 1), then replay them through `detector.cpp` on a laptop.
- **Power.** The loop currently idles with `delay()`. Reaching the spec's 1–2 mA in
  Monitoring needs light sleep between FIFO batches with BLE modem sleep
  (`CONFIG_PM_ENABLE`, `CONFIG_BT_CTRL_MODEM_SLEEP`), which the stock Arduino core doesn't
  enable. Measure the board before quoting battery life. Remove the GY-521's power LED.
- **Idle means no BLE.** In Idle and Off the chip is in deep sleep, so the phone loses the
  link. The bracelet sends its state first and the app doesn't raise an out-of-range warning
  for those two states.

## BLE message test (`ble_msg_test/`)

A stand-in bracelet for a plain ESP32 DevKit: same BLE protocol, no sensor, so the app can be
tested by hand. Type a command on its serial port and that event goes to the app (`fall`,
`sos`, `checkin`, `lowbatt`, `cancelled`, `on`, `off`, `test`, plus `batt <pct>`,
`state <…>`, `info`). The ESP32 prints `[ACK] seq N` once the app has stored the event.

On the Pi (DevKit on `/dev/ttyUSB0`):

```bash
arduino-cli compile --fqbn esp32:esp32:esp32 ble_msg_test
arduino-cli upload --fqbn esp32:esp32:esp32 -p /dev/ttyUSB0 ble_msg_test
python3 ble_msg_test/bt_cmd.py fall          # or: picocom -b 115200 --omap crlf /dev/ttyUSB0
```

From the phone: in **Serial Bluetooth Terminal**, open Devices → Bluetooth LE, scan, and tap the
board (Android may show an older cached name for its address). Type the same commands. The
board also runs a Nordic UART service for this, next to the bracelet service, so the
FallBracelet app stays connected and acknowledges the events while you type. Everything the
board prints goes to both USB serial and the terminal. It never answers unknown input from the
terminal, so a terminal that echoes can't start a loop.

A phone that bonded before the UART service existed keeps an old copy of the service list.
The board sends Service Changed once per `GATT_LAYOUT` (stored in NVS) to refresh it. After
that one refresh, restart the FallBracelet app once so it picks up the new handles.

`ble_protocol.h` in that folder is a copy; keep it in sync with `fall_bracelet/`.
