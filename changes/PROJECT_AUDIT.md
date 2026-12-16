# Homexa project audit and changes

## Database
The original project was connected to local SQLite for account registration, login,
booking creation and per-user booking history. The Application opens the database
via SQLiteOpenHelper. No remote backend or Firebase is configured.

The updated database remains local SQLite, named HomexaDB, version 2:
- users: unique case-insensitive email, name, phone, password hash and salt, created time.
- bookings: owner user ID, service/provider snapshot, date/time, address, note, estimated
  price, payment method, status, creation time and request token.
- providers: 15 demonstration providers in the five original categories, with names,
  rating, experience, price, description and avatar. Seeded on fresh installation
  or v1 migration. The provider catalog is read-only: no provider admin or portal.
- Foreign keys and booking-owner index preserved; unique (user_id, request_token)
  index prevents duplicate submissions of the same request. Existing rows retained.
- New booking prices use the selected provider's starting price + PKR 150 service fee.
  Existing v1 bookings retain their original stored prices; they are not repriced.
- Password hashes use existing PBKDF2 plus random salt; no plaintext password stored.
  This is a local student/demo app, not production-grade identity security.

## What was changed
- Registered ServicesActivity; implemented all five category links and catalog search.
- Wired Home / Services / My Bookings bottom navigation and highlighted current tab.
- Provider details and booking use the selected provider ID, not a fixed XML sample.
- Home displays actual current user's most recent booking or empty state.
- Added logout and corrected non-remembered session persistence and login back stack.
- Preserved existing UI theme and layouts; shared provider-card binding logic.
- Added future time-slot validation and booking retry idempotency.
- Booking success now states that a local request was submitted (Pending).
- Unintegrated JazzCash option is visibly unavailable; Cash on Delivery remains
  a recorded preferred payment method, not a financial transaction.
- Removed misleading live reviews/promotion claims in active screens.
- Disabled application backup and made async callbacks ignore destroyed activities.
- Original category layouts and empty adapter classes remain as legacy UI previews;
  actual category flows use the shared Services screen.

## Verification performed in this environment
- Python host test: parsed every app XML file and checked local resource references.
- Java compiler parser: syntax checked all Java files at Java 17 source level;
  no Android type resolution, resource compilation or APK generation.
- Host SQLite tests use the Java schema definitions and original seed strings:
  fresh v2 creation, 15 providers / 5 categories, schema migration preserving
  old data, duplicate case-insensitive email, duplicate booking request token,
  nonexistent user foreign key, negative price, invalid status, user-scoped
  lookup, foreign key integrity and database integrity.
- Reproducible commands: python3 checks/verify_project.py ; java checks/ParseJava.java

## Still requires Android Studio runtime verification
Gradle 8.2.1 wrapper successfully launched with JDK 17. An assembleDebug
attempt stopped during AGP dependency resolution because the environment could
not reach the Google/Maven repositories. Android SDK and emulator are also not
installed. No APK was generated and no touchscreen runtime tests were performed.
The Gradle-fixed edition includes official Gradle 8.2.1 wrapper scripts and JAR,
with verified and pinned checksums. See OPEN_PROJECT.txt for JDK 17 and SDK 34.
Do not treat host checks as a successful Android build.

Manual acceptance checklist:
1. Launch / sign up; valid account; reject bad email, duplicate email, invalid phone,
   short password and non-matching confirmation.
2. Wrong password fails; correct password works; logout clears session; Remember me
   survives process restart only when selected.
3. Browse each category; verify three distinct providers; search match/no match;
   open each provider and check details, price and chosen service.
4. Reject no date, past date/time, short address, excessive notes; select future
   slot and submit COD; verify total matches booking history.
5. Rotate before/after submit and retry; verify only one row per request token.
6. Verify My Bookings upcoming/previous sections and Home recent booking; relaunch.
7. Sign up second user and confirm no access to first user's booking history.
8. Check bottom navigation selection, back navigation and phone screen layouts.
9. Install v2 over v1 with existing records and inspect database tables.
10. Verify JazzCash is unavailable, no provider is contacted, and Pending means local only.

## Scope and limitations
This is a customer-side offline prototype, not a multi-user live marketplace.
Provider ratings, descriptions, availability and prices are demonstration data.
Booking status transitions, provider/admin accounts, real marketplace availability,
payment gateway, password recovery, online synchronization and server authorization
are not implemented. Local SQLite is appropriate for an offline academic demo,
but a real customer/provider deployment requires a shared backend.
