package com.errorbook.service;

import com.errorbook.entity.Category;
import com.errorbook.entity.ProgrammingError;
import com.errorbook.entity.ProgrammingLanguage;
import com.errorbook.repository.CategoryRepository;
import com.errorbook.repository.ErrorRepository;
import com.errorbook.repository.LanguageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inserts the starter languages, categories and example errors exactly once.
 * A flag in the app_settings table remembers that this happened, so restarting the app never duplicates
 * the samples and never brings back samples that you deleted.
 */
@Service
public class SampleDataService {

    private static final Logger log = LoggerFactory.getLogger(SampleDataService.class);
    private static final String FLAG = "sample_data_loaded";

    private record LanguageSeed(String name, String description, String color, String alias) {
    }

    private record CategorySeed(String name, String description, String icon) {
    }

    private record SeedError(String key, String title, String language, String category, String errorMessage, String keywords,
                             String description, String commonCauses, String explanation, String solutionSteps,
                             String correctedCode, List<String> related) {
    }

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final LanguageRepository languageRepository;
    private final CategoryRepository categoryRepository;
    private final ErrorRepository errorRepository;

    public SampleDataService(JdbcTemplate jdbc, TransactionTemplate transactions, LanguageRepository languageRepository,
                             CategoryRepository categoryRepository, ErrorRepository errorRepository) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.languageRepository = languageRepository;
        this.categoryRepository = categoryRepository;
        this.errorRepository = errorRepository;
    }

    public void seedIfNeeded() {
        Integer flagged = jdbc.queryForObject("SELECT COUNT(*) FROM app_settings WHERE setting_key = ?", Integer.class, FLAG);
        if (flagged != null && flagged > 0) {
            log.info("Sample data was loaded before - leaving your data untouched.");
            return;
        }
        boolean databaseHasData = languageRepository.count() > 0 || categoryRepository.count() > 0 || errorRepository.count() > 0;
        if (databaseHasData) {
            log.info("Database already contains records - skipping sample data.");
        } else {
            transactions.executeWithoutResult(status -> insertSamples());
            log.info("Sample languages, categories and errors inserted.");
        }
        jdbc.update("INSERT OR IGNORE INTO app_settings (setting_key, setting_value) VALUES (?, ?)", FLAG, "true");
    }

    private void insertSamples() {
        Map<String, ProgrammingLanguage> languages = new HashMap<>();
        for (LanguageSeed s : languageSeeds()) {
            ProgrammingLanguage l = new ProgrammingLanguage();
            l.setName(s.name());
            l.setDescription(s.description());
            l.setColor(s.color());
            l.setHighlightAlias(s.alias());
            languages.put(s.name(), languageRepository.save(l));
        }
        Map<String, Category> categories = new HashMap<>();
        for (CategorySeed s : categorySeeds()) {
            Category c = new Category();
            c.setName(s.name());
            c.setDescription(s.description());
            c.setIcon(s.icon());
            categories.put(s.name(), categoryRepository.save(c));
        }
        List<SeedError> seeds = errorSeeds();
        Map<String, ProgrammingError> saved = new HashMap<>();
        for (SeedError s : seeds) {
            ProgrammingError e = new ProgrammingError();
            e.setTitle(s.title());
            e.setLanguage(languages.get(s.language()));
            e.setCategory(categories.get(s.category()));
            e.setErrorMessage(s.errorMessage().strip());
            e.setKeywords(s.keywords());
            e.setDescription(s.description().strip());
            e.setCommonCauses(s.commonCauses().strip());
            e.setExplanation(s.explanation().strip());
            e.setSolutionSteps(s.solutionSteps().strip());
            e.setCorrectedCode(s.correctedCode().stripTrailing());
            saved.put(s.key(), errorRepository.save(e));
        }
        for (SeedError s : seeds) {
            ProgrammingError e = saved.get(s.key());
            for (String relatedKey : s.related()) {
                ProgrammingError other = saved.get(relatedKey);
                if (other != null && other != e) {
                    e.getRelatedErrors().add(other);
                }
            }
        }
    }

    private static List<LanguageSeed> languageSeeds() {
        return List.of(
                new LanguageSeed("Java", "Object-oriented language for back-ends, Android and enterprise software.", "#f89820", "java"),
                new LanguageSeed("Python", "Readable language for scripting, data science and web back-ends.", "#3776ab", "python"),
                new LanguageSeed("C", "Low-level systems language with manual memory management.", "#6b7fb5", "c"),
                new LanguageSeed("C++", "C with classes, templates and a large standard library.", "#00599c", "cpp"),
                new LanguageSeed("JavaScript", "The language of the web browser and of Node.js.", "#f7df1e", "javascript"),
                new LanguageSeed("HTML", "The markup language that gives web pages their structure.", "#e34f26", "xml"),
                new LanguageSeed("CSS", "The style sheet language that controls how pages look.", "#2965f1", "css"),
                new LanguageSeed("SQL", "The language for querying and changing relational databases.", "#0f9d8a", "sql"));
    }

    private static List<CategorySeed> categorySeeds() {
        return List.of(
                new CategorySeed("Syntax Error", "Code that breaks the grammar rules of the language.", "bi-code-slash"),
                new CategorySeed("Compilation Error", "Problems found by the compiler or linker before the program runs.", "bi-cpu"),
                new CategorySeed("Runtime Error", "Crashes and exceptions that happen while the program runs.", "bi-lightning-charge"),
                new CategorySeed("Type Error", "Values used in ways their type does not allow.", "bi-braces"),
                new CategorySeed("Logic Error", "The program runs but produces wrong results.", "bi-puzzle"),
                new CategorySeed("Memory Error", "Invalid memory access and crashes caused by it.", "bi-memory"),
                new CategorySeed("Database Error", "Problems with tables, constraints and queries.", "bi-database"),
                new CategorySeed("Layout & Rendering", "Pages that look wrong or do not show their content.", "bi-layout-text-window"));
    }

    private static List<SeedError> errorSeeds() {
        return List.of(
                new SeedError("npe", "NullPointerException", "Java", "Runtime Error",
                        """
                        Exception in thread "main" java.lang.NullPointerException: Cannot invoke "String.length()" because "name" is null
                        """,
                        "NullPointerException, NPE, null, reference",
                        "Thrown when your program uses an object reference that currently points to nothing (null), for example by calling a method on it.",
                        """
                        A variable was declared but never assigned an object
                        A method returned null and the result was used without checking
                        A field of an object was never initialised
                        An element of an array or collection is null
                        """,
                        "A Java variable holds either a reference to an object or null. Calling a method or reading a field through null gives the JVM no object to work with, so it stops with a NullPointerException. Since Java 14 the message even names the variable that was null.",
                        """
                        Read the stack trace and find the first line that points into your own code
                        Look at the variable named in the message and trace where it should have received a value
                        Initialise the variable, or fix the method that returned null
                        Add a null check or use Optional when null is a legitimate value
                        """,
                        """
                        public class Greeter {
                            public static void main(String[] args) {
                                String name = findUserName();   // may return null
                                if (name == null) {
                                    name = "Guest";             // safe default
                                }
                                System.out.println("Hello " + name + ", length " + name.length());
                            }

                            static String findUserName() {
                                return null;                    // nobody is logged in
                            }
                        }
                        """,
                        List.of("aioobe", "js-undefined")),

                new SeedError("aioobe", "ArrayIndexOutOfBoundsException", "Java", "Runtime Error",
                        """
                        Exception in thread "main" java.lang.ArrayIndexOutOfBoundsException: Index 5 out of bounds for length 5
                        """,
                        "array, index, bounds, loop, off-by-one",
                        "You asked an array for a position that does not exist.",
                        """
                        A loop uses <= array.length instead of < array.length
                        An index calculated from user input was not validated
                        The array is empty but the code reads element 0
                        """,
                        "Arrays start at index 0, so an array of length 5 has the valid indexes 0 to 4. Reading index 5 is outside the array, and Java refuses instead of reading random memory.",
                        """
                        Find the line in the stack trace that points to your code
                        Print the index and the array length just before that line
                        Change the loop condition to i < array.length, or validate the index first
                        """,
                        """
                        int[] scores = {70, 85, 90, 65, 100};

                        for (int i = 0; i < scores.length; i++) {      // < not <=
                            System.out.println(scores[i]);
                        }

                        for (int score : scores) {                     // no index, no mistake
                            System.out.println(score);
                        }
                        """,
                        List.of("npe", "cpp-range")),

                new SeedError("java-symbol", "cannot find symbol", "Java", "Compilation Error",
                        """
                        Main.java:5: error: cannot find symbol
                                System.out.println(count);
                                                   ^
                          symbol:   variable count
                          location: class Main
                        """,
                        "cannot find symbol, undeclared variable, typo, import",
                        "The compiler met a name (variable, method or class) that it has never been told about.",
                        """
                        A typo in a variable, method or class name (Java is case sensitive)
                        The variable is declared inside another block and is out of scope
                        A missing import statement for a class
                        A method is called on the wrong type
                        """,
                        "Before running, javac checks that every name you use has been declared and is visible at that line. The message shows the symbol it could not find and the class where it looked.",
                        """
                        Read the symbol and location lines of the message
                        Check spelling and capital letters
                        Make sure the variable is declared in a scope that includes the failing line
                        Add the missing import, for example import java.util.List;
                        """,
                        """
                        import java.util.List;

                        public class Main {
                            public static void main(String[] args) {
                                int count = 3;                       // declared before use
                                List<String> names = List.of("Ann", "Raj");
                                System.out.println(count + " " + names);
                            }
                        }
                        """,
                        List.of("java-lossy")),

                new SeedError("java-lossy", "incompatible types: possible lossy conversion from double to int", "Java", "Type Error",
                        """
                        error: incompatible types: possible lossy conversion from double to int
                        """,
                        "lossy conversion, double to int, cast, type mismatch",
                        "You tried to store a value with decimals in a variable that can only hold whole numbers.",
                        """
                        Assigning a double expression such as 5 / 2.0 to an int
                        Using Math.pow or Math.sqrt (they return double) with an int variable
                        Mixing long and int in the same assignment
                        """,
                        "Java does not narrow a type silently because information could be lost. A double can store 2.75, an int cannot, so the compiler asks you to say what you want: truncate with a cast or round explicitly.",
                        """
                        Decide whether you really need a whole number
                        If not, change the variable type to double
                        If yes, cast with (int) to truncate or use Math.round to round
                        """,
                        """
                        double price = 19.99;

                        int truncated = (int) price;              // 19
                        long rounded  = Math.round(price);        // 20
                        double exact  = price;                    // keep the decimals

                        System.out.println(truncated + " " + rounded + " " + exact);
                        """,
                        List.of("java-symbol")),

                new SeedError("py-indent", "IndentationError: unexpected indent", "Python", "Syntax Error",
                        """
                          File "app.py", line 3
                            print("Hello")
                        IndentationError: unexpected indent
                        """,
                        "IndentationError, indent, spaces, tabs",
                        "Python found a line that is indented differently from what the surrounding code allows.",
                        """
                        An extra space or tab at the start of a line
                        Mixing tabs and spaces in the same file
                        Pasting code from a web page with different indentation
                        """,
                        "Python uses indentation instead of braces to group statements. All lines of one block must be indented by the same amount, and a line may only be indented deeper after a line that ends with a colon.",
                        """
                        Open the file and go to the line number in the message
                        Make the indentation match the lines around it
                        Use 4 spaces everywhere and configure your editor to insert spaces when you press Tab
                        """,
                        """
                        def greet(name):
                            message = "Hello " + name     # 4 spaces
                            print(message)                # same level as the line above

                        greet("Asha")
                        """,
                        List.of("py-type")),

                new SeedError("py-type", "TypeError: can only concatenate str (not \"int\") to str", "Python", "Type Error",
                        """
                        Traceback (most recent call last):
                          File "app.py", line 2, in <module>
                            print("Age: " + age)
                        TypeError: can only concatenate str (not "int") to str
                        """,
                        "TypeError, concatenate, str, int, f-string",
                        "You tried to join text and a number with the + operator.",
                        """
                        Concatenating a string with the result of input() after converting it to int
                        Building a message with + and a number variable
                        """,
                        "The + operator joins two strings or adds two numbers, but Python will not guess how to mix them. You must convert the number to text yourself, or use an f-string which does it for you.",
                        """
                        Find the + that has a string on one side and a number on the other
                        Convert with str(number), or rewrite the line as an f-string
                        """,
                        """
                        age = 21

                        print("Age: " + str(age))      # explicit conversion
                        print(f"Age: {age}")           # f-string, preferred
                        """,
                        List.of("py-indent", "js-undefined")),

                new SeedError("py-module", "ModuleNotFoundError: No module named 'requests'", "Python", "Runtime Error",
                        """
                        Traceback (most recent call last):
                          File "app.py", line 1, in <module>
                            import requests
                        ModuleNotFoundError: No module named 'requests'
                        """,
                        "ModuleNotFoundError, import, pip, module, virtualenv",
                        "Python cannot find the package you tried to import in the interpreter that runs your script.",
                        """
                        The package was never installed with pip
                        pip installed it for a different Python version than the one running the script
                        The virtual environment is not activated
                        A file in your project has the same name as the module
                        """,
                        "import searches the folders of one specific Python installation. Packages from PyPI are only there after you install them, and each interpreter or virtual environment has its own set.",
                        """
                        Install the package with the same interpreter: python -m pip install requests
                        Activate your virtual environment before installing and running
                        Check that none of your own files is named requests.py
                        In VS Code choose the right interpreter (Ctrl+Shift+P, Python: Select Interpreter)
                        """,
                        """
                        # Terminal (once):  python -m pip install requests
                        import requests

                        response = requests.get("https://example.com")
                        print(response.status_code)
                        """,
                        List.of()),

                new SeedError("c-segfault", "Segmentation fault (core dumped)", "C", "Memory Error",
                        """
                        Segmentation fault (core dumped)
                        (Windows: Process returned -1073741819 (0xC0000005))
                        """,
                        "segmentation fault, segfault, pointer, scanf, memory",
                        "The program touched memory that does not belong to it and the operating system stopped it.",
                        """
                        Forgetting the & in scanf("%d", number)
                        Dereferencing a NULL or uninitialised pointer
                        Writing past the end of an array
                        Using memory after free()
                        """,
                        "C does not check pointers or array bounds. When the program reads or writes an address it does not own, the CPU raises a fault and the operating system terminates the process. scanf needs the address of the variable, so a missing & makes it write to a random address.",
                        """
                        Compile with debug information: gcc -g -Wall main.c
                        Run it in a debugger or with -fsanitize=address to see the exact line
                        Check every pointer is initialised and every scanf argument has an &
                        Check array indexes stay below the array size
                        """,
                        """
                        #include <stdio.h>

                        int main(void) {
                            int age = 0;
                            printf("Enter your age: ");
                            if (scanf("%d", &age) != 1) {      /* & passes the address */
                                return 1;
                            }
                            printf("Age: %d", age);
                            return 0;
                        }
                        """,
                        List.of("cpp-range")),

                new SeedError("c-undefined", "undefined reference to function", "C", "Compilation Error",
                        """
                        /usr/bin/ld: main.o: in function `main':
                        main.c:(.text+0x14): undefined reference to `add'
                        collect2: error: ld returned 1 exit status
                        """,
                        "undefined reference, linker, ld returned 1, missing definition",
                        "The code compiled, but the linker could not find the body of a function that you call.",
                        """
                        The function is declared in a header but never defined
                        The .c file that defines it is not part of the build command
                        The name or parameter types differ between declaration and definition
                        A library is missing from the link step (-lm for math functions)
                        """,
                        "Building a C program has two stages. The compiler checks each file on its own and only needs a declaration. The linker then connects every call to a real definition; if no file provides it you get this error.",
                        """
                        Search your project for the function body
                        Add every .c file to the command: gcc main.c mathutil.c -o app
                        Make sure the signature in the header matches the definition exactly
                        Add libraries at the end of the command, for example -lm
                        """,
                        """
                        /* mathutil.h */
                        int add(int a, int b);

                        /* mathutil.c */
                        #include "mathutil.h"
                        int add(int a, int b) { return a + b; }

                        /* main.c  - build with: gcc main.c mathutil.c -o app */
                        #include <stdio.h>
                        #include "mathutil.h"
                        int main(void) { printf("%d", add(2, 3)); return 0; }
                        """,
                        List.of("cpp-cout")),

                new SeedError("cpp-cout", "'cout' was not declared in this scope", "C++", "Compilation Error",
                        """
                        main.cpp:4:5: error: 'cout' was not declared in this scope; did you mean 'std::cout'?
                        """,
                        "cout, std, iostream, namespace, not declared",
                        "The compiler does not know the name cout, usually because the header or the std:: prefix is missing.",
                        """
                        #include <iostream> is missing
                        cout is used without std:: and without using namespace std
                        """,
                        "cout lives in the header <iostream> and inside the namespace std. Both must be visible: include the header and either write std::cout or import the name with a using declaration.",
                        """
                        Add #include <iostream> at the top of the file
                        Write std::cout, or add using std::cout; after the includes
                        """,
                        """
                        #include <iostream>

                        int main() {
                            std::cout << "Hello, ErrorBook!" << std::endl;
                            return 0;
                        }
                        """,
                        List.of("c-undefined")),

                new SeedError("cpp-range", "std::out_of_range thrown by vector::at()", "C++", "Runtime Error",
                        """
                        terminate called after throwing an instance of 'std::out_of_range'
                          what():  vector::_M_range_check: __n (which is 5) >= this->size() (which is 3)
                        """,
                        "out_of_range, vector, at, exception, terminate",
                        "vector::at() checks the index and throws when it is not smaller than the size of the vector.",
                        """
                        A loop runs one step too far
                        The vector is smaller than you assumed
                        An index from user input is not validated
                        """,
                        "Unlike operator[], which silently reads invalid memory, at() throws std::out_of_range. Because nothing catches the exception, the program terminates. The real bug is the wrong index.",
                        """
                        Read the numbers in the message: index 5, size 3
                        Fix the loop or the calculation that produced the bad index
                        Check index < v.size() first, or catch std::out_of_range where failure is expected
                        """,
                        """
                        #include <iostream>
                        #include <vector>

                        int main() {
                            std::vector<int> v = {10, 20, 30};
                            for (std::size_t i = 0; i < v.size(); ++i) {   // < size()
                                std::cout << v.at(i) << " ";
                            }
                            try {
                                v.at(5);
                            } catch (const std::out_of_range& e) {
                                std::cout << "Caught: " << e.what();
                            }
                            return 0;
                        }
                        """,
                        List.of("aioobe", "c-segfault")),

                new SeedError("js-undefined", "TypeError: Cannot read properties of undefined", "JavaScript", "Type Error",
                        """
                        Uncaught TypeError: Cannot read properties of undefined (reading 'name')
                        """,
                        "TypeError, undefined, cannot read properties, optional chaining",
                        "You tried to read a property of a value that is undefined.",
                        """
                        An object that has not been loaded yet (asynchronous data)
                        A misspelled property name earlier in the chain
                        An array index that does not exist, such as users[3].name
                        A function that returns nothing
                        """,
                        "Properties can only be read from objects. When the part before the dot is undefined, JavaScript has nothing to read from and throws. The fix is to find out why the value is missing, or to guard against it.",
                        """
                        Open the browser console and read the line number
                        console.log the value in front of the dot
                        Wait for the data before using it, or use optional chaining (?.)
                        """,
                        """
                        const users = [{ name: "Asha" }];

                        const first = users[0]?.name ?? "Unknown";    // safe
                        const third = users[2]?.name ?? "Unknown";    // no crash
                        console.log(first, third);
                        """,
                        List.of("npe", "js-reference")),

                new SeedError("js-reference", "ReferenceError: variable is not defined", "JavaScript", "Runtime Error",
                        """
                        Uncaught ReferenceError: total is not defined
                        """,
                        "ReferenceError, not defined, scope, let, const",
                        "JavaScript does not know a variable with that name at the moment the line runs.",
                        """
                        The variable was never declared with let, const or var
                        A typo or wrong capital letter in the name
                        The variable lives inside a function or block and is used outside it
                        The script that defines it is loaded after the code that uses it
                        """,
                        "Every name must be declared in a scope that is visible from where you use it. Variables declared with let and const only exist inside the nearest pair of braces.",
                        """
                        Check the spelling of the name
                        Declare the variable with let or const before using it
                        Move the declaration to an outer scope if several places need it
                        Load scripts in the right order in your HTML file
                        """,
                        """
                        let total = 0;                       // declared in the outer scope

                        function addPrice(price) {
                            total += price;
                        }

                        addPrice(5);
                        console.log(total);
                        """,
                        List.of("js-undefined")),

                new SeedError("js-json", "SyntaxError: Unexpected token '<' in JSON", "JavaScript", "Syntax Error",
                        """
                        Uncaught (in promise) SyntaxError: Unexpected token '<', "<!DOCTYPE "... is not valid JSON
                        """,
                        "JSON, fetch, unexpected token, HTML response, parse",
                        "response.json() received an HTML page, not JSON.",
                        """
                        The URL is wrong and the server answered with a 404 HTML page
                        The server crashed and returned an HTML error page
                        You are redirected to a login page
                        """,
                        "JSON must start with { or [. A page that starts with <!DOCTYPE html> begins with the character <, so the parser fails at the first character. The real problem is the response, not the parser.",
                        """
                        Open the Network tab of the browser developer tools and look at the response
                        Fix the URL or the server error that produced the HTML
                        Check response.ok before calling response.json()
                        """,
                        """
                        async function loadErrors() {
                            const response = await fetch("/api/errors");
                            if (!response.ok) {
                                throw new Error("Server answered " + response.status);
                            }
                            return response.json();
                        }
                        """,
                        List.of("js-undefined")),

                new SeedError("html-unclosed", "Unclosed HTML tags break the page layout", "HTML", "Syntax Error",
                        """
                        No browser error is shown. The W3C validator reports: Unclosed element div.
                        """,
                        "unclosed tag, div, layout broken, validator, nesting",
                        "A missing closing tag makes the browser guess where elements end, so content moves or disappears.",
                        """
                        A </div> or </p> is missing
                        Tags are closed in the wrong order
                        A quote is missing in an attribute so the rest of the tag is swallowed
                        """,
                        "Browsers never refuse invalid HTML. They repair it using fixed rules, and the repaired structure is often not the one you meant. Everything after the mistake can end up nested in the wrong place.",
                        """
                        Run the page through the W3C validator (validator.w3.org)
                        Indent your HTML so each closing tag lines up with its opening tag
                        Use an editor that highlights matching tags
                        """,
                        """
                        <div class="card">
                          <h2>Title</h2>
                          <p>Some text.</p>
                        </div>   <!-- every opening tag has a closing tag -->
                        """,
                        List.of("html-image")),

                new SeedError("html-image", "Image does not load (broken image icon)", "HTML", "Layout & Rendering",
                        """
                        GET http://localhost:8080/images/logo.png 404 (Not Found)
                        """,
                        "image, img, 404, broken image, src path",
                        "The browser shows a broken-image icon because it cannot download the file named in src.",
                        """
                        The file name or its capitalisation is different
                        A relative path starts from the wrong folder
                        The file is not inside the folder that the web server publishes
                        """,
                        "src is resolved relative to the address of the page. A path that starts with / starts at the site root, while images/logo.png starts at the current folder. The Network tab shows exactly which address was requested.",
                        """
                        Open the developer tools, Network tab, and find the red 404 request
                        Compare that address with the real location of the file
                        Fix the path and the capitalisation, then reload with Ctrl+F5
                        """,
                        """
                        <img src="/images/logo.svg" alt="ErrorBook logo" width="48" height="48">
                        """,
                        List.of("html-unclosed")),

                new SeedError("css-specificity", "CSS style is not applied (specificity)", "CSS", "Layout & Rendering",
                        """
                        No error message. In the browser DevTools your rule is shown crossed out.
                        """,
                        "specificity, not applied, important, selector, override",
                        "Your rule is overridden by another rule that is more specific or comes later.",
                        """
                        An id or inline style beats your class selector
                        The selector does not match the element (typo or wrong nesting)
                        The stylesheet is not linked or is cached
                        """,
                        "When several rules target the same property the browser picks the most specific selector (inline, then id, then class, then tag). Equal specificity is decided by which rule is written last.",
                        """
                        Right-click the element and choose Inspect
                        Find your rule in the Styles panel and see which rule wins
                        Make your selector more specific instead of using !important
                        Reload with Ctrl+F5 to bypass the cache
                        """,
                        """
                        /* loses against  #header .title { color: gray; } */
                        .title { color: crimson; }

                        /* wins */
                        #header .title.highlight { color: crimson; }
                        """,
                        List.of("css-margin")),

                new SeedError("css-margin", "margin: auto does not center the element", "CSS", "Layout & Rendering",
                        """
                        No error message. The box stays at the left edge of the page.
                        """,
                        "center, margin auto, width, flexbox, block",
                        "margin: 0 auto only centers a block element that has a width smaller than its container.",
                        """
                        The element has no width, so it already fills the whole line
                        The element is inline, for example a span
                        The element is floated or positioned absolutely
                        """,
                        "Automatic margins share the free space left and right. If the element is as wide as its parent, there is no free space. Setting a width or max-width creates space, and flexbox can center without one.",
                        """
                        Make sure the element is display: block
                        Give it a width or max-width
                        Or center its content with display: flex and justify-content: center on the parent
                        """,
                        """
                        .card {
                            width: 600px;
                            max-width: 100%;
                            margin: 0 auto;
                        }

                        .row {
                            display: flex;
                            justify-content: center;
                        }
                        """,
                        List.of("css-specificity")),

                new SeedError("sql-notable", "no such table", "SQL", "Database Error",
                        """
                        Error: no such table: students
                        (MySQL: Table 'school.students' doesn't exist)
                        """,
                        "no such table, table doesn't exist, create table, sqlite, mysql",
                        "The query uses a table name that does not exist in the connected database.",
                        """
                        The table was never created
                        A typo or a plural/singular difference in the name
                        You are connected to a different database file than you think
                        """,
                        "Table names are looked up in the database you are connected to. A new, empty database file has no tables at all until a script creates them.",
                        """
                        List the tables (SQLite: .tables, MySQL: SHOW TABLES)
                        Check that you opened the correct database file or schema
                        Create the table, ideally with IF NOT EXISTS so the script can run twice
                        """,
                        """
                        CREATE TABLE IF NOT EXISTS students (
                            id    INTEGER PRIMARY KEY AUTOINCREMENT,
                            name  TEXT NOT NULL,
                            email TEXT UNIQUE
                        );

                        SELECT * FROM students;
                        """,
                        List.of("sql-unique", "sql-syntax")),

                new SeedError("sql-unique", "UNIQUE constraint failed", "SQL", "Database Error",
                        """
                        SQLITE_CONSTRAINT_UNIQUE: UNIQUE constraint failed: students.email
                        """,
                        "UNIQUE constraint, duplicate, insert, email, constraint failed",
                        "You tried to insert or update a row so that a column that must be unique would contain a duplicate.",
                        """
                        Inserting a record that is already in the table
                        Running a seed script twice
                        Changing a value to one that another row already uses
                        """,
                        "A UNIQUE or PRIMARY KEY constraint tells the database that no two rows may share that value. The database rejects the statement instead of storing a duplicate.",
                        """
                        Read the column name at the end of the message
                        Check whether the value already exists with a SELECT
                        Skip, update or reject the duplicate on purpose
                        """,
                        """
                        -- skip silently when the email already exists
                        INSERT OR IGNORE INTO students (name, email) VALUES ('Asha', 'asha@example.com');

                        -- or update the existing row
                        INSERT INTO students (name, email) VALUES ('Asha K', 'asha@example.com')
                        ON CONFLICT(email) DO UPDATE SET name = excluded.name;
                        """,
                        List.of("sql-notable")),

                new SeedError("sql-syntax", "You have an error in your SQL syntax", "SQL", "Syntax Error",
                        """
                        ERROR 1064 (42000): You have an error in your SQL syntax; check the manual that corresponds to your MySQL server version for the right syntax to use near 'FORM students' at line 1
                        """,
                        "SQL syntax, 1064, near, typo, FROM",
                        "The database could not parse your statement. The text after near shows where it gave up.",
                        """
                        A misspelled keyword such as FORM instead of FROM
                        A missing comma between selected columns
                        A reserved word used as a column name
                        An unbalanced quote or bracket
                        """,
                        "The parser reads the statement from left to right and stops at the first token that does not fit the grammar. That token appears after the word near, so the real mistake is usually just before it.",
                        """
                        Look at the text after near in the message
                        Check the keywords, commas and quotes just before that position
                        Run long statements piece by piece
                        """,
                        """
                        SELECT id, name, email
                        FROM students
                        WHERE email LIKE '%@example.com'
                        ORDER BY name;
                        """,
                        List.of("sql-notable")));
    }
}
