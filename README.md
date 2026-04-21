# Sphere – Modern Social Media Ecosystem
Sphere is a high-performance social networking platform designed with Modern Android Development (MAD) practices. It focuses on delivering a premium user experience through reactive data streams, clean architecture, and high-fidelity UI components.

## Key Technical Highlights
* **Real-time Data Engine:** Leverages Firebase Realtime Database for sub-second synchronization of social interactions including likes, follows, and comments.
* **Cloud Media Pipeline:** Implements Retrofit to interface with the Cloudinary API, managing multi-part cloud uploads for optimized media storage and retrieval.
* **Engagement Framework:** Integrated OneSignal Push SDK to drive user retention through automated, real-time push notifications.
* **Multi-Modal Foundation:** Built with a foundation for advanced processing, demonstrated by successful integration of sophisticated API processing logic.

## Tech Stack
* **Language:** Kotlin(Coroutines & Flow)
* **UI Framework:** Jetpack Compose with Material 3 standards.
* **Navigation:** Compose Navigation with Animated Transitions
* **Architecture:** MVVM and Clean Architecture utilizing the Repository Pattern.
* **Networking:** Retrofit & RESTful API Integration.
* **Backend:** Firebase (Authentication, Realtime DB).
* **Image Loading:** Coil 3 for optimized, lifecycle-aware media processing.

## Architectural Overview
The project is strictly organized into layers to ensure scalability and maintainability:
* **Domain Layer:** Contains business logic and core entity models.
* **Data Layer:** Manages data sourcing from Firebase and external APIs via a unified Repository interface.
* **Presentation Layer:** Uses State-driven ViewModels to provide a reactive UI that responds instantly to data changes.

## UI/UX Features
* **Modern Design System:** Implements Material 3 guidelines for consistent typography and a unified dark-theme aesthetic.
* **Advanced Animations:** Utilizes Jetpack Compose animation APIs (Spring/Tween) for smooth transitions and a signature onboarding sequence.
* **Optimized Layouts:** Employs Lazy Layouts and efficient state hoisting to maintain 60fps performance across complex lists.

## How to Run
1. Clone the repository.
2. Add your google-services.json to the /app directory.
3. Configure Cloudinary and OneSignal credentials in local.properties.
4. Build and run using Android Studio Ladybug or newer.
