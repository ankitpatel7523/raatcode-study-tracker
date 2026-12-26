package com.example.data

object PythonQuizBank {

    val questions: List<QuizQuestion> = listOf(
        QuizQuestion(
            id = "q_1",
            topicHint = "Types & print",
            question = "Is code ka output kya hoga?",
            codeSnippet = "x = '5'\nprint(x * 3)",
            options = listOf("15", "555", "TypeError", "5 5 5"),
            correctIndex = 1,
            explanation = "String ko int se multiply karne par string repeat hoti hai: '555'.",
            dayMin = 1, dayMax = 7
        ),
        QuizQuestion(
            id = "q_2",
            topicHint = "Slicing",
            question = "String reverse karne ka output?",
            codeSnippet = "s = 'CODE'\nprint(s[::-1])",
            options = listOf("CODE", "EDOC", "EDO", "Error"),
            correctIndex = 1,
            explanation = "Step -1 slicing puri string ko ulta kar deti hai.",
            dayMin = 1, dayMax = 10
        ),
        QuizQuestion(
            id = "q_3",
            topicHint = "Operators",
            question = "Floor division ka result kya hoga?",
            codeSnippet = "print(7 // 2)",
            options = listOf("3.5", "3", "4", "1"),
            correctIndex = 1,
            explanation = "// operator decimal hata kar integer quotient deta hai.",
            dayMin = 1, dayMax = 8
        ),
        QuizQuestion(
            id = "q_4",
            topicHint = "Boolean",
            question = "Python mein bool([]) ki value kya hai?",
            codeSnippet = "print(bool([]))",
            options = listOf("True", "False", "None", "Error"),
            correctIndex = 1,
            explanation = "Empty list falsy hoti hai, isliye False print hota hai.",
            dayMin = 3, dayMax = 12
        ),
        QuizQuestion(
            id = "q_5",
            topicHint = "Loops",
            question = "range(2, 8, 2) kitne numbers dega?",
            codeSnippet = "print(list(range(2, 8, 2)))",
            options = listOf("[2, 4, 6, 8]", "[2, 4, 6]", "[2, 5, 8]", "[4, 6]"),
            correctIndex = 1,
            explanation = "Stop value 8 exclusive hota hai, so [2, 4, 6].",
            dayMin = 8, dayMax = 15
        ),
        QuizQuestion(
            id = "q_6",
            topicHint = "Lists",
            question = "List aliasing ka output kya hoga?",
            codeSnippet = "a = [1, 2]\nb = a\nb.append(3)\nprint(len(a))",
            options = listOf("2", "3", "Error", "None"),
            correctIndex = 1,
            explanation = "b = a same list reference share karta hai, copy nahi banata.",
            dayMin = 11, dayMax = 18
        ),
        QuizQuestion(
            id = "q_7",
            topicHint = "List Comprehension",
            question = "Iska output choose karo:",
            codeSnippet = "nums = [x*x for x in range(4) if x % 2 == 1]\nprint(nums)",
            options = listOf("[1, 9]", "[0, 4]", "[1, 4, 9]", "[1, 3]"),
            correctIndex = 0,
            explanation = "Odd numbers 1 aur 3 ka square = [1, 9].",
            dayMin = 12, dayMax = 20
        ),
        QuizQuestion(
            id = "q_8",
            topicHint = "Tuples",
            question = "Single-element tuple kaise banate hain?",
            codeSnippet = "t = ???",
            options = listOf("(5)", "(5,)", "[5]", "{5}"),
            correctIndex = 1,
            explanation = "Trailing comma zaroori hai, warna (5) sirf int hota hai.",
            dayMin = 14, dayMax = 22
        ),
        QuizQuestion(
            id = "q_9",
            topicHint = "Sets",
            question = "Empty set banane ka sahi tarika?",
            codeSnippet = "s = ???",
            options = listOf("{}", "set()", "[]", "tuple()"),
            correctIndex = 1,
            explanation = "{} ek empty dict banata hai, empty set ke liye set() use karo.",
            dayMin = 15, dayMax = 24
        ),
        QuizQuestion(
            id = "q_10",
            topicHint = "Dictionaries",
            question = "Missing key par d.get('z', 99) kya return karega?",
            codeSnippet = "d = {'a': 1}\nprint(d.get('z', 99))",
            options = listOf("KeyError", "None", "99", "0"),
            correctIndex = 2,
            explanation = "get() missing key par default fallback 99 return karta hai.",
            dayMin = 16, dayMax = 25
        ),
        QuizQuestion(
            id = "q_11",
            topicHint = "Functions",
            question = "Is function call ka output kya hai?",
            codeSnippet = "def f(a, b=2):\n  return a ** b\nprint(f(3))",
            options = listOf("6", "9", "8", "5"),
            correctIndex = 1,
            explanation = "b default 2 leta hai, 3 ** 2 = 9.",
            dayMin = 18, dayMax = 28
        ),
        QuizQuestion(
            id = "q_12",
            topicHint = "Lambda",
            question = "sorted() key function ka result?",
            codeSnippet = "words = ['hi', 'python', 'ok']\nprint(sorted(words, key=len)[0])",
            options = listOf("python", "hi", "ok", "Error"),
            correctIndex = 1,
            explanation = "Length 2 par 'hi' pehle aata hai (Python sort stable hai).",
            dayMin = 20, dayMax = 30
        ),
        QuizQuestion(
            id = "q_13",
            topicHint = "Exceptions",
            question = "finally block kab chalta hai?",
            codeSnippet = "try:\n  1/0\nexcept:\n  pass\nfinally:\n  print('Done')",
            options = listOf("Sirf error aane par", "Sirf success par", "Hamesha", "Kabhi nahi"),
            correctIndex = 2,
            explanation = "finally hamesha execute hota hai, error aaye ya na aaye.",
            dayMin = 24, dayMax = 35
        ),
        QuizQuestion(
            id = "q_14",
            topicHint = "File I/O",
            question = "with open(...) use karne ka sabse bada fayda?",
            codeSnippet = "with open('a.txt') as f:\n  data = f.read()",
            options = listOf("File encrypt hoti hai", "File auto-close hoti hai", "Fast download", "No syntax error"),
            correctIndex = 1,
            explanation = "Context manager block khatam hote hi file safely close kar deta hai.",
            dayMin = 26, dayMax = 36
        ),
        QuizQuestion(
            id = "q_15",
            topicHint = "OOP",
            question = "Class constructor method ka naam kya hota hai?",
            codeSnippet = "class Hero:\n  def __??__(self):\n    pass",
            options = listOf("__start__", "__init__", "__newobj__", "__main__"),
            correctIndex = 1,
            explanation = "__init__ object initialize karne ke liye automatically call hota hai.",
            dayMin = 30, dayMax = 40
        ),
        QuizQuestion(
            id = "q_16",
            topicHint = "OOP Dunder",
            question = "len(obj) call karne par kaunsa method trigger hota hai?",
            codeSnippet = "class Box:\n  def _____(self): return 4",
            options = listOf("__size__", "__count__", "__len__", "__str__"),
            correctIndex = 2,
            explanation = "Built-in len() object ke __len__ dunder method ko invoke karta hai.",
            dayMin = 31, dayMax = 42
        ),
        QuizQuestion(
            id = "q_17",
            topicHint = "Generators",
            question = "Generator function mein kaunsa keyword use hota hai?",
            codeSnippet = "def gen():\n  ??? 1\n  ??? 2",
            options = listOf("return", "yield", "emit", "next"),
            correctIndex = 1,
            explanation = "yield state pause karke values lazily produce karta hai.",
            dayMin = 34, dayMax = 45
        ),
        QuizQuestion(
            id = "q_18",
            topicHint = "Decorators",
            question = "@my_dec def foo(): kiske barabar hai?",
            codeSnippet = "@my_dec\ndef foo(): pass",
            options = listOf("foo = my_dec(foo)", "my_dec = foo()", "foo() + my_dec()", "import my_dec"),
            correctIndex = 0,
            explanation = "Decorator syntax original function ko wrapper function se replace karta hai.",
            dayMin = 35, dayMax = 46
        ),
        QuizQuestion(
            id = "q_19",
            topicHint = "Regex",
            question = "re.findall(r'\\d+', 'Day 12 of 60') kya dega?",
            codeSnippet = "re.findall(r'\\d+', 'Day 12 of 60')",
            options = listOf("['1', '2', '6', '0']", "['12', '60']", "'1260'", "None"),
            correctIndex = 1,
            explanation = "\\d+ lagatar digits ko match karta hai: ['12', '60'].",
            dayMin = 38, dayMax = 48
        ),
        QuizQuestion(
            id = "q_20",
            topicHint = "Asyncio",
            question = "Coroutine ko wait karne ke liye kya likhte hain?",
            codeSnippet = "async def run():\n  res = ??? fetch()",
            options = listOf("wait", "await", "yield", "async"),
            correctIndex = 1,
            explanation = "async function ke andar await coroutine result ka intezaar karta hai.",
            dayMin = 46, dayMax = 55
        ),
        QuizQuestion(
            id = "q_21",
            topicHint = "Pandas / NumPy",
            question = "NumPy array ka shape check karne ki property?",
            codeSnippet = "arr = np.array([[1,2,3],[4,5,6]])\nprint(arr.???)",
            options = listOf("size()", "shape", "dims", "length"),
            correctIndex = 1,
            explanation = "arr.shape tuple (rows, cols) yani (2, 3) return karta hai.",
            dayMin = 49, dayMax = 58
        ),
        QuizQuestion(
            id = "q_22",
            topicHint = "FastAPI / Web",
            question = "HTTP status code 404 ka matlab?",
            codeSnippet = "resp.status_code == 404",
            options = listOf("OK Success", "Unauthorized", "Not Found", "Server Crash"),
            correctIndex = 2,
            explanation = "404 Not Found tab milta hai jab resource URL server par na ho.",
            dayMin = 45, dayMax = 60
        ),
        QuizQuestion(
            id = "q_23",
            topicHint = "DSA Complexity",
            question = "Python dict lookup ki average time complexity?",
            codeSnippet = "val = my_dict['key']",
            options = listOf("O(n)", "O(log n)", "O(1)", "O(n^2)"),
            correctIndex = 2,
            explanation = "Hash table ki wajah se dictionary lookup average O(1) hota hai.",
            dayMin = 55, dayMax = 60
        ),
        QuizQuestion(
            id = "q_24",
            topicHint = "General Python",
            question = "Mutable data type kaunsa hai?",
            codeSnippet = "Kaunsa type in-place change ho sakta hai?",
            options = listOf("tuple", "str", "list", "int"),
            correctIndex = 2,
            explanation = "List mutable hai; tuple, str, int immutable hote hain.",
            dayMin = 1, dayMax = 60
        )
    )

    fun questionForDay(dayNumber: Int, seedOffset: Int = 0): QuizQuestion {
        val matching = questions.filter { dayNumber in it.dayMin..it.dayMax }
        val pool = if (matching.isNotEmpty()) matching else questions
        val idx = ((dayNumber + seedOffset).coerceAtLeast(0)) % pool.size
        return pool[idx]
    }

    fun randomAlarmQuiz(excludeId: String? = null): QuizQuestion {
        val pool = questions.filter { it.id != excludeId }
        return pool.randomOrNull() ?: questions.first()
    }
}
