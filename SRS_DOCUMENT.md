# SOFTWARE REQUIREMENTS SPECIFICATION (SRS)
## Project Name: ZAP Rider - EV Smart Mobility Platform
**Document Version:** 1.0.0  
**Target Platform:** Native Android (Kotlin + Jetpack Compose)  
**Prepared for:** Assignment Recruiter Review  

---

## 1. Introduction
### 1.1 Purpose
This document specifies the software requirements for the **ZAP Rider** Android mobile application. ZAP Rider is an offline-first electric vehicle (EV) micro-mobility rental platform designed to enable users to register, discover available electric vehicles at specific geographical hubs (ZAP Points), perform concurrent-safe local vehicle bookings, manage active rental sessions, and review completed ride logs.

### 1.2 Document Conventions
- **UI/UX Design Style:** Adheres strictly to Material Design 3 (M3).
- **Architecture Style:** Model-View-ViewModel (MVVM) with Repository Pattern.
- **Priority Definitions:**
  - **High:** Critical core functionality required for application viability (Auth, Listing, Booking, Active Lease).
  - **Medium:** Supporting features enhancing ride transparency (Ride History, Session Persistence).
  - **Low:** Out-of-scope/future considerations.

---

## 2. General Description
### 2.1 Product Perspective
ZAP Rider is designed as a standalone native Android application representing the rider-facing portal of a larger EV fleet management system. It relies on a local reactive relational data engine (Room Database Engine) which mimics cloud-synchronized backend architecture.

Here is the high-level MVVM component architecture layout:

```mermaid
graph TD
    subgraph UI Layer (Jetpack Compose)
        A[MainActivity - Navigation Router] --> B[AuthScreen]
        A --> C[HomeScreen]
        A --> D[VehicleScreen]
    end

    subgraph State Management Layer
        B & C & D --> E[RiderViewModel]
    end

    subgraph Data & Business Logic Layer
        E --> F[RiderRepository]
        F --> G[(Room AppDatabase)]
        F --> H[(SharedPreferences - Session)]
    end

    subgraph Database Entities (Room SQLite)
        G --> I[User Entity]
        G --> J[ZapPoint Entity]
        G --> K[Vehicle Entity]
        G --> L[Rental Entity]
    end
```

### 2.2 Product Functions
- **Secure Authentication:** Persistent, multi-user signup and login session storage.
- **EV Hub Registry:** Live listings of ZAP Points with dynamic count indicators of available vehicles.
- **Vehicle Explorer:** Fleet listings of individual vehicles displaying battery capacity status and availability status.
- **Double-Booking Prevention Engine:** Atomic local booking logic preventing double allocation.
- **Active Ride Deck:** real-time state control panel for ending active sessions.
- **Historic Ledger:** Historic listing of completed rides, sorted newest-first.

### 2.3 User Classes and Characteristics
- **Rider (End User):** Smartphone user seeking immediate micro-mobility EV leasing. Expects seamless state recovery upon application restarts, low-latency UI feedback, and accurate vehicle counts.

### 2.4 Design and Implementation Constraints
1. **Tech Stack Restrictions:** Implemented in 100% Native Kotlin with Jetpack Compose.
2. **Persistence Limits:** Relies on Room Database (SQLite) for structured entity relationships and local persistence.
3. **Hardware & External API Exclusions:** Direct exclusion of GPS/location APIs, Maps, QR-code scanning, external payment gateways, and real-time push notifications. All hub definitions and vehicle structures are mocked via localized database seed operations.

---

## 3. System Features & Functional Requirements

### 3.1 Feature: User Authentication & Session Persistence (High Priority)
#### 3.1.1 Description and Priority
Allows new users to create accounts and existing users to log in securely using their phone number. Sessions must persist across app restarts.
#### 3.1.2 Functional Requirements
- **REQ-1 (Signup):** System must accept User Name, unique Phone Number, and Password. System must validate that the phone number is not already registered.
- **REQ-2 (Login):** System must allow login using Phone Number and Password.
- **REQ-3 (Persistence):** System must save the logged-in User ID in Android SharedPreferences. On application boot, the system must read SharedPreferences and auto-transition to the home screen if an active session exists.
- **REQ-4 (Logout):** Clearing the SharedPreferences flag must immediately terminate the session and redirect the user back to the login screen.

### 3.2 Feature: ZAP Points Discovery (High Priority)
#### 3.2.1 Description and Priority
Exposes an aggregated view of EV hubs where vehicles can be collected.
#### 3.2.2 Functional Requirements
- **REQ-5 (Hub Listing):** System must fetch and display Indiranagar EV Hub, Koramangala Hub, HSR Layout Hub, and Whitefield Hub.
- **REQ-6 (Dynamic EV Counts):** System must automatically display the number of AVAILABLE EVs at each Hub. If a vehicle's status is changed to "BOOKED", the hub's count must decrement in real-time.

### 3.3 Feature: Vehicle Explorer (High Priority)
#### 3.3.1 Description and Priority
Provides an itemized view of EVs at a selected ZAP Point.
#### 3.3.2 Functional Requirements
- **REQ-7 (Vehicle Listing):** Selecting a ZAP Point must render all vehicles assigned to that hub, including Vehicle ID, Battery Percentage, and status.
- **REQ-8 (Battery Visualization):** Battery percentage must be color-coded dynamically (Green: >=60%, Orange: 25-59%, Red: <25%).
- **REQ-9 (Empty State):** If a hub has zero available vehicles (e.g. Whitefield ITPL Hub), the system must show an empty state illustration instructing the user to explore adjacent hubs.

### 3.4 Feature: Concurrency-Safe Booking Engine (High Priority)
#### 3.4.1 Description and Priority
Enables a rider to lease a vehicle. Crucial protection against double booking.
#### 3.4.2 Functional Requirements
- **REQ-10 (Lease Validation):** System must prevent a rider from booking a vehicle if they already have an active rental.
- **REQ-11 (Double-Booking Block):** Before booking, the system must check the vehicle status inside a Room Database atomic transaction (`withTransaction`). If another user booked it in the interim, the system must abort and display an error.
- **REQ-12 (Status Transition):** Upon successful booking, the vehicle status must transition to `'BOOKED'` and a new active Rental record must be inserted.

### 3.5 Feature: Active Ride Management & Termination (High Priority)
#### 3.5.1 Description and Priority
Enables users to manage their active ride and release the vehicle.
#### 3.5.2 Functional Requirements
- **REQ-13 (Active Alert Panel):** If an active rental exists, an prominent "Active Rental Alert" card must be pinned to the top of the Home Screen showing the Vehicle ID, starting hub, and starting time.
- **REQ-14 (Rental Termination):** Clicking "End Rental" must flag the active rental record as `'COMPLETED'`, record the end timestamp, and release the vehicle's status back to `'AVAILABLE'`.

### 3.6 Feature: Ride Ledger History (Medium Priority)
#### 3.6.1 Description and Priority
Shows historical leases for transparency.
#### 3.6.2 Functional Requirements
- **REQ-15 (Sorted Ledgers):** Completed leases must be displayed under the "Ride History" tab, sorted in descending chronological order (newest first).

---

## 4. Non-Functional Requirements
### 4.1 Security
- SQLite entities are isolated to the app sandbox.
- Users' passwords are saved securely in local storage within SQLite database tables.

### 4.2 Performance
- Room queries return Coroutine Flows (`Flow<T>`) to guarantee non-blocking, asynchronous UI emissions.
- Database access must never block the main thread.

### 4.3 Compatibility
- **Minimum SDK:** Android API Level 24 (Nougat).
- **Target SDK:** Android API Level 36.
