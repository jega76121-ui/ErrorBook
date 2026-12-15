# Testing notes

## Automated tests (run on your computer)

```
mvnw.cmd clean test
```
`src/test/java/com/errorbook/ErrorBookApiTests.java` starts the whole application with a temporary SQLite file
(`target/test-db/errorbook-test.db`) and checks: sample data, listing, pagination, search, filters, sorting, details and
view counting, validation messages, that every write is rejected without admin login (401) or CSRF token (403),
login/logout, add/edit/delete of errors, categories and languages, the dashboard statistics and the admin page protection.

## Manual test of the finished application (about 5 minutes)

1. Double-click `run.bat`. The browser opens http://localhost:8080 and shows 21 errors in the statistics.
2. Type `null` in the home search box: suggestions appear. Press Enter: the explorer lists matches.
3. Explorer: choose a language, a category and a sort order; use the page buttons; click **Clear filters**.
4. Open an error: message, description, causes, explanation, steps, highlighted code and related errors are shown.
5. Admin Login: use the password printed in the console. Add an error, edit it, delete it (a confirmation appears).
6. Add a category and a language, then try to delete one that still has errors (a clear message is shown).
7. Close the app with `stop.bat`, start `run.bat` again: your changes are still there and the samples are not duplicated.
8. Dark/light button, narrow the browser window (mobile layout, admin menu button).
