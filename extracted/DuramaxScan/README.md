# Duramax Scan — Android starter project

Target vehicle: 2002 GM 6.6L LB7 Duramax / Allison 1000 5-speed  
Phone: Samsung Galaxy S23 Ultra  
Initial adapter: OBDLink MX Bluetooth (classic Bluetooth SPP)

## Included in this first build
- Android Studio Kotlin/Jetpack Compose project
- Paired Bluetooth device list and RFCOMM SPP connection
- Initial adapter setup commands: `ATZ`, `ATE0`, `ATL0`, `ATS0`, `ATH1`, `ATSP2`
- Basic generic OBD-II PID reads and decoding for RPM, speed, coolant, intake air, throttle and module voltage
- Read standard OBD-II stored, pending and permanent code modes
- Standard emissions-related clear request (`04`)
- Raw command/response view for read-only command testing
- Basic live polling screen and in-memory logging proof of concept

## Important limitations — not a finished scan tool yet
1. This starter has not been tested against your physical truck/adapter. Build and connection validation are the next step.
2. Standard OBD-II PIDs are not the same as GM enhanced LB7 ECM or Allison TCM PIDs. The enhanced request formats, module addresses, response parsing, and PID scaling must be verified against reliable GM service information and real vehicle responses before enabling them.
3. Mode `04` is the standard emissions-related clear request. It is not a claim that Allison TCM codes can be cleared. TCM read/clear requires validated GM-specific requests.
4. The custom lab currently sends a single raw ELM/STN command. It is not yet an automated address scanner. Keep testing read-only; do not transmit guessed write, actuator, programming, or security-access commands.
5. The starter logs only in memory. Persistent CSV export, log playback, configurable dashboards, PID definitions/database, and USB/Wi-Fi transports are planned follow-on work.
6. OBDLink MX supports J1850 VPW and Android Bluetooth. This app starts with `ATSP2` to select J1850 VPW. The adapter is discontinued; check its firmware and ensure it is paired in Android settings.

## Build
- Install Android Studio with Android SDK 35 and JDK 17.
- Open this folder in Android Studio and allow Gradle sync.
- Pair the OBDLink MX from Android Settings > Bluetooth.
- Build > Build Bundle(s) / APK(s) > Build APK(s).
- Install the debug APK on the Galaxy S23 Ultra.
- Grant the Nearby devices permission when prompted.

## Next development milestones
1. Verify RFCOMM connection and adapter identification on the actual MX.
2. Verify `ATDP` reports SAE J1850 VPW and test generic Mode 01 requests on the truck.
3. Add GM enhanced ECM and Allison TCM protocol definitions from verified sources.
4. Add safe PID/address discovery, response headers, byte/bit extraction, scaling formulas, and a curated PID library.
5. Add persistent CSV logging, graphing, playback, and user-designed dashboard layouts.
6. Add USB OTG and Wi-Fi adapter transports behind a shared transport interface.
