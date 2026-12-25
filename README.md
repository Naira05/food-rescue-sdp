# Food Rescue – Surplus Food Donation System

A Java application that connects food donors with volunteers and beneficiaries. Donors share surplus food, volunteers claim and pick it up, beneficiaries request food, and administrators manage users, donation types and records. The system also supports payments, events, volunteer tasks, food distributions and impact reports.

## Design patterns used

| Pattern | Where | What it does here |
|---|---|---|
| MVC | `MVC/` | Separates the UI (`view`), logic (`controller`) and data (`donation`, `user`, `database`). |
| Observer | `ObserverDP/` | `DonationModel` announces donation events. `DonationView`, `DonorNotification` and `AdminNotification` react to changes. |
| Strategy | `StrategyDP/` | `CommunicationManager` sends messages through interchangeable `EmailStrategy` and `APPStrategy`. |
| Decorator | `DecoratorDP/` | `ReceiptDecorator` and `TaxDocumentDecorator` add receipts and donation documents to `BasicDonationOperation`. |
| Factory Method | `FactoryDP/` | `CashCreator`, `FoodCreator` and `GoodsCreator` create and validate different donation types. |
| Singleton | `SingletonDP/` | `SystemConfig` holds shared settings, including organisation information and tax deduction settings. |
| Command | `CommandDP/` | `DonationCommand` and concrete commands execute donation actions and support undo. `CommandInvoker` maintains command history. |
| Adapter | `AdapterDP/` | `CardPaymentAdapter` and `EWalletPaymentAdapter` provide a common `PaymentGateway` interface for different payment APIs. |
| Facade | `FacadeDP/` | `FoodRescueFacade` provides one entry point for complete operations involving donations, payments, volunteers, events, distributions and reports. |
| Template Method | `TemplateDP/` | `AdminPage` and `ReportGenerator` define fixed execution steps while subclasses implement specific pages and reports. |
| State | `StateDP/` | `DonationLifecycle` controls donation status transitions through `AvailableState`, `ClaimedState`, `PickedUpState`, `DeliveredState` and `ExpiredState`. |
| Proxy | `ProxyDP/` | `AdminProtectionProxy` checks administrator permissions and logs access attempts. `VirtualImpactReportProxy` delays report calculation and caches the result. |
| Core Module Management | `CoreModule/` | `ModuleManager` manages application modules through the `CoreModule` interface, allowing modules to be started, stopped, enabled and disabled at runtime. |

## Requirements

- Java 17 or newer.
- The libraries in `lib/` (SQLite driver and Jakarta Mail), already included.
- No separate database server is required. Data is stored in a local SQLite file, `foodrescue.db`, which is created on the first run.

## Project structure

```text
food-rescue-sdp/
|__ Codes/
|   |__ src/
|   |   |__ Main.java             console application and self-test
|   |   |__ Server.java           web server and basic API routes
|   |   |__ PatternRoutes.java    API routes for Phase 2 features
|   |   |
|   |   |__ MVC/
|   |   |   |__ controller/       DonationController, UserController, AdminPanel
|   |   |   |__ donation/         Donation, DonationModel
|   |   |   |__ user/             User, Donor, Volunteer, Beneficiary, Admin
|   |   |   |__ database/         Database and repositories
|   |   |   |__ view/             DonationView, menus and control panels
|   |   |
|   |   |__ ObserverDP/           Observer pattern (Phase 1)
|   |   |__ StrategyDP/           Strategy pattern (Phase 1)
|   |   |__ DecoratorDP/          Decorator pattern (Phase 1)
|   |   |__ FactoryDP/            Factory Method (Phase 1)
|   |   |   |__ Creator/
|   |   |   |__ Product/
|   |   |__ SingletonDP/          Singleton pattern (Phase 1)
|   |   |
|   |   |__ CommandDP/            Command pattern (Phase 2)
|   |   |__ AdapterDP/            Adapter and payment integration (Phase 2)
|   |   |__ FacadeDP/             Facade pattern (Phase 2)
|   |   |__ TemplateDP/           Template Method (Phase 2)
|   |   |   |__ Admin/
|   |   |   |__ Report/
|   |   |__ StateDP/              State pattern (Phase 2)
|   |   |__ ProxyDP/              Proxy pattern (Phase 2)
|   |   |__ CoreModule/           Core module management (Phase 2)
|   |
|   |__ web/                      index.html, style.css, app.js, patterns.js
|
|__ lib/                          SQLite driver and Jakarta Mail
|__ docs/                         project report and class diagram (PDF)
|__ specs/                        course task specifications
|__ mail.properties.example       template for the email settings
|__ README.md
```

## How to run

### Option A – IntelliJ IDEA

1. Open the root folder `food-rescue-sdp` as a project. The libraries in `lib/` are already configured.
2. Go to **Run → Edit Configurations → + → Application**.
3. Set **Main class** to `Server` and **Working directory** to the `Codes` folder.
4. Run it, then open **http://localhost:8080** in a browser.

For the console version, create a second configuration with main class `Main`, program argument `interactive`, and working directory `Codes`.

### Option B – Command line

From the root folder (`food-rescue-sdp`):

**Windows (PowerShell)**
```
javac -encoding UTF-8 -cp "lib/*" -d out (Get-ChildItem -Recurse Codes\src -Filter *.java).FullName
java -Dweb.dir=Codes/web -cp "out;lib/*" Server
```

**macOS / Linux**
```
javac -encoding UTF-8 -cp "lib/*" -d out $(find Codes/src -name "*.java")
java -Dweb.dir=Codes/web -cp "out:lib/*" Server
```

Then open **http://localhost:8080**.

Useful options (add before `-cp`):

| Option | Meaning | Default |
|---|---|---|
| `-Dport=8081` | Use another port | `8080` |
| `-Ddb.url=jdbc:sqlite:path/to/file.db` | Use another database file | `foodrescue.db` in the working folder |
| `-Dweb.dir=Codes/web` | Location of the web pages | `web` |

### Email setup

Emails are sent through Gmail. Without this setup the application still runs, but no email is sent.

1. In the Google account of the sender, turn on 2-Step Verification and create an **app password**.
2. Copy `mail.properties.example` to `mail.properties` in the root folder and fill in the address and the app password. This file is ignored by Git.
3. Send a test email:

```
java -cp "out;lib/*" StrategyDP.EmailDemo someone@example.com
```

The environment variables `MAIL_SENDER` and `MAIL_PASSWORD` can be used instead of the file.
By default, the administrator gets emails and donors get in-app messages.

### Console application and self-test

```
java -cp "out;lib/*" Main               # scripted demo with automatic checks (temporary database)
java -cp "out;lib/*" Main interactive   # real console app (sign up / log in)
```

(Use `:` instead of `;` on macOS / Linux.)

The scripted demo exercises sign-up, login, donations, claiming, admin actions, persistence and every
pattern, and ends with a summary such as `N checks passed, 0 failed`.

## What each role can do

- **Donor:** share cash, food or goods, pay for cash donations, view their own donations, receipts and tax documents, edit their profile, receive notifications.
- **Volunteer:** see available donations, claim a pickup, mark it as picked up and delivered, log hours, view assignments and certificate.
- **Beneficiary:** browse and claim available food, confirm that it was received, send food requests, see what they received.
- **Admin:** list and remove users, manage donation types (add, rename, remove), view and update donation records, delete donations, undo changes, refund payments, hand out food, manage events and modules, generate reports.

Donation statuses: `AVAILABLE`, `CLAIMED`, `PICKED_UP`, `DELIVERED`, `EXPIRED`.

## Notes

- Database files (`*.db`) are local data and should not be committed to Git.
- Never commit passwords or access keys. The email password belongs in `mail.properties`, which Git ignores.
- The payment provider classes are simulations; no real financial transactions take place.
