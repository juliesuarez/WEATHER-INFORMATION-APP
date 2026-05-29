# Real-Time Weather Information App

A lightweight, high-performance, and visually rich desktop Weather Information Application written in **Java** using the **Java Swing** framework. This application features real-time weather tracking, coordinate-based search capabilities, automatic Unit System conversions, search history caching, and dynamic procedural sky gradients that shift with the weather conditions and time of day.

## Key Features

* **Real-Time Data Ingestion:** Integrated directly with the Open-Meteo API to pull live meteorological variables (temperature, humidity, wind speed, and WMO codes) with built-in connection retries and exponential backoff.
* **Location Geocoding:** Search effortlessly by city name (e.g., `"Tokyo"`, `"Paris"`) or query via exact coordinates (e.g., `40.7128,-74.0060`).
* **Dynamic Sky Engine:** Features a custom graphics panel that renders morning dawn, bright afternoons, crimson evenings, and animated starry nights depending on the local time or active storms.
* **Fully Vectorized Weather Icons:** Renders high-fidelity, completely scalable weather graphics (Sun rays, overlapping clouds, rain drops, and custom-drawn lightning bolts) procedurally in Java code—no external image assets or files required.
* **3-Day Forecast Panels:** Displays high/low temperature metrics and atmospheric trends for upcoming days.
* **Instant Unit Toggle:** Seamlessly switches between **Metric** (°C, km/h) and **Imperial** (°F, mph) systems with real-time recalculations.
* **Search History Tracker:** Caches successful past queries with timestamps in a sidebar, allowing instant retrieval.
* **Robust Exception Handling:** Gracefully catches network drops, DNS timeouts, API response structural changes, and unknown city lookups with a custom glass-styled modal error dialog.

## Architectural Topology (MVC)

To maintain clean separation of concerns and adhere to strict Object-Oriented Design (OOD) standards, the software splits data rendering, event delegation, and weather parsing into a clean **Model-View-Controller (MVC)** topology.

This structure, originally drafted and designed using the **Draw.io** vector framework, operates as mapped out below:

```
![1780045521491](image/README/1780045521491.png)
```

* **Model (`WeatherData`, `ForecastDay`):** Pure data structures storing atmospheric indices and metric equations.
* **View (`WeatherApp` classes):** Builds the GUI window, handles glassmorphism style rules, and paints visual coordinates.
* **Controller (`SwingWorker` asynchronous threads):** Offloads HTTP queries from the main Swing Event Dispatch Thread (EDT) to prevent UI freezing during low-bandwidth situations.

## 🛠️Technical Stack & Dependencies

* **Platform:** Java SE 8 or higher
* **UI Framework:** Java Swing (`javax.swing` & `java.awt`)
* **API Data Source:** Open-Meteo Meteorological Database
* **External Libraries:** **None.** (Utilizes native HTTP networking and custom JSON parsing arrays to ensure zero-configuration, cross-platform compilation).

## Installation & Quick Start

Follow these steps to compile and run the application locally on your machine.

### Prerequisites

Make sure you have the Java Development Kit (JDK 8 or later) installed. Check your installation by typing:

```
java -version
```

### 1. Clone the Repository

```
git clone [https://github.com/yourusername/weather-info-app.git](https://github.com/yourusername/weather-info-app.git)
cd weather-info-app
```

### 2. Compile the Source Code

Compile the primary Java class using the standard Java compiler:

```
javac WeatherApp.java
```

### 3. Launch the App

Run the compiled bytecode class:

```
java WeatherApp
```

## 📖 How to Use the App

1. **Search a Location:** Enter a city name (e.g., `London`) or exact coordinates (e.g., `35.6762,139.6503`) in the input box and press **Enter** or click  **Search Location** .
2. **Convert Units:** Click the metric/imperial toggles at the top right to instantly recalculate all mathematical readouts.
3. **Explore Search History:** Double-click on any entry in the sidebar's history list to immediately restore that query and refresh the interface.
4. **Simulate Times of Day:** Use the "Skies" selector dropdown at the bottom right to manually override the dynamic background panel (Morning, Afternoon, Evening, Night) to witness the vector star-fields and layout colors shift.

## 🧪 Robust Network Guardrails

The application has been engineered to withstand common client-side disruptions:

* **Exponential Backoff Retry:** If a network request fails, the application automatically retries the connection up to 5 times (waiting 1s, 2s, 4s, 8s, and 16s respectively) before declaring a failure.
* **Detailed Error Overlays:** Instead of swallowing errors or freezing up, the UI spawns a clean alert panel highlighting the specific network state (such as DNS failure or connection timeouts) to assist in quick diagnosis.

## 🤝 Credits & Acknowledgements

This project was built as an academic showcase for Advanced Object-Oriented Programming principles. Many thanks to the following frameworks, textbooks, and documentation sources that assisted in its realization:

* **David J. Eck (2022)** – *Introduction to Programming Using Java* (for Event-Driven concepts).
* **Morelli & Wade (2021)** – *Java, Java, Java - Object-Oriented Programming* (for Swing UI composition structures).
* **Open-Meteo API** – For providing rate-limit free, keyless geographical coordinates and meteorological metrics.
* **Draw.io (JGraph)** – Utilized to model and draft the system architecture flowcharts and MVC state pathways.
