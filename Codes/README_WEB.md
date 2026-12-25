# Food Rescue – Web UI

Files:

```
Codes/web/      index.html, style.css, app.js, patterns.js
Codes/src/      Server.java (basic routes), PatternRoutes.java (Phase 2 routes)
lib/            SQLite driver and Jakarta Mail
```

Run from the root folder `food-rescue-sdp`:

```
javac -encoding UTF-8 -cp "lib/*" -d out $(find Codes/src -name "*.java")
java -Dweb.dir=Codes/web -cp "out:lib/*" Server
```

On Windows, use the PowerShell commands in the main `README.md`. Then open http://localhost:8080.

## Where each pattern is in the web app

| Pattern | Admin page | Other roles |
|---|---|---|
| MVC | whole app | all roles |
| Singleton | Impact & access | donor: Receipts & tax; volunteer: Hours & certificate |
| Factory Method | Donations (add) | donor: New donation (Cash / Food / Goods) |
| Adapter | Payments | donor: Payments (card or e-wallet) |
| Decorator | – | donor: Receipts & tax |
| Facade | Quick actions | used when creating, claiming and paying |
| Proxy | Impact & access | – |
| Observer | Live activity | Notifications; Follow button on donations |
| Strategy | Notifications | donors get in-app messages, the admin gets email |
| State | Donations | volunteer: My assignments; beneficiary: Available food |
| Command | Edit & undo | – |
| Template Method | Reports | – |
| Core modules | Modules & teams, Events | volunteer: Hours & certificate; beneficiary: My impact |

## Notes

- Payments and claims are saved in the database.
- Template pages and reports print to the console, so the server captures that output for the page.
- `EmailStrategy` stops waiting after 5 seconds, so an offline machine does not freeze the server.
- The email account is read from `mail.properties`. See "Email setup" in the main `README.md`.
