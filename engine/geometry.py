"""Геометрия в координатах холста, ось Y направлена вниз."""
from math import dist
from itertools import pairwise


def resample(points, step=2):
    if not points or step <= 0:
        raise ValueError("Нужен штрих и положительный шаг")
    samples = [points[0]]
    remaining = step
    length = 0
    for a, b in pairwise(points):
        segment = dist(a, b)
        if not segment:
            continue
        length += segment
        while remaining <= segment:
            samples.append(tuple(x + (y - x) * remaining / segment
                                 for x, y in zip(a, b)))
            remaining += step
        remaining -= segment
    if dist(samples[-1], points[-1]) > 1e-7:
        samples.append(points[-1])
    return samples, length


def quality(error, limit):
    return max(0, 1 - error / limit)


def result(value, mark, hint, **metrics):
    return dict(score=round(100 * value), mark=mark, hint=hint, metrics=metrics)


def line(a, b, points, length):
    size = dist(a, b)
    dx, dy = b[0] - a[0], b[1] - a[1]
    offsets = [(dx * (y - a[1]) - dy * (x - a[0])) / size for x, y in points]
    peak = max(range(len(points)), key=lambda i: abs(offsets[i]))
    error = sum(map(abs, offsets)) / len(points)
    start, end = dist(a, points[0]), dist(b, points[-1])
    efficiency = dist(points[0], points[-1]) / length
    value = (.5 * quality(error, size * .08) + .15 * quality(start, size * .12)
             + .15 * quality(end, size * .12) + .2 * efficiency)
    mark = points[peak]
    if max(start, end) > max(4, abs(offsets[peak])):
        first = start > end
        mark = points[0] if first else points[-1]
        hint = ("Начни ближе к A" if first else "Закончи ближе к B")
        hint += f" — промах {max(start, end):.0f} px."
    elif efficiency < .9:
        hint = "Проведи линию одним движением без возврата."
    elif abs(offsets[peak]) > 3:
        if abs(dx) >= abs(dy):
            side = "вниз" if offsets[peak] * dx > 0 else "вверх"
        else:
            side = "влево" if offsets[peak] * dy > 0 else "вправо"
        hint = f"Линия ушла {side} на {abs(offsets[peak]):.0f} px. Веди руку ровнее."
    else:
        hint = "Отличная точность! Сохраняй этот темп."
    return result(value, mark, hint, mean=error, signed_peak=offsets[peak],
                  start=start, end=end, efficiency=efficiency)


def evaluate(kind, a, b, raw):
    points, length = resample([p[:2] for p in raw])
    if length < 5:
        raise ValueError("Слишком короткий штрих. Попробуй ещё раз.")
    if kind == "line" and dist(a, b) > 0:
        return line(a, b, points, length)
    raise ValueError("Проверь параметры задания.")
