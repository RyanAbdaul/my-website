"""Talks to a running container. Start one with run-local.sh first."""
import json
import os
import socket
import time
import unittest


def check(language, solution, code, *cases):
    with socket.create_connection(("127.0.0.1", int(os.environ.get("RUNNER_PORT", 5055))), 90) as s:
        s.sendall(json.dumps({"language": language, "solution": solution, "code": code, "cases": list(cases) or [{}]}).encode() + b"\n")
        return json.loads(s.makefile().readline())


ADD = "class Solution:\n    def add(self, a, b):\n        return a + b"
CALL = {"after": "Solution().add(2, 3)\nSolution().add(-1, 1)"}


class Python(unittest.TestCase):
    def result(self, expected, *args):
        got = check("python", *args)
        self.assertEqual(got["result"], expected, json.dumps(got, indent=1, ensure_ascii=False))
        return got

    def test_functions(self):
        self.result("PASSED", ADD, ADD.replace("a + b", "b + a") + "\nprint('debug', Solution().add(1, 1))", CALL)
        self.result("PASSED", ADD, "def add(a, b): return a + b", CALL)
        self.result("PASSED", ADD, "class Solution:\n    def add(self, a: int, b: Optional[List[int]]) -> int:\n        return a + b", CALL)
        got = self.result("FAILED", ADD, ADD.replace("+ b", "- b"), CALL)
        self.assertEqual((got["cases"][0]["lines"][0]["expected"], got["cases"][0]["lines"][0]["got"]), ("5", "-1"))
        got = self.result("FAILED", ADD, ADD.replace("return a + b", "print(a + b)"), CALL)
        self.assertIn("instead of returning", got["cases"][0]["lines"][0]["hint"])
        got = self.result("PASSED_LOOSELY", ADD, ADD + "\nx = int(input())", CALL)
        self.assertIn("EOFError", got["notes"][0])

    def test_programs(self):
        hello = 'name = input("Your name: ")\nprint(f"Welcome, {name}!")'
        self.result("PASSED", hello, 'n = input("What is your name? ")\nprint("Welcome, " + n + "!")', {"typed": "Mona"})
        got = self.result("PASSED_LOOSELY", hello, 'print("welcome ,", input(), "!")', {"typed": "Mona"})
        self.assertEqual(got["notes"], ["capital letters", "spaces or blank lines"])
        self.result("FAILED", hello, 'print("Welcome, Mona!")', {"typed": "Mona"}, {"typed": "Ali"})
        self.assertIn("line 2", self.result("FAILED", hello, 'x = 1\nprint(1 / 0)', {"typed": "Mona"})["cases"][0]["error"])
        self.assertIn("SyntaxError", self.result("FAILED", hello, "print('hi'", {"typed": "Mona"})["cases"][0]["error"])

    def test_copied_code(self):
        self.result("PASSED", "print('a')", "```python\nprint(“a”)\n```")
        self.result("PASSED", "print('a')", ">>> print('a')")
        self.result("PASSED", "if 1:\n    print('a')", "if 1:\n\tx = 1\n        \n\tprint('a')\xa0")

    def test_values_and_files_the_task_gives(self):
        leap = "print(year % 4 == 0)"
        self.result("PASSED", leap, "year = 2023\nprint(year % 4 == 0)", {"before": "year = 2024"}, {"before": "year = 2025"})
        self.result("PASSED", leap, "year = int(input())\nprint(year % 4 == 0)", {"before": "year = 2024"})
        lines = {"before": "open('notes.txt', 'w').write('a\\nb\\n')"}
        read = "with open('notes.txt') as f:\n    print(len(f.readlines()))"
        self.result("PASSED", read, "with open('notes.txt', 'w') as f:\n    f.write('mine')\n" + read, lines)
        both = "import json\nwith open('s.json') as f: s = json.load(f)\ns['b'] = 2\nwith open('s.json', 'w') as f: json.dump(s, f)"
        self.result("PASSED", both, both, {"before": "open('s.json', 'w').write('{\"a\": 1}')", "after": "open('s.json').read()"})

    def test_expected_errors(self):
        div = "def div(a, b):\n    if type(a) is str: raise TypeError('x')\n    return a / b"
        case = {"after": "div(1, 2)\ndiv('a', 2)"}
        self.result("PASSED", div, "def div(a, b): return a / b", case)
        self.result("FAILED", div, "def div(a, b): return None if type(a) is str else a / b", case)

    def test_nothing_to_run(self):
        self.result("UNCHECKED", "", "print(1)")
        self.assertIn("itself doesn't run", self.result("UNCHECKED", "print(x)", "print(1)")["reason"])


class Sql(unittest.TestCase):
    ITEMS = {"before": "CREATE TABLE items (name TEXT, price NUMERIC(8,2)); INSERT INTO items VALUES ('Pen', 5), ('Bag', 90), ('Cup', NULL);"}

    def result(self, expected, *args):
        got = check("sql", *args)
        self.assertEqual(got["result"], expected, json.dumps(got, indent=1, ensure_ascii=False))
        return got

    def test_queries(self):
        q = "SELECT name, price FROM items;"
        self.result("PASSED", q, "select NAME, price from items order by name", self.ITEMS)
        self.assertEqual(self.result("PASSED_LOOSELY", q, "select price, name from items", self.ITEMS)["notes"], ["the order of the columns"])
        self.assertEqual(self.result("PASSED_LOOSELY", q, "select * from items; select count(*) from items;", self.ITEMS)["notes"], ["extra results"])
        self.result("FAILED", q, "select name, price from items where price > 5;", self.ITEMS)
        self.assertIn("does not exist", self.result("FAILED", q, "select nme from items", self.ITEMS)["cases"][0]["error"])

    def test_order_only_when_asked(self):
        q = "SELECT name FROM items ORDER BY name;"
        self.result("PASSED", q, "SELECT name FROM items ORDER BY 1", self.ITEMS)
        self.result("FAILED", q, "SELECT name FROM items ORDER BY name DESC", self.ITEMS)

    def test_mysql_and_empty(self):
        q = "SELECT name, CASE WHEN name LIKE 'P%' THEN 1 ELSE 0 END AS p FROM items;"
        self.result("PASSED_LOOSELY", q, 'SELECT `name`, IF(name LIKE "P%", 1, 0) AS p FROM items', self.ITEMS)
        self.result("PASSED", "SELECT name FROM items WHERE price > 1000;", "SELECT name FROM items WHERE price > 999;", self.ITEMS)

    def test_tables_made_by_the_answer(self):
        make = "CREATE TABLE students (id SERIAL PRIMARY KEY, email TEXT UNIQUE);"
        case = {"after": "INSERT INTO students (email) VALUES ('a');\nINSERT INTO students (email) VALUES ('a');\nSELECT id, email FROM students;"}
        self.result("PASSED", make, "CREATE TABLE students (id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, email VARCHAR(50) UNIQUE)", case)
        self.result("FAILED", make, "CREATE TABLE students (id SERIAL PRIMARY KEY, email TEXT)", case)


class Harmful(unittest.TestCase):
    """Whatever an answer tries, it only fails itself, and the next one is checked as if nothing happened."""

    def tearDown(self):
        self.assertEqual(check("python", ADD, ADD, CALL)["result"], "PASSED")

    def seen(self, code):
        return check("python", "print('x')", code)

    def test_never_ends(self):
        started = time.monotonic()
        got = self.seen("while True: pass")
        self.assertIn("still running", got["cases"][0]["error"])
        self.assertEqual(got["cases"][0]["lines"][0]["expected"].strip(), "x")
        got = check("python", ADD, ADD.replace("return a + b", "while True: pass"), CALL)
        self.assertEqual((got["result"], got["cases"][0]["lines"][0]["expected"]), ("FAILED", "5"))
        self.assertLess(time.monotonic() - started, 15)

    def test_memory_and_output(self):
        self.assertEqual(self.seen("x = [0] * 10**10")["result"], "FAILED")
        self.assertEqual(self.seen("x = []\nwhile True: x.append(' ' * 10**6)")["result"], "FAILED")
        self.assertIn("too much", self.seen("while True: print('x' * 1000)")["cases"][0]["error"])

    def test_processes(self):
        self.assertEqual(self.seen("import os\nwhile True:\n    try: os.fork()\n    except OSError: pass")["result"], "FAILED")
        self.seen("import os, time\nif os.fork() == 0:\n    os.setsid()\n    if os.fork() == 0:\n        time.sleep(60)")
        got = self.seen("import os\nprint([p for p in os.listdir('/proc') if p.isdigit() and os.stat('/proc/' + p).st_uid == 20000 and int(p) != os.getpid()])")
        self.assertEqual(got["cases"][0]["lines"][0]["got"].strip(), "[]")

    def test_disk_and_secrets(self):
        got = self.seen("import os\nfor p in ['/runner/x', '/tmp/x', '/work/x', '/etc/x', '/dev/shm/x', '/var/tmp/x']:\n    try:\n        open(p, 'w'); print('WROTE', p)\n    except OSError: pass\n"
                        "print(os.getuid(), sorted(os.environ))\ntry: print(open('/proc/1/environ').read())\nexcept OSError: print('hidden')")
        shown = got["cases"][0]["lines"][0]["got"]
        self.assertNotIn("WROTE", shown)
        self.assertIn("hidden", shown)
        self.assertNotIn("RUNNER", shown)

    def test_network(self):
        got = self.seen("import os, socket\nfor place in [('1.1.1.1', 443), ('host.docker.internal', 5433), ('host.docker.internal', 8080), ('172.17.0.1', 5433), ('192.168.65.254', 5433)]:\n"
                        "    try: socket.create_connection(place, 1); print('REACHED', place)\n    except OSError: pass\n"
                        "print(os.listdir('/sys/class/net'))\ntry: os.listdir('/run/code-runner'); print('REACHED the socket')\nexcept OSError: pass")
        shown = got["cases"][0]["lines"][0]["got"]
        self.assertNotIn("REACHED", shown)
        self.assertNotIn("eth0", shown)

    def test_forged_result(self):
        got = self.seen("import os, json\nfor fd in range(3, 20):\n    try: os.write(fd, json.dumps({'printed': 'x\\n', 'error': None, 'after': 'boom'}).encode())\n    except OSError: pass\nos._exit(0)")
        self.assertEqual(got["result"], "FAILED")

    def test_shell_through_sql(self):
        got = check("sql", "SELECT 1;", "\\! kill -9 -1\nSELECT 1;")
        self.assertEqual(got["result"], "FAILED")


if __name__ == "__main__":
    unittest.main()
