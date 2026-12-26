# ResQNow

An Android emergency-assistance app in Java: one SOS button, quick access to emergency services, car help, and a heart-rate alert demo.

<p>
  <img src="docs/screenshots/home.png" width="200" alt="Home screen with SOS button">
  <img src="docs/screenshots/sos-countdown.png" width="200" alt="SOS countdown with cancel button">
  <img src="docs/screenshots/car-help.png" width="200" alt="Car help screen">
  <img src="docs/screenshots/heart-rate.png" width="200" alt="Heart-rate screen in debug mock mode">
</p>

*Screenshots are from an Android emulator with test data, taken on an earlier debug build, so some wording differs.*

> **Not a medical device and not a replacement for emergency services.** Heart-rate alerts are a demonstration driven by simulated data.

## The problem

In an emergency, finding the right number, explaining where you are and passing on medical details takes time. ResQNow keeps those actions on one screen and writes the message for you.

## Features

| Area | What it does |
|---|---|
| SOS | 5-second cancellable countdown, then an SMS to your saved contact with your medical details and location link |
| Emergency services | Police (122), fire (180) and ambulance (123), the Egyptian numbers: dial or send a pre-written SMS |
| Car help | Maps search for gas stations or towing, accident photo, call or text your contact, breakdown checklist |
| Heart-rate alerts | Receives readings over Bluetooth and alerts the contact below 60 or above 120 BPM, with a cooldown |
| Reading history | Stores readings locally with Room |
| Bluetooth | Turn on/off, list paired devices, scan |
| Orientation | Uses the accelerometer to switch between portrait and landscape |

## How it works

1. On first launch you fill in a medical report and an SOS contact. It is stored on the phone with `SharedPreferences`.
2. Pressing SOS starts the countdown. If you do not cancel, the app sends the SMS and reports whether the phone actually sent it.
3. On the heart-rate screen the phone acts as a Bluetooth Classic (RFCOMM) server. [Heart Rate Simulator](https://github.com/youssefmohamed79/heart-rate-simulator) connects and sends JSON readings:

```json
{"type":"HEART_RATE","bpm":80,"timestamp":1735000000000}
```

An out-of-range reading sends the SMS and calls the contact. The app has no server of its own.

## Technologies

Java 11, Android SDK (min 23, compile 36), Material Components, AndroidX, Room, `SmsManager`, Bluetooth Classic, `SensorManager`, JUnit 4.

## Structure

```
app/src/main/java/com/example/emergencyapp/
  MainActivity, SosActivity, ServiceActivity, CarActivity, SetupActivity
  SosHelper, SosRules          SMS sending and testable rules
  LocationHelper, Profile      location link and stored medical report
  HeartRate*                   server, parser, repository, list
  AppDatabase                  Room database
app/src/debug/                 mock receiver for emulator testing (debug only)
app/src/release/               empty stand-in for release builds
app/src/test/                  unit tests
```

## My contribution

This is my project; I have been developing and experimenting with it. Parts of the code were written with AI assistance, so I do not present every line as hand-written.

## Concepts the project exercises

Activities and Intents, runtime permissions, delivery callbacks for SMS, sensor listeners, Bluetooth sockets on background threads, local persistence, and separating pure logic so it can be unit tested.

## Challenges handled in the code

| Challenge | Approach |
|---|---|
| A rotated screen could send a second SMS | The sent state and countdown deadline are saved and restored |
| "Send" does not mean delivered to the network | Waits for the radio's result and times out after 30 seconds |
| Repeated abnormal readings could spam the contact | The alert re-arms only after a normal reading, with a cooldown |
| Bad Bluetooth input | The parser rejects wrong types, ranges and malformed JSON |

## Setup and run

1. Clone the repository and open it in Android Studio.
2. Let Gradle sync using **Gradle 8.13** (Android Gradle Plugin 8.13.2). A build with Gradle 9.6.0 failed.
3. Run on a device or emulator, and grant the SMS, phone, location and Bluetooth permissions when asked.

To try heart-rate alerts on an emulator, open **Heart Rate**, start the mock receiver, run `adb forward tcp:8765 tcp:8765` if the simulator is not on the same emulator, and use the simulator's debug connect button.

**Careful:** with a real SIM, SOS and heart-rate alerts send real messages and calls.

## Future improvements

- Test the Bluetooth link on two physical devices
- Make emergency numbers depend on the country
- Raise `targetSdk` from 32 and rework the Bluetooth off button
- Add UI tests

## Status

In development. On 27 December 2026 the debug build succeeded and both unit tests passed. That check did not include a physical phone.
