# Farming Community - Mobile Device Programming

Android app (Kotlin, Jetpack Compose, MVVM) with six REST micro-services in Docker.

## Architecture

| Service | Port | Responsibility |
|---|---|---|
| users | 8001 | Registration, login (JWT), profiles, user search |
| content | 8002 | Posts, categories, photo upload, views, sorting, statistics |
| social | 8003 | Follows, likes, ratings, comments, favourite lists, sharing |
| notifications | 8004 | Notification inbox |
| messaging | 8005 | Direct messages |
| farming | 8006 | Farm game: plots, wallet, inventory, trades |

Every service has its own code, Docker image, REST API and SQLite database (`./data/<service>`).
Services call each other only for best-effort side effects (notifications, score updates).

## 1. Start the back end

Requires Docker Desktop. From the project root (Windows cmd), create the environment file:

    copy .env.example .env

The default values in `.env` work as they are (change them for any real deployment). Then start all services:

    docker compose up -d --build

Health check (Windows cmd). Each service must answer `{"status":"ok"}`:

    for %p in (8001 8002 8003 8004 8005 8006) do curl http://localhost:%p/health

## 2. Run the app on the Android emulator

1. Open the `mobile` folder in Android Studio and start an emulator (Device Manager). Wait until it has fully booted.
2. Double-click `adb-reverse.bat` in the project root. It finds `adb` automatically and forwards ports 8001-8006 from the emulator to your computer. It must list six `tcp:800x` entries. You do not need to run it again when you rebuild the app, only when the emulator restarts.
3. Press Run in Android Studio.

## Troubleshooting

- "Failed to connect to localhost": run `adb-reverse.bat` again (the emulator must be running).
- Still failing: run `docker compose ps` and make sure all six services are Up.

## Test accounts

Register `alice` and `bob` in the app (or use the accounts you already created), then try: alice follows bob, bob publishes a post, alice sees the notification in Inbox > Activity log.(password for both is `secret123`)
## Features

- Visitors: browse and search posts, search users, open public profiles.
- Registered users: publish (text, category, tags, camera/gallery photo, GPS), comment, rate 1-5, like, follow, message, favourite lists, share posts, notifications.
- Sorting: Recent, Popular, Top rated, Most viewed, For you.
- Dashboard with views, likes, comments and rating histogram.
- Farm game: plant, harvest, steal, trade, coins earned from post scores.
- Offline: last feed cached on the phone; offline banner; actions disabled without connection.

## Report

See the submitted PDF report for module design, data model, APIs and interface.