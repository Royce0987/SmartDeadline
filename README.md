# 🎯 SmartDeadline

**Transforming the chaos of syllabi and deadlines into a streamlined, stress-free schedule.**

SmartDeadline is your intelligent academic companion. It leverages cutting-edge Machine Learning (OCR) and Voice Recognition technologies to effortlessly extract tasks from your environment and orchestrates your academic life with timely, intelligent notifications. Say goodbye to manual data entry and missed assignments!

## ✨ Key Features

*   **📷 Smart Scan (OCR):** Instantly extract course names and due dates from physical syllabi or assignment sheets using ML Kit.
*   **🎙️ Voice Tasks:** Speak your deadlines into existence! Use voice commands to quickly log assignments on the go.
*   **⏰ Intelligent Notifications:** Never miss a deadline with persistent background alerts and reminders to keep you on track.
*   **🗂️ Local Persistence:** Fast, offline-first data storage powered by Room Database architecture.
*   **🎨 Material 3 Design:** A sleek, modern, and highly responsive user interface built using Jetpack Compose.

---

## 🏗️ System Architecture

SmartDeadline uses a standard MVVM (Model-View-ViewModel) architecture to ensure a robust and maintainable codebase.

### Global Architecture Flow

```mermaid
graph TD
    A[User] -->|Voice Command| B(Voice Recognizer)
    A -->|Camera Scan| C(ML Kit OCR Extractor)
    A -->|Manual Entry| D(UI / Form Input)
    
    B --> E{Task ViewModel}
    C --> E
    D --> E
    
    E --> F(Repository)
    F --> G[(Room Local Database)]
    
    G -->|Triggers| H(Notification Worker)
    H -->|Alerts| A
```

### Class Diagram

```mermaid
classDiagram
    %% Core Entity
    class Assignment {
        +Int id
        +String title
        +String courseName
        +Long dueDate
        +Long alertTime
        +String status
    }
    
    %% Data Access
    class AssignmentDao {
        <<interface>>
        +insertAssignment(Assignment)
        +updateAssignment(Assignment)
        +deleteAssignment(Assignment)
        +getAllAssignments() Flow~List~Assignment~~
    }
    
    %% Repository Pattern
    class AssignmentRepository {
        +Flow~List~Assignment~~ allAssignments
        +insert(Assignment)
        +update(Assignment)
    }
    
    %% UI State Management
    class TaskViewModel {
        +StateFlow~List~Assignment~~ tasks
        +addAssignment(title, course, date)
        +processVoiceCommand(text)
        +processImageText(text)
    }
    
    AssignmentDao --> Assignment : Manages
    AssignmentRepository --> AssignmentDao : Uses
    TaskViewModel --> AssignmentRepository : Depends on
```

---

## 🚀 Getting Started

To run this application locally:

1. Clone this repository.
2. Open the project in **Android Studio**.
3. Build and run the project on an emulator (API 26+) or a physical device.
4. Ensure you have granted Camera and Microphone permissions to access full capabilities.

---
*Built with ❤️ using Kotlin and Jetpack Compose.*
