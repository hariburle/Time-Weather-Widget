# Skyline Time & Weather 🌤️

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org/)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%20%28Android%208.0%29-blue)](https://developer.android.com/about/versions/oreo)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-brightgreen)](https://developer.android.com/)
[![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2F%20Material%203-blueviolet)](https://developer.android.com/jetpack/compose)

**Skyline Time & Weather** (also known as *Pixel Weather*) is a modern Android application and customizable home screen widget suite built with Kotlin and Jetpack Compose. It combines real-time weather forecasting, air quality tracking, pollen/allergy alerts, and global timezone scrubbing with battery-friendly, glassmorphic home screen widgets.

---

## ✨ Key Features

### 📱 Highly Customizable Home Screen Widgets
Choose from **5 flexible widget styles** designed for battery efficiency and high visual customization:
1. **Expanded Hero Card**: Displays local time, current weather, precipitation summary, UV/humidity metrics, and world clock chips.
2. **Horizontal Glance Bar**: Sleek inline bar with time, temperature, and sky conditions.
3. **Rolex Bezel Analog Clock**: Circular analog clock widget with auto-resizing 1:1 circular ratio.
4. **3-Day Forecast Bar**: Side-by-side local forecasts with vertically stacked temperature ranges.
5. **Multi-City List**: Dynamically resizes between a horizontal card strip and a vertical list showing local time and weather across saved cities.

* **Customization Controls**: Adjustable background colors & opacity, font weight/style controls, border styles, temperature unit toggles (°C, °F, or both), and custom tap targets (launch alarm clock, open full app, toggle temperature units, or refresh weather).
* **Auto-Pruning Storage**: Orphan widget configurations are automatically cleaned from the local Room database when widgets are removed from the home screen.

---

### 🌦️ Live Weather & Air Quality
* **Real-Time Data**: Live temperature, "feels like" metric, high/low daily range, humidity, wind speed, UV index, and 7-day extended forecasts powered by the [Open-Meteo API](https://open-meteo.com/).
* **Air Quality Index**: Comprehensive monitoring for US AQI, PM2.5, and PM10 particulate levels.

---

### 🌿 Pollen Radar & Allergy Management
* **Allergen Breakdown**: Tracking for Alder, Birch, Grass, Mugwort, Olive, Ragweed, and Mountain Cedar pollen counts.
* **Smart Health Insights**: Regional pollen risk calculations with tailored bio-air health advice.
* **Automated Notifications**:
  * **Daily Morning Pollen Alerts**: Configurable WorkManager worker for morning pollen forecast updates.
  * **Medication Reminders**: Daily medication notifications with quick interactive actions (**Mark as Taken** / **Snooze**).

---

### 🌐 Global Timezone Scrubber
* Interactive 24-hour time scrubbing control allowing users to slide through hours of the day and inspect matching local times and weather conditions across saved global cities.

---

## 🛠️ Architecture & Tech Stack

* **Language**: 100% [Kotlin](https://kotlinlang.org/)
* **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 design
* **Architecture**: MVVM with Repository Pattern (`WeatherViewModel`, `WeatherRepository`)
* **Local Storage**: [Room Database](https://developer.android.com/training/data-storage/room) for caching weather forecasts, city preferences, and widget configurations
* **Networking**: [Retrofit 2](https://square.github.io/retrofit/) + [Moshi](https://github.com/square/moshi) + [OkHttp](https://square.github.io/okhttp/)
* **Background Tasks**: [AndroidX WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) (`WeatherWidgetWorker`, `PollenAlertWorker`, `MedicationReminderWorker`)
* **Location Services**: Google Play Services Fused Location Provider
* **Widget Engine**: Android `AppWidgetProvider` (`PixelWeatherWidgetProvider`) using XML `RemoteViews`
* **Testing**:
  * **Unit Tests**: JUnit4 & Kotlin Coroutines Test
  * **Robolectric**: JVM-based Android framework testing
  * **Roborazzi**: Automated Jetpack Compose screenshot testing

---

## 📁 Repository Structure

```
.
├── app/
│   ├── src/main/java/com/example/
│   │   ├── data/
│   │   │   ├── api/          # Retrofit API definitions (Open-Meteo Weather, AQI, Geocoding)
│   │   │   ├── local/        # Room Database, DAOs, and Entities
│   │   │   ├── model/        # Domain data models & DTOs
│   │   │   └── repository/   # WeatherRepository (Cache TTL, API calls, DB sync)
│   │   ├── receiver/         # BroadcastReceivers for notification actions
│   │   ├── ui/               # Main Jetpack Compose screen & UI components
│   │   │   └── components/   # Customizer sheet, Allergy settings, Pollen radar, Scrubber
│   │   ├── util/             # Time formatting and notification helper utilities
│   │   ├── widget/           # PixelWeatherWidgetProvider AppWidget implementation
│   │   └── worker/           # WorkManager jobs for background sync & alerts
│   └── src/test/java/        # Robolectric, Roborazzi screenshot, and unit tests
├── ARCHITECTURE.md           # Detailed architecture & data flow documentation
├── WIDGETS_GUIDE.md          # End-user setup guide for home screen widgets
└── build.gradle.kts          # Root build configuration
```

---

## 🚀 Getting Started

### Prerequisites
* **Android Studio**: Studio Ladybug (2024.2.1) or newer recommended
* **JDK**: Java 11 or higher
* **Android SDK**: Compile SDK 36, Min SDK 26 (Android 8.0 Oreo)

### Installation & Build

1. **Clone the Repository**:
   ```bash
   git clone https://github.com/your-username/Time-Weather-Widget.git
   cd Time-Weather-Widget
   ```

2. **Configure Environment File**:
   Copy `.env.example` to `.env` in the root project directory:
   ```bash
   cp .env.example .env
   ```

3. **Build the Debug APK**:
   ```bash
   ./gradlew assembleDebug
   ```

4. **Run Unit & Screenshot Tests**:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## 📲 Home Screen Widget Setup

For detailed instructions on adding and customizing home screen widgets on your device, refer to the [Widgets Setup Guide](WIDGETS_GUIDE.md).

---

## 📄 Documentation

* [Architecture & Data Flow Documentation](ARCHITECTURE.md)
* [User Guide for Home Screen Widgets](WIDGETS_GUIDE.md)

---

## 📜 License

Distributed under the MIT License. See `LICENSE` for more information.
