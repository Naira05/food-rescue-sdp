# Food Rescue – Web UI (all design patterns)

Folder layout (next to `src`):
  web/index.html  web/style.css  web/app.js  web/patterns.js
  src/Server.java  src/PatternRoutes.java
  lib/sqlite-jdbc-<version>.jar   (+ the jakarta.mail jars you already use)

Run (from the project root, where `web/` lives):
  javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name "*.java")
  java  -cp "out:lib/*" Server            (Windows: use ; instead of :)
Open http://localhost:8080
Admin: sdpproject41@gmail.com / admin123

## Where each pattern is in the web app
Log in as the admin: the sidebar has a "Design patterns" section (Patterns map first).

| Pattern          | Page (admin)       | Also visible to                                   |
|------------------|--------------------|---------------------------------------------------|
| MVC              | whole app          | all roles                                         |
| Singleton        | Patterns map       | tax deduction (donor), certificate (volunteer)    |
| Factory Method   | Factory Method     | donor: "New donation" → Cash / Food / Goods tabs  |
| Adapter          | Adapter            | donor: Payments (card / e-wallet, refund)         |
| Decorator        | Decorator          | donor: Receipts & tax (receipt + tax document)    |
| Facade           | Facade             | claim / create / pay all go through it            |
| Proxy            | Proxy              | every admin call is logged by the Protection Proxy|
| Observer         | Observer           | donor: Notifications; Follow button on donations  |
| Strategy         | Strategy           | switch in-app / e-mail while running              |
| State            | State              | volunteer: My assignments (pick up → deliver)     |
| Command          | Command & undo     | Facade history                                    |
| Template Method  | Template Method    |                                                   |
| Core modules     | Core modules, Events | volunteer: Hours & certificate; beneficiary: My impact |

## Notes
- The pattern classes are unchanged. `PatternRoutes.java` only calls them and returns JSON.
- Template pages and reports print to the console, so the server captures that output for the page.
- Payments are kept in memory by `PaymentService`: they reset when the server restarts.
- `EmailStrategy` got 5 s SMTP timeouts, so an offline machine does not freeze the server.
- The Gmail app password is written in `EmailStrategy.java`. Anyone with the code can use it:
  create a new app password and read it from an environment variable instead.


## Developer note: page names vs. patterns (not shown to users)
| Page in the UI | Pattern behind it |
|---|---|
| Add donation | Factory Method |
| Donation progress | State |
| Payments | Adapter |
| Documents | Decorator |
| Reports | Template Method |
| Quick actions | Facade |
| Activity | Observer |
| Edit history | Command |
| Access & impact report | Proxy (protection + virtual) |
| Notification settings | Strategy |
| Features | Core modules |
