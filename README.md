<!-- Header banner in the admin panel's colors (#0d6efd → #0dcaf0) -->
<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0d6efd,100:0dcaf0&height=220&section=header&text=LightPage&fontSize=80&fontColor=ffffff&fontAlignY=35&desc=An%20alternative%20to%20WordPress.&descAlignY=64&descSize=22&animation=fadeIn" alt="LightPage" width="100%">
</p>

<p align="center">
  <b>A lightweight, self-hosted CMS written in Java.</b><br>
  Start the server from a desktop app, then build your website in the browser with a drag-and-drop editor.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java_25-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java">
  <img src="https://img.shields.io/badge/JavaFX-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white" alt="JavaFX">
  <img src="https://img.shields.io/badge/Javalin-0B5394?style=for-the-badge" alt="Javalin">
  <img src="https://img.shields.io/badge/SQLite-07405E?style=for-the-badge&logo=sqlite&logoColor=white" alt="SQLite">
  <img src="https://img.shields.io/badge/Bootstrap-8511FA?style=for-the-badge&logo=bootstrap&logoColor=white" alt="Bootstrap">
  <img src="https://img.shields.io/badge/version-0.1-0d6efd?style=for-the-badge" alt="Version 0.1">
</p>

<p align="center">
  <a href="#-screenshots">Screenshots</a> •
  <a href="#-features">Features</a> •
  <a href="#%EF%B8%8F-tech-stack">Tech Stack</a> •
  <a href="#-getting-started">Getting Started</a> •
  <a href="#%EF%B8%8F-roadmap">Roadmap</a>
</p>

<img src="https://capsule-render.vercel.app/api?type=rect&color=0:0d6efd,100:0dcaf0&height=4" width="100%">

## 📸 Screenshots

<!-- Put screenshots in a "screenshots" folder in this repo. A GIF of the editor in action looks best. -->
<p align="center">
  <img src="screenshots/dashboard.png" width="49%" alt="Admin dashboard">
  <img src="screenshots/editor.png" width="49%" alt="Visual editor">
</p>
<p align="center">
  <img src="screenshots/desktop-app.png" width="40%" alt="Desktop control panel">
</p>

## ✨ Features

| | Feature | |
|:-:|---|:-:|
| 🖥️ | **Desktop control panel.** Start and stop the server, and watch RAM, uptime, pages and accounts live. | ✅ |
| 🎨 | **Visual editor.** Build pages with drag and drop, powered by GrapesJS. No HTML needed. | ✅ |
| 📄 | **Page manager.** Create, edit and delete pages. Reset the home and 404 pages to their defaults. | ✅ |
| 👥 | **Accounts.** Create and delete admin accounts, change passwords, plus a superadmin role. | ✅ |
| 📊 | **Dashboard.** Live server stats with charts. | ✅ |
| 📜 | **System logs.** Logins, failed logins and page changes, all in one place. | ✅ |
| 🧠 | **RAM limit.** Set a memory limit (256 MB / 512 MB / 1 GB) and get warned when it's exceeded. | ✅ |
| 🔒 | **Protected admin area.** The admin panel and its API need a login. | ✅ |

## 🛠️ Tech Stack

| Layer | Tech |
|---|---|
| **Desktop app** | Java 25, JavaFX 21 (FXML) |
| **Web server** | Javalin 6, Jackson |
| **Database** | SQLite (`sqlite-jdbc`) |
| **Admin panel** | Bootstrap 5, Bootstrap Icons, Chart.js |
| **Page editor** | GrapesJS with the webpage preset |
| **Build** | Maven (wrapper included) |

## 🚀 Getting Started

### 1. Requirements

- **JDK 25** or newer

That's it. Maven comes with the project (`mvnw`), and the SQLite database creates itself on first start.

### 2. Download

```bash
git clone https://github.com/vojtaucz/LightPage.git
cd LightPage
```

### 3. Run it

```bash
# Windows
mvnw.cmd javafx:run

# macOS / Linux
./mvnw javafx:run
```

Run it from the project folder, because LightPage serves your pages from `src/main/resources/public`.

### 4. Open your site

Click **Start Server** in the desktop app, then open:

| | Address |
|---|---|
| 🌐 **Your website** | http://localhost:3724 |
| 🔐 **Admin panel** | http://localhost:3724/admin |

The default login is **`root` / `root`**.

> [!WARNING]
> Change the root password in **Admin panel → Accounts** straight after your first login.

<details>
<summary><b>📁 Project structure</b></summary>

```
LightPage/
├── src/main/java/vojtechusela/xyz/lightpage/
│   ├── Launcher.java          # entry point
│   ├── gui/                   # JavaFX desktop control panel
│   ├── server/                # Javalin server, page and API routes
│   └── db/                    # SQLite: users and logs
├── src/main/resources/public/
│   ├── pages/                 # your website's pages
│   ├── adminpanel/            # dashboard, editor, pages, accounts, logs
│   └── protected/             # default templates for resetting pages
└── pom.xml
```

</details>

## 🗺️ Roadmap

- [x] Desktop control panel with live stats
- [x] Drag-and-drop page editor
- [x] Admin accounts with roles
- [x] System logs
- [ ] Hash passwords
- [ ] Image and file uploads
- [ ] Themes and templates
- [ ] One-click build into a single runnable `.jar`

<p align="center">
  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0dcaf0,100:0d6efd&height=120&section=footer" width="100%">
</p>

<p align="center">Made by <a href="https://github.com/vojtaucz">vojtaucz</a> · <a href="https://vojtechusela.xyz">vojtechusela.xyz</a></p>
