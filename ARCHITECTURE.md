# Architecture & System Design Documentation

This document outlines the architectural patterns, data flow, background processing, and database structure of the **Skyline Time & Weather** Android app.

---

## 🏛️ System Architecture Overview

Skyline Time & Weather follows the recommended **Android Unidirectional Data Flow (UDF)** and **MVVM (Model-View-ViewModel)** architectural patterns paired with a **Repository Pattern** for local-first data caching.

```
┌─────────────────────────────────────────────────────────────┐
│                      Jetpack Compose UI                     │
│    (MainScreen, WidgetCustomizerSheet, PollenRadarCard, ...)  │
└──────────────────────────────┬──────────────────────────────┘
                               │ Observes StateFlows / Sends Events
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                      WeatherViewModel                       │
│    (Exposes reactive UI state & manages user interactions)   │
└──────────────────────────────┬──────────────────────────────┘
                               │ Requests data / Writes configurations
                               ▼
┌─────────────────────────────────────────────────────────────┐
│                      WeatherRepository                      │
│ (Coordinates Cache TTL, DB persistence, and API calls)       │
└──────────────────────────────┬──────────────────────────────┘
               ┌───────────────┴───────────────┐
               ▼                               ▼
┌─────────────────────────────┐  ┌─────────────────────────────┐
│      Open-Meteo REST API    │  │    Room Local Database      │
│ (Weather, Air Quality, Geo) │  │  (Locations, Widgets, Cache)│
└─────────────────────────────┘  └─────────────────────────────┘
```

---

## 🗄️ Data Layer & Caching Strategy

### 1. Database Schema (`AppDatabase.kt`)
The local database uses **Room** with KSP compilation:
* **`SavedLocationEntity`**: User's saved cities and home location preference (latitude, longitude, timezone, display order).
* **`WidgetConfigEntity`**: Widget customization presets (background color, clock style, font weight, tap targets, temperature units) indexed by `configId`.
* **`AllergyAlertEntity`**: User preferences for daily pollen alerts, medication reminder timing, and custom allergy notes.
* **`CachedWeatherEntity`**: Persisted weather payload cache keyed by location coordinates.

### 2. Smart Memory & DB Caching Strategy
* **Cache TTL**: Weather responses are cached locally with a **Cache Time-To-Live (TTL)** of 15–30 minutes to minimize API calls and preserve battery life.
* **Offline First**: When opening the app or rendering widgets, stored cached weather (`CachedWeatherEntity`) is delivered immediately while background refreshes run asynchronously if the TTL has expired.

---

## 🌐 External API Integrations

The app connects to open, keyless endpoints via Retrofit 2:

1. **Weather Forecast API**: `https://api.open-meteo.com/v1/forecast`
   * Hourly and daily temperature, apparent temperature, relative humidity, UV index, weather codes, sunrise, and sunset times.
2. **Air Quality & Pollen API**: `https://air-quality-api.open-meteo.com/v1/air-quality`
   * US AQI, PM2.5, PM10, and plant-specific pollen counts (Alder, Birch, Grass, Mugwort, Olive, Ragweed, Mountain Cedar).
3. **Geocoding API**: `https://geocoding-api.open-meteo.com/v1/search`
   * Search interface for finding global cities by name.

---

## 📱 AppWidget Subsystem (`PixelWeatherWidgetProvider.kt`)

Home screen widgets are driven by Android's standard `AppWidgetProvider` architecture rendered via `RemoteViews`.

```
           AppWidgetManager Broadcast (Update / Delete)
                                │
                                ▼
                   PixelWeatherWidgetProvider
                                │
        ┌───────────────────────┴───────────────────────┐
        ▼                                               ▼
Read WidgetConfigEntity                         Fetch / Read Cached
from Room Database                                  Weather Info
        │                                               │
        └───────────────────────┬───────────────────────┘
                                │
                                ▼
                      Build RemoteViews Layout
                                │
                                ▼
                     Update AppWidget Canvas
```

### Key Widget Behaviors:
* **Layout Switching**: Dynamically renders 1 of 5 layouts based on the `WidgetLayoutFormat` in `WidgetConfigEntity`.
* **Interactive Tap Actions**: Pending intents dispatched based on `TapTarget` setting (e.g., `AlarmClock.ACTION_SHOW_ALARMS`, `ACTION_UPDATE_WIDGET`, or `MainActivity`).
* **Auto-Pruning (`onDeleted`)**: When a widget instance is removed from the home screen, `PixelWeatherWidgetProvider.onDeleted()` automatically deletes its corresponding `WidgetConfigEntity` from Room to prevent orphan data buildup.

---

## ⚙️ Background Processing & WorkManager

Skyline Time & Weather uses **AndroidX WorkManager** for periodic and scheduled background tasks:

1. **`WeatherWidgetWorker`**:
   * Periodically fetches updated weather data for active home screen widgets while honoring battery constraints.
2. **`PollenAlertWorker`**:
   * Runs daily at the user's configured morning alert hour to calculate allergen risk levels and post pollen risk notifications.
3. **`MedicationReminderWorker`**:
   * Fires daily medication reminders with action receivers (`PollenActionReceiver`) allowing users to mark medication as taken or snooze reminders directly from the notification shade.

---

## 🧪 Testing & Verification Infrastructure

* **Unit Tests (`app/src/test/java/com/example/ExampleUnitTest.kt`)**: Tests state mapping, weather code conversions, and repository caching logic.
* **Robolectric Tests (`ExampleRobolectricTest.kt`)**: Validates Android component lifecycles, database operations, and WorkManager schedules on the JVM.
* **Roborazzi Screenshot Tests (`GreetingScreenshotTest.kt`)**: Automated UI regression testing generating baseline screenshots of Jetpack Compose components.
