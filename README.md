# RoadTrip Weather

An Android road trip weather planner built with Kotlin, Jetpack Compose, Material 3, and OpenStreetMap (OSMDroid). Rewritten from the imported web prototype while preserving its core route weather planning features and dark slate-blue Inter aesthetic.

## Features

- **Route Planning & Geocoding**: Enter a starting point and destination (or use `Chicago → MPLS` / `Denver → SLC` quick-fill presets), swap endpoints, or fill your current coordinates with **Use My GPS**. Uses Nominatim with Open-Meteo Geocoding fallback and OSRM for full driving geometry.
- **Interactive Route Map**: Native OpenStreetMap map with a subtle dark slate-blue tile filter, sky-blue route polyline, risk-coded checkpoint markers (`Clear`, `Caution`, `Hazard`), and tap-to-inspect dark popup cards synced with the timeline.
- **Pit-Stop Pace Profiles**: Switch between `Nonstop`, `Solo / Fast`, `Standard`, `Kids / Pets`, and `Custom Pace` (frequency, stop length, and meal break) with instant offline ETA recalculation.
- **Smart "Wait-It-Out" Insights**: Evaluates leaving 15 minutes to 6 hours later from cached 72-hour forecasts and offers a one-tap shift button when a clearer window exists.
- **Offline "What-If" Departure Slider & Delay Controls**: Slide between `-3 hrs` and `+24 hrs` (15-minute steps) or tap `+15m`, `+30m`, `+45m`, or `Reset` to update the map, summary cards, and timeline instantly with zero additional API calls.
- **Route Weather Timeline**: Shows 10–16 evenly spaced checkpoints along the drive with injected pit-stop badges, ETAs, WMO conditions, temperature, precipitation probability/amount, and wind gusts.
