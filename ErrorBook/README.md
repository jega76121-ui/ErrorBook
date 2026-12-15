# ErrorBook - Programming Error Knowledge Base

A complete web application (Spring Boot 3.5 + SQLite + plain HTML/CSS/JavaScript) where you can search
programming errors and read their causes, explanation, solution steps and corrected code.
An administrator can add, edit and delete errors, categories and programming languages.

**Everything runs from this one folder.** No MySQL, XAMPP, Docker, Node.js or separate frontend server is needed.
The database is a single file (`data/errorbook.db`) that the app creates by itself.

---

## 1. What you need

* **Windows 10 or 11**
* **Java 21 JDK** (a JDK, not only a JRE). Check it: open *Command Prompt* and type `java -version` and `javac -version`.
  Both should say 21 (or newer). If not, install "Temurin 21 JDK" from <https://adoptium.net>.
* **Internet access for the first start only** (the first build downloads Maven and the libraries once).

## 2. Extract the ZIP

Right-click `ErrorBook-Complete.zip` -> **Extract All...** and choose a simple folder such as `C:\Projects`.
Do not run the files from inside the ZIP. Open the extracted `ErrorBook` folder in VS Code if you want to read the code
(*File -> Open Folder*).

## 3. Start the application

Double-click **`run.bat`** (or type `run.bat` in the VS Code terminal).

It will check Java, build the project (first time only, 1-3 minutes), start the server and open your browser at
**<http://localhost:8080>**. Keep the black window open while you use the app.

### First login (admin)

On the very first start ErrorBook creates the administrator account:

* Username: `admin`
* Password: a **random password** that is printed in the black window and saved in `data\admin-credentials.txt`

Open <http://localhost:8080/login.html>, sign in, then click **Change password** in the admin sidebar.
Once you change the password, `admin-credentials.txt` is deleted automatically.

Prefer to choose the first password yourself? Copy `.env.example` to `.env`, remove the `#` in front of
`ERRORBOOK_ADMIN_PASSWORD=` and type your password (8+ characters) *before the first start*.
(Passwords are stored only as BCrypt hashes. If you forget the password, stop the app, delete `data\errorbook.db`
*or* ask for help - see Troubleshooting.)

## 4. Stop the application

* Press **Ctrl+C** in the black window (answer `Y` if asked), or just close the window, **or**
* double-click **`stop.bat`** - it asks the app to shut down safely and waits until it has stopped.

## 5. Where is my data?

Everything is in **`data\errorbook.db`** (an SQLite file). It is created on the first start, filled with 8 languages,
8 categories and 21 example errors **once**, and **never deleted or reset on restart**. Records you add or delete stay that way.
Logs are written to `logs\errorbook.log`.

### Back up the database

1. Stop ErrorBook (`stop.bat`).
2. Copy the file `data\errorbook.db` to a safe place (USB stick, cloud drive...).
3. To restore: stop ErrorBook, replace `data\errorbook.db` with your copy, start again.

To start completely fresh, stop the app and delete `data\errorbook.db`.
(The sample data and a new random admin password are created again.)

## 6. Using the app

| Page | Address |
|------|---------|
| Home (search, languages, categories, popular) | <http://localhost:8080/> |
| Explore all errors (search, filters, sorting, pages) | <http://localhost:8080/errors.html> |
| Admin sign in | <http://localhost:8080/login.html> |
| Admin panel (dashboard, errors, categories, languages) | <http://localhost:8080/admin.html> |

Use the moon/sun button in the top bar to switch between dark and light theme.

## 7. Settings (optional)

Copy `.env.example` to `.env` and change what you need (port, first admin name/password, database location).
Settings are read each time `run.bat` starts. Restart the app after changing them.

## 8. For developers

```
mvnw.cmd test          run the automated tests
mvnw.cmd package       build target\errorbook.jar
java -jar target\errorbook.jar
```
Structure: `src/main/java/com/errorbook` (`config`, `controller`, `entity`, `repository`, `service`, `dto`,
`exception`, `security`), `src/main/resources/static` (frontend), `src/main/resources/db/schema.sql` (tables).
REST API: `/api/errors`, `/api/categories`, `/api/languages`, `/api/dashboard/statistics`, `/api/auth/*`.
Read access is public; every write needs an admin login (session cookie + CSRF token).
See `TESTING.md` for what was verified and how to test the complete app yourself.

## 9. Troubleshooting

| Problem | What to do |
|---------|------------|
| `Java was not found` | Install the Java 21 JDK, close the window, open a new one, run `run.bat` again. |
| `Java ... is too old` | Install Java 21 and/or set `JAVA_HOME` to the Java 21 folder. |
| `only a runtime (JRE)` | Install the **JDK** (it contains `javac`). |
| Build fails while downloading | Check your internet connection / proxy. Then delete the `target` folder and run again. |
| `Port 8080 is already in use` | Run `stop.bat`. Or copy `.env.example` to `.env` and set `ERRORBOOK_PORT=8081`. |
| Browser shows "can't connect" | Wait until the black window says ErrorBook is ready, then refresh. |
| Forgot the admin password | Stop the app. Delete `data\errorbook.db` (this also deletes your own records - back it up first if needed) and start again for a new random password. |
| Windows Defender / antivirus blocks | Allow Java (`java.exe`) for this folder. |
| Something else | Read the red `[ERROR]` text in the black window and `logs\errorbook.log`. |
