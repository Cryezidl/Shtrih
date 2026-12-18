"""Геометрия в координатах холста, ось Y направлена вниз."""
from math import atan2, cos, dist, pi, remainder, tau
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
    # Короткий фрагмент на прямой не заменяет весь отрезок.
    value *= min(1, dist(points[0], points[-1]) / (.9 * size))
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
    if kind in ("circle", "free"):
        return circle(a, b, points, length, kind == "free")
    if kind == "depth" and dist(a, b) > 0:
        return depth(a, b, points, length)
    raise ValueError("Проверь параметры задания.")


def circle(center, start, points, length, free):
    samples = points[:-1] if points[0] == points[-1] else points
    count = len(samples)
    if free:
        center = [sum(axis) / count for axis in zip(*samples)]
    radii = [dist(p, center) for p in samples]
    radius = sum(radii) / count if free else dist(center, start)
    if radius < 20:
        raise ValueError("Нарисуй окружность крупнее.")
    errors = [abs(r - radius) for r in radii]
    mean = sum(errors) / count / radius
    angles = [atan2(y - center[1], x - center[0]) for x, y in points]
    turns = abs(sum(remainder(b - a, tau) for a, b in pairwise(angles))) / tau
    gap = dist(points[0], points[-1]) / radius
    miss = 0 if free else dist(start, points[0]) / radius
    travel = length / (tau * radius)
    value = (quality(mean, .3) * .65 + quality(gap, .6) * .2 + quality(miss, .5) * .15)
    value *= quality(abs(turns - 1), 1) * quality(abs(travel - 1), 1)
    peak = errors.index(max(errors))
    mark = samples[peak]
    if turns > 1.3 or travel > 1.45:
        hint = "Остановись после одного оборота."
    elif turns > 1.02 and gap > .15:
        hint, mark = "Ты прошёл точку старта. Остановись чуть раньше.", points[-1]
    elif turns < .7 or gap > .25:
        hint, mark = "Заверши полный оборот и замкни контур.", points[-1]
    elif miss > .15:
        hint, mark = "Начни с отмеченной точки A.", points[0]
    elif errors[peak] > 4:
        direction = "ближе к центру" if radii[peak] > radius else "дальше от центра"
        hint = f"Здесь веди на {errors[peak]:.0f} px {direction}."
    else:
        hint = "Ровный круг! Попробуй следующий."
    data = result(value, mark, hint, turns=turns, gap=gap, mean=mean,
                  center=center, radius=radius, travel=travel)
    data["reference"] = [*center, radius]
    return data


def depth(a, v, points, length):
    origin, end = points[0], points[-1]
    size, span = dist(a, v), dist(origin, end)
    if span < 5:
        raise ValueError("Проведи ребро без возврата к началу.")
    dx, dy = end[0] - origin[0], end[1] - origin[1]
    vx, vy = v[0] - a[0], v[1] - a[1]
    alignment = (dx * vx + dy * vy) / (size * span)
    start = dist(origin, a)
    shape = line(origin, end, points, length)
    # Доля пути по вертикали. У горизонта сохраняется половина
    # баллов за геометрию, при перелёте на 10% штраф достигает 100%.
    height = v[1] - origin[1]
    progress = dy / height if height else 0
    stop = quality(max(0, progress - .9), .2)
    value = (quality(1 - alignment, 1 - cos(pi / 6)) * quality(start, size * .15)
             * shape["score"] / 100 * min(1, 3 * span / size) * stop)
    mark = end
    if start > size * .05:
        hint, mark = "Начни точно из угла A.", origin
    elif progress <= 0 or alignment <= 0:
        hint, value = "Веди ребро в сторону точки V на горизонте.", 0
    elif progress > .9:
        hint = "Остановись раньше, примерно на полпути к V."
    elif span < size / 3:
        hint = "Проведи ребро длиннее."
    elif alignment < .999:
        hint = "Направь ребро точнее к V. Пунктир показывает продолжение."
    else:
        hint, mark = shape["hint"], shape["mark"]
    return result(value, mark, hint, cosine=alignment, start=start, span=span,
                  mean=shape["metrics"]["mean"], progress=progress, stop=stop)
