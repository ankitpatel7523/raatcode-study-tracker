package com.example.data

object SyllabusSeedData {

    data class SeedCategory(
        val id: String,
        val name: String,
        val colorHex: String,
        val sortOrder: Long
    )

    data class SeedTopic(
        val id: String,
        val categoryId: String,
        val categoryName: String,
        val title: String,
        val dayNumber: Long,
        val notes: String,
        val sortOrder: Long
    )

    val defaultCategories: List<SeedCategory> = listOf(
        SeedCategory("python", "Python", "#00E5A3", 0L),
        SeedCategory("java", "Java", "#FFB020", 1L),
        SeedCategory("html", "HTML", "#FF6B4A", 2L),
        SeedCategory("css", "CSS", "#4EA8FF", 3L),
        SeedCategory("javascript", "JavaScript", "#FACC15", 4L)
    )

    private val python60Days: List<Pair<String, String>> = listOf(
        "Python Setup & print()" to "Install Python, VS Code, run your first script.",
        "Variables & Naming Rules" to "Dynamic typing, snake_case, assignment basics.",
        "Data Types: int, float, str, bool" to "Inspect types with type() and basic literals.",
        "Input & Type Casting" to "input(), int(), float(), str() conversions.",
        "Operators & Precedence" to "Arithmetic, comparison, logical & assignment ops.",
        "String Indexing & Slicing" to "Positive/negative indices, step slicing [::-1].",
        "String Methods & f-Strings" to "strip(), split(), replace(), formatted output.",
        "if, elif, else Conditions" to "Branching logic and nested conditions.",
        "for Loops & range()" to "Iterate sequences with start, stop, step.",
        "while Loops, break & continue" to "Loop control and avoiding infinite loops.",
        "Nested Loops & Pattern Practice" to "Star pyramids and multiplication grids.",
        "Lists: Creation & Slicing" to "Mutable ordered sequences and indexing.",
        "List Methods & Operations" to "append, extend, insert, pop, remove, sort.",
        "List Comprehensions" to "Concise filtering and mapping in one line.",
        "Tuples & Unpacking" to "Immutable records, swap vars, multiple returns.",
        "Sets & Set Algebra" to "Unique items, union, intersection, difference.",
        "Dictionaries: Basics" to "Key-value lookup, get(), keys(), values(), items().",
        "Dict Comprehensions & Nesting" to "Transform dicts and model JSON-like structures.",
        "Functions & Parameters" to "def, return values, default & keyword args.",
        "*args & **kwargs" to "Flexible function signatures and unpacking calls.",
        "Scope: Local, Global & LEGB" to "Name resolution rules and closures intro.",
        "Lambda, map(), filter(), sorted()" to "Anonymous functions and key sorting.",
        "Recursion Fundamentals" to "Base case, recursive step, factorial & Fibonacci.",
        "Modules & import System" to "math, random, datetime, custom module files.",
        "Virtual Environments & pip" to "python -m venv, requirements.txt, packages.",
        "Exception Handling: try/except" to "Catch specific errors, else, finally, raise.",
        "Custom Exceptions & Debugging" to "Define error classes and trace stack frames.",
        "File I/O: read, write & with" to "Context managers, modes r/w/a, UTF-8 encoding.",
        "Working with CSV & JSON" to "csv.DictReader, json.load/dump persistence.",
        "Mini Project 1: CLI Expense Tracker" to "Combine loops, dicts, JSON file save & search.",
        "OOP Part 1: Classes & __init__" to "Attributes, methods, self, instance state.",
        "OOP Part 2: Inheritance & super()" to "Reuse logic across parent and child classes.",
        "OOP Part 3: Polymorphism & Dunder Methods" to "__str__, __repr__, __len__, __eq__.",
        "Encapsulation & @property" to "Getters, setters, private naming conventions.",
        "Dataclasses & Enums" to "@dataclass boilerplate reduction and Enum safety.",
        "Iterators & Generators" to "__iter__, yield, lazy memory-efficient streams.",
        "Decorators Explained" to "Higher-order wrappers, @functools.wraps, timing.",
        "Context Managers (__enter__/__exit__)" to "Build custom with-blocks and contextlib.",
        "Regular Expressions (re)" to "search, findall, sub, email/phone pattern match.",
        "Date, Time & Collections Module" to "Counter, defaultdict, deque, timedelta.",
        "Pathlib & OS Automation" to "Scan folders, rename files, build backup scripts.",
        "Type Hints & mypy Basics" to "Annotate List, Dict, Optional, Callable cleanly.",
        "Unit Testing with pytest" to "Assertions, fixtures, parametrized edge tests.",
        "Logging Instead of print()" to "Levels, formatting, rotating log files.",
        "Mini Project 2: Task Manager API Model" to "OOP + dataclasses + pytest + JSON storage.",
        "HTTP & REST APIs with requests" to "GET/POST, status codes, headers, JSON parsing.",
        "Web Scraping Basics" to "Parse static HTML safely with BeautifulSoup.",
        "SQLite3 Database with Python" to "Parameterized SQL queries, CRUD & transactions.",
        "Concurrency: Threading & Multiprocessing" to "GIL basics, I/O vs CPU-bound workloads.",
        "Asyncio: async / await" to "Event loop, coroutines, asyncio.gather().",
        "NumPy Arrays & Vectorization" to "ndarray shapes, slicing, broadcasting, stats.",
        "Pandas DataFrames Basics" to "Read CSV, filter rows, handle missing values.",
        "Pandas GroupBy & Merge" to "Aggregations, pivot tables, joining datasets.",
        "Data Visualization with Matplotlib" to "Line, bar, scatter plots with clean labels.",
        "Git, GitHub & Clean Code (PEP 8)" to "Branches, PRs, ruff/black formatting standards.",
        "Flask Basics: Routes & Templates" to "Build a minimal web route and JSON endpoint.",
        "FastAPI Basics & Pydantic" to "Typed REST APIs with auto Swagger docs.",
        "DSA in Python: Two Pointers & HashMap" to "Time/space complexity, O(n) interview patterns.",
        "DSA in Python: Stacks, Queues & Trees" to "BFS/DFS traversal and binary search mastery.",
        "Capstone Project: Ship Your Python App" to "Combine API/CLI/data, write README & share!"
    )

    private val javaTopics: List<Pair<String, String>> = listOf(
        "Java Syntax, JVM & Data Types" to "main(), primitives, wrappers, type casting.",
        "OOP Pillars in Java" to "Classes, inheritance, interfaces & abstract classes.",
        "Collections Framework" to "ArrayList, HashMap, HashSet, Queue & iterators.",
        "Exception Handling & Generics" to "try-with-resources, checked vs unchecked errors.",
        "Lambdas & Stream API" to "filter, map, collect, Optional null-safety.",
        "Multithreading & Concurrency" to "ExecutorService, Runnable, synchronized basics."
    )

    private val htmlTopics: List<Pair<String, String>> = listOf(
        "Document Structure & Semantic Tags" to "header, main, nav, article, section, footer.",
        "Forms, Inputs & Validation" to "label, input types, required, pattern, submit.",
        "Links, Images & Media Elements" to "anchor targets, srcset, audio, video, captions.",
        "Tables & Structured Content" to "thead, tbody, tr, th, td with accessible scope.",
        "Accessibility (ARIA) & SEO Meta" to "alt text, roles, Open Graph, meta description.",
        "HTML5 Canvas & Storage APIs" to "Basic 2D canvas drawing and localStorage intro."
    )

    private val cssTopics: List<Pair<String, String>> = listOf(
        "Selectors, Specificity & Box Model" to "margin, border, padding, box-sizing: border-box.",
        "Flexbox Layout Mastery" to "justify-content, align-items, gap, flex-wrap.",
        "CSS Grid & Responsive Areas" to "grid-template-columns, fr units, auto-fit minmax.",
        "Custom Properties & Dark Mode" to ":root CSS variables, prefers-color-scheme.",
        "Transitions & Keyframe Animations" to "transform, opacity, easing curves, micro-motion.",
        "Media Queries & Mobile-First UI" to "Breakpoints, clamp() fluid typography & rem units."
    )

    private val jsTopics: List<Pair<String, String>> = listOf(
        "ES6+ Variables, Arrow Functions & Destructuring" to "let/const, template literals, spread/rest.",
        "DOM Selection & Event Delegation" to "querySelector, addEventListener, classList.",
        "Array Methods: map, filter, reduce" to "Immutable data pipelines for UI state.",
        "Closures, Scope & Hoisting" to "Lexical environments, private state, callbacks.",
        "Promises, async/await & Fetch API" to "HTTP requests, error handling, JSON responses.",
        "Modules, LocalStorage & Mini App" to "import/export, state persistence, deploy static app."
    )

    fun buildAllSeedTopics(): List<SeedTopic> {
        val result = mutableListOf<SeedTopic>()
        var order = 1L

        python60Days.forEachIndexed { index, (title, note) ->
            val day = (index + 1).toLong()
            result.add(
                SeedTopic(
                    id = "py_day_$day",
                    categoryId = "python",
                    categoryName = "Python",
                    title = "Day $day: $title",
                    dayNumber = day,
                    notes = note,
                    sortOrder = order++
                )
            )
        }

        javaTopics.forEachIndexed { index, (title, note) ->
            result.add(
                SeedTopic(
                    id = "java_${index + 1}",
                    categoryId = "java",
                    categoryName = "Java",
                    title = title,
                    dayNumber = 0L,
                    notes = note,
                    sortOrder = order++
                )
            )
        }

        htmlTopics.forEachIndexed { index, (title, note) ->
            result.add(
                SeedTopic(
                    id = "html_${index + 1}",
                    categoryId = "html",
                    categoryName = "HTML",
                    title = title,
                    dayNumber = 0L,
                    notes = note,
                    sortOrder = order++
                )
            )
        }

        cssTopics.forEachIndexed { index, (title, note) ->
            result.add(
                SeedTopic(
                    id = "css_${index + 1}",
                    categoryId = "css",
                    categoryName = "CSS",
                    title = title,
                    dayNumber = 0L,
                    notes = note,
                    sortOrder = order++
                )
            )
        }

        jsTopics.forEachIndexed { index, (title, note) ->
            result.add(
                SeedTopic(
                    id = "js_${index + 1}",
                    categoryId = "javascript",
                    categoryName = "JavaScript",
                    title = title,
                    dayNumber = 0L,
                    notes = note,
                    sortOrder = order++
                )
            )
        }

        return result
    }
}
