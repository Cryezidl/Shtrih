import unittest
from engine.geometry import evaluate, resample


class Lines(unittest.TestCase):
    def check_line(self, *points):
        return evaluate("line", (0, 0), (100, 0), points)["score"]

    def test_quality(self):
        a, b = (0, 0), (100, 0)
        self.assertEqual(self.check_line(a, b), 100)
        for stroke in [(a, (50, 20), b), (a, (70, 0)), (a, b, a, b), (b, a)]:
            self.assertLess(self.check_line(*stroke), 100)

    def test_click(self):
        with self.assertRaises(ValueError):
            self.check_line((1, 1), (1, 1))

    def test_step(self):
        self.assertEqual(resample([(0, 0), (1, 0), (1, 0), (1, 3)])[0],
                         [(0, 0), (1, 1), (1, 3)])

    def test_density(self):
        dense = [(x, x / 5) for x in range(50)]
        self.assertEqual(self.check_line(*dense, (50, 10), (100, 0)),
                         self.check_line((0, 0), (50, 10), (100, 0)))
