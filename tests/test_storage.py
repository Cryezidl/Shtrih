import tempfile
import unittest
from pathlib import Path
from engine.service import handle


class Storage(unittest.TestCase):
    def test_rounds(self):
        with tempfile.TemporaryDirectory() as folder:
            path = Path(folder) / "test.sqlite"
            req = dict(kind="line", level=1, target=[[0, 0], [100, 0]], task=1,
                       round="a", action="draw", stroke=[[0, 0], [0, 0]])
            with self.assertRaises(ValueError):
                handle(req, path)
            self.assertFalse(path.exists())
            handle(dict(req, stroke=[[0, 0], [40, 0]]), path)
            with self.assertRaises(ValueError):
                handle(dict(req, action="finish"), path)
            for rid, last in [("a", -1), ("b", 500)]:
                req.update(round=rid, stroke=req["target"])
                for task in range(1, 6):
                    handle(dict(req, task=task), path)
                self.assertEqual(handle(dict(req, action="finish"), path), [500, last])
            history = handle(dict(req, action="history"), path)
            self.assertEqual(sum(line.startswith("A|") for line in history), 10)
            self.assertEqual(sum(line.startswith("R|") for line in history), 2)
            self.assertIn("B|500", history)
            self.assertFalse(handle(dict(req, action="history", level=2), path))
            self.assertFalse(handle(dict(req, action="history", kind="circle"), path))
