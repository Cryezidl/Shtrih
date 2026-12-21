import unittest
from engine.geometry import cube


class Cubes(unittest.TestCase):
    def setUp(self):
        self.v = [[300,160],[140,160],[300,320],[140,320],[400,130],[280,130],[400,250]]
        self.paths = [[self.v[a], self.v[b]] for a, b in
                      [(0,4),(2,6),(4,6),(1,5),(5,4)]]

    def test_reverse_order(self):
        self.assertEqual(cube(self.v,4,[p[::-1] for p in reversed(self.paths)])["score"],100)

    def test_incomplete(self):
        with self.assertRaises(ValueError):
            cube(self.v,4,self.paths[:-1])

    def test_duplicate(self):
        self.paths[0] = self.paths[1]
        self.assertLessEqual(cube(self.v,4,self.paths)["score"],80)

    def test_bend(self):
        self.paths[0].insert(1,[350,210])
        self.assertLess(cube(self.v,4,self.paths)["metrics"]["grades"][0],50)

    def test_gap(self):
        self.paths[0][1] = [380,130]
        self.assertLess(cube(self.v,4,self.paths)["score"],95)
