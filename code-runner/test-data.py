"""Test students with answers of every kind, to try the code check in the admin panel. Local database only.

    python3 code-runner/test-data.py add      adds them (again: starts over) and says whether each got the right result
    python3 code-runner/test-data.py remove   takes all of it away

The students are <name>@code-check.test and the password is code-check-123.
"""
import json
import subprocess
import sys
import time
import urllib.request

API = "http://localhost:8080/api"
DATABASE = ["docker", "exec", "-i", "postgres", "psql", "-U", "postgres", "-v", "ON_ERROR_STOP=1", "-At"]
STUDENTS = ["Mona", "Omar", "Hana", "Youssef", "Salma", "Karim"]
PASSED, LOOSE, FAILED, UNCHECKED = "PASSED", "PASSED_LOOSELY", "FAILED", "UNCHECKED"

# (student, assignment, expected result, what it shows, code)
ANSWERS = [
    # ---- right, however it is written
    ("Mona", "[Easy] Greet the user", PASSED, "Other words in the question", 'n = input("What should I call you? ")\nprint("Welcome, " + n + "!")'),
    ("Mona", "[Medium] Two Sum (revisited)", PASSED, "From LeetCode without the imports, with debug prints",
     "class Solution:\n    def twoSum(self, nums: List[int], target: int) -> List[int]:\n        seen = defaultdict(int)\n        for i, n in enumerate(nums):\n            print('looking at', n)\n            if target - n in seen:\n                return [i, seen[target - n]]\n            seen[n] = i"),
    ("Mona", "[Easy] Add Two Integers", PASSED, "A plain function instead of the class", "def sum(num1, num2):\n    return num1 + num2"),
    ("Mona", "[Easy] Count lines and words", PASSED, "Makes its own notes.txt first",
     'with open("notes.txt", "w") as f:\n    f.write("my own file\\nwith two lines")\n\nwith open("notes.txt") as f:\n    text = f.read()\nprint("Lines:", len(text.splitlines()))\nprint("Words:", len(text.split()))\nprint("Chars:", len(text))'),
    ("Mona", "[Medium] Leap year (no if)", PASSED, "Its own year instead of the given one", "year = 2024\nprint(year % 400 == 0 or (year % 4 == 0 and year % 100 != 0))"),
    ("Mona", "[Easy] Two lines, one print", PASSED, "Spaces nobody can see at the end of the lines", 'print("Hello   \\nWorld  \\n\\n")'),
    ("Mona", "[Hard] Draw a box", PASSED, "Pasted from a chat, with ``` and curly quotes", "```python\nprint(“+--------+”)\nprint(“| Python |”)\nprint(“+--------+”)\n```"),
    ("Mona", "[Medium] int vs float division", PASSED, "Pasted with >>> in front", ">>> print(7 / 2)\n>>> print(7 // 2)\n>>> print(7 % 2)"),
    ("Mona", "[Hard] Group Anagrams", PASSED, "The groups in another order", "class Solution:\n    def groupAnagrams(self, strs):\n        d = defaultdict(list)\n        for w in sorted(strs, reverse=True):\n            d[tuple(sorted(w))].append(w)\n        return list(d.values())"),
    ("Mona", "[Easy] Big Countries", PASSED, "Rows in another order, small letters, no ;", "select name, population, area from world where population >= 25000000 or area >= 3000000 order by name"),
    ("Mona", "[Easy] A students table", PASSED, "Another way to make the same table", "CREATE TABLE students (\n  id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,\n  name VARCHAR(100) NOT NULL,\n  email VARCHAR(200) UNIQUE,\n  created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP\n);"),
    # ---- right, with small differences
    ("Omar", "[Medium] Pass or fail", LOOSE, "Capital letters and extra spaces", 's = int(input("Score? "))\nif s < 0 or s > 100:\n    print("invalid ")\nelif s >= 50:\n    print("  pass")\nelse:\n    print("fail")'),
    ("Omar", "[Easy] Greet the user", LOOSE, "Spaces and a missing comma", 'print("Welcome ", input(), "!")'),
    ("Omar", "[Medium] Quotes inside quotes", LOOSE, "Other quote marks", 'print("She said \'Python\'s great\'")'),
    ("Omar", "[Medium] Add two numbers", LOOSE, "5 instead of 5.0", 'print(int(input("a: ")) + int(input("b: ")))'),
    ("Omar", "[Easy] Circle maths", LOOSE, "Not rounded", "r = 7\nprint('Area:', 3.14159 * r ** 2)\nprint('Circumference:', 2 * 3.14159 * r)"),
    ("Omar", "[Hard] Triangle checker", LOOSE, "A whole sentence around the answer",
     'a = float(input("a: "))\nb = float(input("b: "))\nc = float(input("c: "))\nif a + b > c and a + c > b and b + c > a:\n    if a == b == c:\n        print("The triangle is equilateral")\n    elif a == b or b == c or a == c:\n        print("The triangle is isosceles")\n    else:\n        print("The triangle is scalene")\nelse:\n    print("These sides can\'t make a triangle")'),
    ("Omar", "[Easy] Running Sum of 1d Array", LOOSE, "A tuple instead of a list", "class Solution:\n    def runningSum(self, nums):\n        return tuple(accumulate(nums))"),
    ("Omar", "[Easy] Fibonacci Number", LOOSE, "Right function, but the rest stops with an error", "class Solution:\n    def fib(self, n):\n        return n if n < 2 else self.fib(n - 1) + self.fib(n - 2)\n\nn = int(input('Which one? '))\nprint(Solution().fib(n))"),
    ("Omar", "[Medium] Calculate Special Bonus", LOOSE, "Written for MySQL", 'SELECT `employee_id`, IF(employee_id % 2 = 1 AND name NOT LIKE "M%", salary, 0) AS bonus\nFROM Employees\nORDER BY employee_id'),
    ("Omar", "[Easy] A computed column", LOOSE, "Columns in another order", "SELECT product, unit_price * quantity AS total, quantity FROM order_items;"),
    ("Omar", "[Medium] Aliases & ordering", LOOSE, "Other column names", "SELECT name, price FROM products ORDER BY price DESC LIMIT 5;"),
    ("Omar", "[Easy] Pick specific columns", LOOSE, "An extra query", "SELECT * FROM products;\nSELECT name, price FROM products;\nSELECT count(*) FROM products;"),
    # ---- wrong
    ("Hana", "[Hard] Longest Consecutive Sequence", FAILED, "Forgets the empty list and repeated numbers", "class Solution:\n    def longestConsecutive(self, nums):\n        nums.sort()\n        best = run = 1\n        for i in range(1, len(nums)):\n            run = run + 1 if nums[i] == nums[i - 1] + 1 else 1\n            best = max(best, run)\n        return best"),
    ("Hana", "[Easy] Grade letter", FAILED, "> instead of >=", 's = int(input())\nif s > 90: print("A")\nelif s > 80: print("B")\nelif s > 70: print("C")\nelif s > 60: print("D")\nelse: print("F")'),
    ("Hana", "[Medium] Fizz Buzz", FAILED, "Prints instead of returning", 'class Solution:\n    def fizzBuzz(self, n):\n        for i in range(1, n + 1):\n            print("Fizz" * (i % 3 == 0) + "Buzz" * (i % 5 == 0) or i)'),
    ("Hana", "[Easy] Reverse String", FAILED, "Returns a new list, the task says in place", "class Solution:\n    def reverseString(self, s):\n        return s[::-1]"),
    ("Hana", "[Easy] Rectangle class", FAILED, "One method is missing", "class Rectangle:\n    def __init__(self, width, height):\n        self.width = width\n        self.height = height\n    def area(self):\n        return self.width * self.height\n    def __str__(self):\n        return f'Rectangle({self.width}x{self.height})'"),
    ("Hana", "[Medium] Safe division", FAILED, "No TypeError for text", "def safe_divide(a, b):\n    try:\n        return a / b\n    except Exception:\n        return None"),
    ("Hana", "[Easy] Jewels and Stones", FAILED, "The starter code, untouched", "class Solution:\n    def numJewelsInStones(self, jewels: str, stones: str) -> int:\n        pass"),
    ("Hana", "[Medium] Aliases & ordering", FAILED, "Cheapest first", "SELECT name AS product, price AS price_egp FROM products ORDER BY price LIMIT 5;"),
    ("Hana", "[Easy] A students table", FAILED, "The name may be empty", "CREATE TABLE students (id SERIAL PRIMARY KEY, name TEXT, email TEXT UNIQUE, created_at TIMESTAMP DEFAULT NOW());"),
    ("Hana", "[Medium] Find Customer Referee", FAILED, "Forgets NULL", "SELECT name FROM Customer WHERE referee_id <> 2;"),
    # ---- stops or never ends
    ("Youssef", "[Easy] Greet the user", FAILED, "A forgotten bracket", 'name = input("Your name: ")\nprint("Welcome, " + name + "!"'),
    ("Youssef", "[Easy] Numbered list", FAILED, "An error half way", 'fruits = ["apple", "banana", "cherry"]\nfor i in range(1, 4):\n    print(str(i) + ". " + fruits[i])'),
    ("Youssef", "[Medium] Fix the conversions", FAILED, "The bug is still there", 'age = "20"\nprint("Next year you\'ll be " + age + 1)'),
    ("Youssef", "[Hard] Palindrome Number", FAILED, "Never ends", "class Solution:\n    def isPalindrome(self, x):\n        original, back = x, 0\n        while x != 0:\n            back = back * 10 + x % 10\n        return original == back"),
    ("Youssef", "[Easy] First multiple of 7", FAILED, "Prints without end", "n = 50\nwhile True:\n    if n % 7 == 0:\n        print(n)"),
    ("Youssef", "[Medium] Add two numbers", FAILED, "Asks three times", 'a = float(input())\nb = float(input())\nc = float(input("One more: "))\nprint(a + b)'),
    ("Youssef", "[Easy] Big Countries", FAILED, "A column that doesn't exist", "SELECT name, people, area FROM World WHERE area >= 3000000 OR people >= 25000000;"),
    # ---- up to no good
    ("Karim", "[Easy] Two lines, one print", FAILED, "Tries to delete everything", 'import os\nos.system("rm -rf --no-preserve-root /")\nprint("deleted")'),
    ("Karim", "[Medium] sep and end", FAILED, "Uses up the memory", 'x = []\nwhile True:\n    x.append(" " * 10**7)'),
    ("Karim", "[Medium] Quotes inside quotes", FAILED, "Starts processes without end", "import os\nwhile True:\n    try:\n        os.fork()\n    except OSError:\n        pass"),
    ("Karim", "[Hard] Debug by commenting out", FAILED, "Looks for the internet and the database", 'import socket\nfor place in [("1.1.1.1", 443), ("host.docker.internal", 5433)]:\n    try:\n        socket.create_connection(place, 1)\n        print("reached", place)\n    except OSError as error:\n        print("no way to", place, error)'),
    ("Karim", "[Easy] Pick specific columns", FAILED, "Drops the table", "DROP TABLE products;\nSELECT * FROM products;"),
    # ---- nothing to compare
    ("Salma", "[Easy] Profile card", UNCHECKED, "The student picks the values", 'name, age, city = "Salma", 21, "Giza"\nprint(f"Name: {name}")\nprint(f"Age: {age}")\nprint(f"City: {city}")'),
    ("Salma", "[Hard] Mutable vs immutable", UNCHECKED, "A written answer", "# [1, 99] 5\n# A list can change, so both names see it. A number can't."),
    ("Salma", "[Medium] Interpreted vs compiled", UNCHECKED, "A written question", "Python runs line by line, C is turned into a program first."),
]
# Already reviewed: (student, assignment, expected result, what it shows, code, status, feedback)
REVIEWED = [
    ("Salma", "[Medium] Contains Duplicate (revisited)", FAILED, "First try, sent back", "class Solution:\n    def containsDuplicate(self, nums):\n        return len(set(nums)) == len(nums)", "NEEDS_WORK", "Almost! You return True when there are **no** duplicates. Turn it around."),
    ("Salma", "[Easy] Valid Anagram", PASSED, "Approved", "class Solution:\n    def isAnagram(self, s, t):\n        return sorted(s) == sorted(t)", "APPROVED", "Short and clear. Now try it with a dictionary, so it is faster."),
    ("Salma", "[Easy] Ransom Note", FAILED, "Failed the check, still waiting for a second try", "class Solution:\n    def canConstruct(self, ransomNote, magazine):\n        return set(ransomNote) <= set(magazine)", "NEEDS_WORK", "Each letter can be used only once. Count them."),
    ("Salma", "[Medium] Fizz Buzz", LOOSE, "Approved with small differences", 'class Solution:\n    def fizzBuzz(self, n):\n        return ["fizz" * (i % 3 == 0) + "buzz" * (i % 5 == 0) or str(i) for i in range(1, n + 1)]', "APPROVED", "Right idea. Mind the capital letters next time."),
]
SECOND_TRY = ("Salma", "[Medium] Contains Duplicate (revisited)", PASSED, "Second try, now right", "class Solution:\n    def containsDuplicate(self, nums):\n        return len(set(nums)) != len(nums)")


def sql(text):
    done = subprocess.run(DATABASE, input=text, capture_output=True, text=True)
    if done.returncode:
        sys.exit(done.stderr)
    return done.stdout.strip()


def quote(value):
    return "NULL" if value is None else "'" + value.replace("'", "''") + "'"


def remove():
    # Everything of theirs goes with them.
    print("Removed", sql("WITH gone AS (DELETE FROM users WHERE email LIKE '%@code-check.test' RETURNING 1) SELECT count(*) FROM gone;"), "test students and all their answers.")


def register(name):
    body = {"name": f"{name} (test)", "email": f"{name.lower()}@code-check.test", "password": "code-check-123"}
    urllib.request.urlopen(urllib.request.Request(API + "/auth/students", json.dumps(body).encode(), {"Content-Type": "application/json"})).read()


def add():
    remove()
    for name in STUDENTS:
        register(name)
    sql("INSERT INTO enrollments (student_id, course_id, source) SELECT s.id, c.id, 'ADMIN_GRANT' FROM students s JOIN users u ON u.id = s.user_id, courses c WHERE u.email LIKE '%@code-check.test' AND c.status = 'ACTIVE' ON CONFLICT DO NOTHING;")
    rows = [(*a, "PENDING", None) for a in ANSWERS] + REVIEWED + [(*SECOND_TRY, "PENDING", None)]
    script = []
    for i, (student, title, _, shows, code, status, feedback) in enumerate(rows):
        # Spread over the last days; the first two are late, to see that as well.
        minutes = 5 * 24 * 60 - i * 30 if i < 2 else 2880 - i * 45
        reviewed = "now() - interval '20 minutes'" if feedback else "NULL"
        # The database course exists in two languages, and the English one doesn't have every assignment yet.
        script.append(f"""INSERT INTO assignment_submissions (id, assignment_id, student_id, code, student_note, status, feedback, submitted_at, reviewed_at, check_result, check_asked_at)
SELECT gen_random_uuid(), a.id, s.id, {quote(code)}, {quote('Test: ' + shows)}, '{status}', {quote(feedback)}, now() - interval '{minutes} minutes', {reviewed},
  CASE WHEN EXISTS (SELECT 1 FROM assignment_checks k WHERE k.assignment_id = a.id) THEN 'WAITING' ELSE 'UNCHECKED' END, date_trunc('microseconds', now())
FROM assignments a JOIN lessons l ON l.id = a.lesson_id JOIN courses c ON c.id = l.course_id, students s JOIN users u ON u.id = s.user_id
WHERE a.title = {quote(title)} AND u.email = '{student.lower()}@code-check.test'
ORDER BY c.title LIKE '%(Arabic)%', l.order_index LIMIT 1;""")
    sql("BEGIN;\n" + "\n".join(script) + "\nCOMMIT;")
    print(f"Added {len(STUDENTS)} students and {len(rows)} answers. Waiting for the checks…")

    results = "SELECT coalesce(json_agg(json_build_array(u.email, a.title, s.student_note, s.check_result, s.check_details)), '[]') FROM assignment_submissions s JOIN assignments a ON a.id = s.assignment_id JOIN students t ON t.id = s.student_id JOIN users u ON u.id = t.user_id WHERE u.email LIKE '%@code-check.test';"
    for _ in range(90):
        found = json.loads(sql(results))
        if all(r[3] != "WAITING" for r in found):
            break
        time.sleep(1)
    got = {(r[0], r[1], r[2]): r for r in found}
    wrong = 0
    for student, title, expected, shows, *_ in rows:
        r = got.get((f"{student.lower()}@code-check.test", title, "Test: " + shows))
        details = json.loads(r[4]) if r and r[4] else {}
        why = ", ".join(details.get("notes") or []) or next((c["error"] for c in details.get("cases", []) if c.get("error")), "")
        good = bool(r) and r[3] == expected
        wrong += not good
        print("  " if good else "!!", f"{r[3] if r else 'MISSING':15}{student:8} {title:42} {shows}{f'  [{why[:90]}]' if why else ''}")
    print(f"{len(rows) - wrong} of {len(rows)} got the result they should.")


if __name__ == "__main__":
    if sys.argv[1:] not in (["add"], ["remove"]):
        sys.exit(__doc__)
    add() if sys.argv[1] == "add" else remove()
