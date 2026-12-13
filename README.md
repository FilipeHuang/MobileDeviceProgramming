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

## Start the back end

```
copy .env.example .env      # then set JWT_SECRET and INTERNAL_KEY
docker compose up -d --build
```

Health check: 
```
curl http://localhost:8001/health
curl http://localhost:8002/health
curl http://localhost:8003/health
curl http://localhost:8004/health
curl http://localhost:8005/health
curl http://localhost:8006/health
```

## Run the app

1. Open `mobile` in Android Studio and start an emulator or connect a phone.
2. Forward the ports so the app reaches the services on your computer:

```
adb reverse tcp:8001 tcp:8001
adb reverse tcp:8002 tcp:8002
adb reverse tcp:8003 tcp:8003
adb reverse tcp:8004 tcp:8004
adb reverse tcp:8005 tcp:8005
adb reverse tcp:8006 tcp:8006
```

3. Run the `app` configuration.

## Test accounts

Register `alice` and `bob` in the app (or use the accounts you already created), then try: alice follows bob, bob publishes a post, alice sees the notification in Inbox > Activity log.

## Features

- Visitors: browse and search posts, search users, open public profiles.
- Registered users: publish (text, category, tags, camera/gallery photo, GPS), comment, rate 1-5, like, follow, message, favourite lists, share posts, notifications.
- Sorting: Recent, Popular, Top rated, Most viewed, For you.
- Dashboard with views, likes, comments and rating histogram.
- Farm game: plant, harvest, steal, trade, coins earned from post scores.
- Offline: last feed cached on the phone; offline banner; actions disabled without connection.

## Report

See the submitted PDF report for module design, data model, APIs and interface.
