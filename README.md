# Event Calendar (Kalender Kegiatan)

An Android schedule and activity tracker built with **Java**, **Android SDK**, and **SQLite** for managing daily events with location lookup, dark mode support, and daily quotes.

## Features
* **Date & Category Selection:** Pick dates using `CalendarView` and choose a category (`Kuliah`, `Tugas`, `Ujian`, `Rapat`, or `Pribadi`).
* **Schedule CRUD with SQLite:** Save new events to a local SQLite database (`db_kegiatan.db`), view saved schedules in `DetailActivity`, edit an entry, delete a single item, or clear all records.
* **Location Lookup (LBS & Geocoder):** Request location permissions, fetch GPS/network coordinates with a timeout fallback, and convert coordinates into a readable place name via `Geocoder`.
* **Dark Mode Toggle:** Switch between light and dark themes and persist the setting with `SharedPreferences`.
* **Random Quote Fetcher:** Load and refresh random quotes from `https://dummyjson.com/quotes/random` on a background thread.

## Tech Stack
* **Language & UI:** Java, Android SDK, XML layouts (`CalendarView`, `Spinner`, `Switch`, `AlertDialog`)
* **Local Storage:** SQLite (`SQLiteOpenHelper`), `SharedPreferences`
* **Location & Networking:** `LocationManager`, `Geocoder`, `HttpURLConnection`

## Project Info
* **Course:** Mobile & Digital Programming
* **Author:** Claudya Christania Tjengdra (NIM: 59240047)
