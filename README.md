Smart Clock Receiver (Main App)

This is the main application of the Smart Clock system. It acts as a smart display that receives real-time data from another Android device via Bluetooth and presents it through a modern, interactive UI.

---

✨ Core Features

1. Glassmorphic Music Dashboard

- Modern glassmorphism-based UI with semi-transparent layers
- Real-time blurred dynamic backgrounds using album art
- High-quality visuals with scalable SVG assets
- Smooth and aesthetic user experience

2. Dual-Device Synchronization (Phone ↔ Tablet)

- Displays song title and artist name from the source device
- Real-time album art transfer via Bluetooth (Base64 encoding)
- Two-way control system:
  - Tablet → Phone: Play, Pause, Next, Previous
  - Phone → Tablet: Volume and track updates

3. Advanced Gesture Controls

- Left-side vertical swipe → Adjust screen brightness
- Right-side vertical swipe → Control phone media volume
- Interactive seekbar synced with source device

4. Intelligent Notification Listener (Source Device)

- Background service captures media data from apps like Spotify & YouTube
- Automatically extracts music metadata
- Filters only relevant media notifications

5. Smart Clock Mode (Planned)

- Minimal digital clock interface when idle
- Bluetooth connection status indicator
- Alarm and system status display

---

🧠 Technical Highlights

- Language: Java (Android SDK), Kotlin DSL (Gradle)
- Libraries: Glide (image processing), Wasabeef (UI transformations)
- Communication: Bluetooth RFCOMM (SPP) using UUID pairing
- Architecture: Threaded Client-Server model
- Design Pattern: Observer pattern using Broadcast Receivers

---

📱 Role in System

This app is the core (receiver) of the Smart Clock system.
It handles all UI rendering, device communication, and user interaction.

---

🚀 Future Improvements

- Weather integration
- Notification syncing (calls, messages)
- Voice assistant support
- UI animations and theme customization
