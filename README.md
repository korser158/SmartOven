# SmartOven

An Android application for monitoring and controlling a smart oven over a local network.

SmartOven is a companion app for a compatible oven controller. It provides a Compose-based interface for checking the oven state, managing cooking programs, configuring network settings, and receiving event notifications.

> **Note:** This repository contains the Android client only. The oven controller firmware/backend is not included. Full device-control functionality requires a compatible controller implementing the API used by the app.

## Features

- **Oven dashboard** — view the connection state and cooking status, including temperature and remaining time.
- **Oven controls** — control the oven light and manage the active cooking program (resume, skip, or stop).
- **Cooking programs** — browse, create, edit, duplicate, save, and delete multi-step programs.
- **Step editor** — configure individual cooking steps, including temperature, duration, and additional step options supported by the controller.
- **Device settings** — view and update Wi-Fi access point and home-network settings, as well as controller parameters such as PWM period and temperature band.
- **Background notifications** — receive oven events through a foreground service and display them as Android notifications.
- **Network discovery** — discover the controller on the local network using UDP, with a Wi-Fi access-point connection as a fallback.

## Tech stack

- **Kotlin**
- **Jetpack Compose** and **Material 3**
- **AndroidX ViewModel** and **StateFlow**
- **Kotlin Coroutines**
- **Navigation Compose**
- **Retrofit** and **Gson** for REST API communication
- **OkHttp** for HTTP and WebSocket communication
- **UDP sockets** for local-network device discovery
- **Gradle Kotlin DSL**

## Architecture

The app follows an MVVM-style structure with a repository layer:

```text
Compose UI
    ↓
ViewModel (UI state via StateFlow)
    ↓
OvenRepository
    ├── OvenApi / NetworkModule (REST API)
    ├── WebSocket events
    ├── UdpDiscovery
    └── WifiConnector
```

Main source packages:

- `ui/` — Compose screens, reusable UI components, and theme.
- `ui/main/` — oven dashboard and its ViewModel.
- `ui/programs/` — cooking-program list and its ViewModel.
- `ui/editor/` — program and step editor.
- `ui/settings/` — device configuration screen and its ViewModel.
- `data/network/` — API declarations, DTOs, network setup, and UDP discovery.
- `data/repository/` — device connection management and data operations.
- `connectivity/` — Android Wi-Fi network connection handling.
- `service/` — foreground service and notification handling.

## Communication with the oven

The Android client communicates with a compatible controller over the local network:

- UDP broadcast is used to discover the controller in home-network mode.
- REST endpoints are used to read and update device state, settings, and cooking programs.
- A WebSocket connection is used to receive device events for notifications.
- Android's `WifiNetworkSpecifier` API is used to request a connection to the oven's Wi-Fi access point when needed.

The client expects the controller API routes and data models defined in `data/network/OvenApi.kt` and `data/network/` DTOs.

## Requirements

- Android 10 (API 29) or later.
- Android Studio with the Android SDK required by the project.
- A compatible SmartOven controller and its firmware for device communication and end-to-end testing.

The application can be opened and built as an Android project without the controller, but live oven data and control features require the compatible hardware/backend.

## Build and run

1. Clone this repository:

   ```bash
   git clone https://github.com/korser158/SmartOven.git
   ```

2. Open the project in Android Studio.
3. Allow Gradle sync to complete.
4. Connect an Android device or start an emulator running Android 10 or later.
5. Run the `app` configuration.
6. For device-control features, make sure a compatible oven controller is available on the same local network or through its Wi-Fi access point.

## Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <strong>Dashboard</strong><br>
      <img src="docs/screenshots/dashboard.png" width="280" alt="Dashboard">
    </td>
    <td align="center" width="50%">
      <strong>Cooking Programs</strong><br>
      <img src="docs/screenshots/programs.png" width="280" alt="Cooking Programs">
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <strong>Program Editor</strong><br>
      <img src="docs/screenshots/editor.png" width="280" alt="Program Editor">
    </td>
    <td align="center" width="50%">
      <strong>Settings</strong><br>
      <img src="docs/screenshots/settings.png" width="280" alt="Settings">
    </td>
  </tr>
</table>

## Network and security note

The current implementation uses plain HTTP and WebSocket connections on the local network. Use it only with a trusted local network and review the transport/security configuration before adapting the app for production use.
