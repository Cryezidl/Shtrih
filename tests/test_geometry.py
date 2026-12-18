import unittest
from engine.geometry import evaluate, resample


class Lines(unittest.TestCase):
    def check_line(self, *points):
        return evaluate("line", (0, 0), (100, 0), points)["score"]

    def test_quality(self):
        a, b = (0, 0), (100, 0)
        self.assertEqual(self.check_line(a, b), 100)
        self.assertLess(self.check_line(a, (5, 0)), 10)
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

class Shapes(unittest.TestCase):
    def test_circles(self):
        from math import tau, cos, sin
        ring = [(100*cos(i*tau/100), 100*sin(i*tau/100)) for i in range(201)]
        for kind in ("free", "circle"):
            def score(points):
                return evaluate(kind, (0, 0), (100, 0), points)["score"]
            self.assertGreaterEqual(score(ring[:101]), 98)
            for path in [ring[:26], ring, ring[:51]+ring[49::-1]]:
                self.assertLess(score(path), 45)
            self.assertLess(score([(x, y*.6) for x, y in ring[:101]]), 85)

    def test_depth(self):
        def score(end):
            return evaluate("depth", (0, 0), (100, -100), [(0, 0), end])["score"]
        self.assertEqual(score((50, -50)), 100)
        for end in [(-50, 50), (100, 0), (10, -10), (110, -110), (50, -30)]:
            self.assertLess(score(end), 100)


    def test_perspective_horizon(self):
        def score(t):
            return evaluate("depth", (0, 0), (200, -100),
                            [(0, 0), (200*t, -100*t)])["score"]
        self.assertEqual(score(.5), 100)
        self.assertEqual(score(1), 50)
        self.assertGreater(score(.99), score(1.01))
        self.assertLessEqual(score(.99)-score(1.01), 11)
        self.assertEqual(score(1.1), 0)

    def test_extra_arc(self):
        from math import tau, cos, sin
        ring = [(100*cos(i*tau/100), 100*sin(i*tau/100)) for i in range(109)]
        for kind in ("circle", "free"):
            data = evaluate(kind, (0, 0), (100, 0), ring)
            self.assertIn("раньше", data["hint"])
