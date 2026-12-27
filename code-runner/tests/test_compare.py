import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), ".."))
import compare as c


class Text(unittest.TestCase):
    def same(self, a, b, *notes):
        self.assertEqual(c.printed(a, b), set(notes), (a, b))

    def differs(self, a, b):
        self.assertIsNone(c.printed(a, b), (a, b))

    def test_what_nobody_can_see_is_a_clean_pass(self):
        self.same("Hello\nWorld\n", "Hello  \r\nWorld\r\n\n\n")
        self.same("a b", "a\xa0b")
        self.same("Hello", "\u200bHello\ufeff")

    def test_forgiven_and_named(self):
        self.same("Welcome, Mona!", "Welcome,  Mona!", c.SPACES)
        self.same("hello world", "helloworld", c.SPACES)
        self.same("[1, 2, 3]", "[1,2,3]", c.SPACES)
        self.same("a\nb", "a\n\nb", c.SPACES)
        self.same("Pass", "pass", c.CAPITALS)
        self.same("She said \"hi\"", "She said 'hi'", c.QUOTES)
        self.same("She said \"hi\"", "She said “hi”", c.QUOTES)
        self.same("Welcome, Mona!", "Welcome Mona", c.PUNCTUATION)
        self.same("3.0", "3", c.NUMBERS)
        self.same("Total: 3.33", "Total: 3.3333333", c.NUMBERS)
        self.same("0.3", "0.30000000000000004", c.NUMBERS)
        self.same("Age: 20", "Age: ٢٠")
        self.same("Welcome, Mona!", "welcome , mona", c.SPACES, c.CAPITALS, c.PUNCTUATION)
        self.same("Area: 153.94\nCircumference: 43.98", "The area is 153.94\nand around it 43.98", c.WORDING)

        self.same("Equilateral", "The triangle is equilateral.", c.WORDING)

    def test_really_different(self):
        self.differs("Valid", "It is invalid")
        self.differs("Pass", "Fail")
        self.differs("12", "1 2")
        self.differs("5", "23")
        self.differs("5", "-5")
        self.assertIsNone(c.text("10 - 5", "10 5"))
        self.differs("3", "3.4")
        self.differs("35", "3.5")
        self.differs("1\n2\n3", "3\n2\n1")
        self.differs("Hello", "")
        self.differs("...", "")
        self.differs("Total: 5", "Total: 5 5")
        self.differs("  *\n ***\n", "*\n***\n")
        self.same("  *\n ***", "  *  \n ***\n")


class Values(unittest.TestCase):
    I = staticmethod(lambda n: ["i", str(n)])

    def test_values(self):
        one, two = self.I(1), self.I(2)
        self.assertEqual(c.value(["f", "3.0"], self.I(3)), set())
        self.assertEqual(c.value(["f", "0.3"], ["f", "0.30000000000000004"]), set())
        self.assertEqual(c.value(["l", [one, two]], ["t", [one, two]]), {c.KIND})
        self.assertIsNone(c.value(["l", [one, two]], ["l", [two, one]]))
        self.assertEqual(c.value(["S", [one, two]], ["S", [two, one]]), set())
        self.assertEqual(c.value(["d", [[one, two], [two, one]]], ["d", [[two, one], [one, two]]]), set())
        self.assertEqual(c.value(["b", True], one), {c.KIND})
        self.assertIsNone(c.value(["b", False], ["n"]))
        self.assertIsNone(c.value(self.I(3), ["s", "3"]))
        self.assertIsNone(c.value(self.I(3), self.I(4)))
        self.assertEqual(c.value(["s", "Both"], ["s", "both "]), {c.CAPITALS})
        self.assertIsNone(c.value(["s", "1[.]1"], ["s", "1.1"]))
        self.assertIsNone(c.value(self.I(10 ** 400), ["f", "1.0"]))


class Tables(unittest.TestCase):
    T = staticmethod(lambda columns, *rows: {"columns": columns, "rows": [list(r) for r in rows]})

    def test_tables(self):
        want = self.T(["name", "price"], ("Pen", "5.00"), ("Bag", "90.00"))
        self.assertEqual(c.table(want, self.T(["NAME", "price"], ("Pen", "5"), ("Bag", "90.0")), True), set())
        self.assertEqual(c.table(want, self.T(["price", "name"], ("5", "Pen"), ("90", "Bag")), True), {c.COLUMN_ORDER})
        self.assertEqual(c.table(want, self.T(["product", "price"], ("Pen", "5"), ("Bag", "90")), True), {c.COLUMN_NAMES})
        other = self.T(["name", "price"], ("Bag", "90"), ("Pen", "5"))
        self.assertIsNone(c.table(want, other, True))
        self.assertEqual(c.table(want, other, False), set())
        self.assertEqual(c.table(want, other, None), {c.ROW_ORDER})
        self.assertIsNone(c.table(want, self.T(["name", "price"], ("Pen", "5")), False))
        self.assertIsNone(c.table(self.T(["a"], (None,)), self.T(["a"], ("",)), False))


if __name__ == "__main__":
    unittest.main()
