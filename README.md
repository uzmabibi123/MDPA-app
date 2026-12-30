<div align="center">

# 🚀 MDPA App

<img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=22&pause=1000&color=36BCF7&center=true&vCenter=true&width=650&lines=Plan+your+software+project;Model+with+UML+diagrams;Generate+code+from+models;Reverse+engineer+source+code" alt="Plan, model, generate and reverse engineer" />

**A mobile workspace for software design and development.**

![Android](https://img.shields.io/badge/Android-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?logo=openjdk&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-02303A?logo=gradle&logoColor=white)
![SQLite](https://img.shields.io/badge/SQLite-003B57?logo=sqlite&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-FFCA28?logo=firebase&logoColor=black)
![Min SDK](https://img.shields.io/badge/Min%20SDK-24-blue)

[Overview](#-overview) • [Features](#-features) • [Workflow](#-workflow) • [Setup](#-getting-started) • [Structure](#-project-structure)

</div>

---

## 📌 Overview

MDPA App brings software project planning, UML modeling, code generation and reverse engineering into one Android application. Create and manage projects, organize requirements, define use cases and classes, and export project reports.

## ✨ Features

| Module | What you can do |
|---|---|
| 📋 Requirements | Manage functional and non-functional requirements |
| 👤 Use cases | Add actors and visualize use cases |
| 🧩 Class diagrams | Define classes, fields, methods and inheritance |
| 💻 Code generation | Generate class skeletons in multiple languages |
| 🔄 Reverse engineering | Convert source code into project model information |
| 📁 My Projects | Manage projects and import ZIP files |
| 🗂️ Templates | Start with pre-built project content |
| 📊 Progress | Track saved items across modules |
| 🧠 OOP concepts | Explore concepts detected in project classes |
| 📄 PDF reports | Export project reports |
| ☁️ Cloud sync | Synchronize projects with Firebase Realtime Database |
| 🌐 Web service | Fetch sample ideas and submit a project to a sample API |

## 🔀 Workflow

```mermaid
flowchart TD
    A[Register or log in] --> B[Create or open project]
    B --> C[Add requirements]
    C --> D[Define use cases]
    D --> E[Model classes and relationships]
    E --> F[Generate code]
    E --> G[Export PDF report]
    B --> H[Cloud sync]
    I[Source code] --> J[Reverse engineering]
    J --> E
    classDef start fill:#16324f,stroke:#38bdf8,color:#fff;
    classDef model fill:#14532d,stroke:#4ade80,color:#fff;
    classDef output fill:#4c1d95,stroke:#a78bfa,color:#fff;
    class A,B start;
    class C,D,E,J model;
    class F,G,H output;
```

## 🔍 Explore the modules

<details>
<summary><b>📋 Requirements &amp; UML modeling</b></summary>

Organize functional and non-functional requirements, add actors and use cases, and define classes with fields, methods and inheritance. Use the diagrams to visualize project structure.

</details>

<details>
<summary><b>💻 Code generation</b></summary>

Choose a target language and generate class skeletons from the project model. Generated code is a starting point; method bodies may require implementation.

</details>

<details>
<summary><b>🔄 Reverse engineering</b></summary>

Paste source code into the reverse engineering module or import a ZIP through My Projects. Convert the code and save the resulting information to the project modules.

</details>

<details>
<summary><b>☁️ Cloud synchronization</b></summary>

Enter your Firebase Realtime Database address in Cloud Sync and select **Save and sync now**. The app merges missing cloud items into local SQLite storage and uploads local items. Internet access and a properly configured database are required. Review Firebase security rules before using cloud sync.

</details>

<details>
<summary><b>📊 Project management &amp; reports</b></summary>

Create or manage saved projects, use templates, track progress, explore detected OOP concepts and export a PDF report.

</details>

## 🗣️ Supported languages

Code generation and reverse engineering support:

![Java](https://img.shields.io/badge/Java-ED8B00?logo=openjdk&logoColor=white)
![C++](https://img.shields.io/badge/C%2B%2B-00599C?logo=cplusplus&logoColor=white)
![C#](https://img.shields.io/badge/C%23-512BD4?logo=csharp&logoColor=white)
![Python](https://img.shields.io/badge/Python-3776AB?logo=python&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?logo=javascript&logoColor=black)

## 🛠️ Tech stack

| Layer | Technology |
|---|---|
| Application | Java, Android SDK |
| UI | AndroidX, Material Components, XML |
| Build | Gradle, Kotlin DSL |
| Local storage | SQLite |
| Cloud | Firebase Realtime Database REST interface |
| Networking | HTTP, JSON |
| Reports | PDF export |

## ⚙️ Getting started

### Prerequisites

- Android Studio
- Android SDK 36
- JDK compatible with the project's Gradle configuration
- Android device or emulator (API 24 or higher)

### Installation

1. Clone or download this repository.
2. Open the directory containing `settings.gradle.kts` in Android Studio.
3. Allow Gradle to sync and install any required SDK components.
4. Select a device or emulator and run the `app` module.

## 📂 Project structure

```text
MDPA_App/
├── app/
│   ├── src/main/
│   │   ├── java/com/example/mdpa_app/
│   │   │   ├── DiagramActivity.java
│   │   │   ├── CodeGenerator.java
│   │   │   ├── ReverseActivity.java
│   │   │   ├── DatabaseHelper.java
│   │   │   ├── CloudSyncActivity.java
│   │   │   └── ...
│   │   ├── res/
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
└── settings.gradle.kts
```

---

<div align="center">

**MDPA App** · Plan · Model · Generate

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:0f172a,100:2563eb&height=100&section=footer" width="100%" alt="Decorative footer" />

</div>
