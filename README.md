# OS Watch Face & Data Sync Project

This project consists of a custom **Wear OS Watch Face** (Android Native) and a companion **Mobile Controller App** (React Native). It demonstrates real-time data synchronization between a phone and a watch using the Wearable Data Layer API.

## Features

### ⌚ Watch Face (Android Native)
- **Time & Date Display**: Elegant digital clock with date.
- **Custom Text**: Displays text sent from the mobile app.
- **Dynamic Background**: Updates background image from the mobile app (persisted locally).
- **Live Data**: Shows real-time portfolio value synchronized from the phone.
- **Image Persistence**: Saves received images to internal storage to persist across reboots.

### 📱 Mobile App (React Native)
- **Text & Color Control**: Send custom text and change its color on the watch.
- **Image Transfer**: Pick an image from the gallery and send it to the watch as a background.
- **Live API Sync**: Fetches data from `http://100.98.71.49:8000/api/paper/portfolio` (local endpoint) every 5 seconds and pushes the `total_value` to the watch automatically.
- **Connection Check**: Utility to verify if the watch is connected and visible.

## Project Structure

- **WatchFace/**: Android Studio project for the Wear OS watch face.
  - Uses `androidx.wear.watchface` libraries.
  - `MyRenderer.kt`: Handles drawing the watch face.
  - `DataLayerListenerService.kt`: Listens for data/assets from the phone.
  
- **MobileApp/**: React Native project for the phone controller.
  - Uses `react-native-wear-connectivity` (Custom Native Module).
  - `App.tsx`: Main UI and logic for API polling.
  - `WearConnectivityModule.kt`: Native Android module exposing DataLayer API to React Native.

## Installation & Setup

### Prerequisites
- Android Studio
- Node.js & React Native environment
- A physical Android phone and a Wear OS watch (paired) OR Emulators.
- **Important**: Both apps must be signed with the **same locking key** (keystore) for Data Layer to work. This project is configured to use a shared `debug.keystore`.

### 1. Watch Face
1. Open `WatchFace/` in Android Studio.
2. Build and install on your Wear OS device/emulator.
   ```bash
   ./gradlew assembleDebug
   adb -s <watch_ip> install -r app/build/outputs/apk/debug/app-debug.apk
   ```
3. Long press on the watch face and select "My Watch Face".

### 2. Mobile App
1. Navigate to `MobileApp/`.
2. Install dependencies:
   ```bash
   npm install
   ```
3. Build and install on your phone.
   ```bash
   npx react-native run-android --variant=release
   ```
   *Note: Using release build is recommended for stability.*

## API Integration

The mobile app is configured to poll a local API for financial data simulation.
- **Endpoint**: `http://100.98.71.49:8000/api/paper/portfolio`
- **Method**: GET
- **Update Interval**: 5 seconds
- **Data Field**: `data.total_value`

To change the API endpoint, edit `MobileApp/App.tsx`.

## Troubleshooting

- **"No connected watches found"**: ensure your phone has the "Wear OS" app installed and is connected to the watch via Bluetooth.
- **Data not sending**: Ensure both apps are installed with the same signature. If you uninstalled/reinstalled one, do the same for the other.
- **Image not updating**: The watch face checks for new images when the screen turns on or when a new data event arrives.

## License
MIT
