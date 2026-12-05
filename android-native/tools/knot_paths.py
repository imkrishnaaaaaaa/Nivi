"""Makes the Nivi knot path data used by the app, from the same geometry as the logo design file.
The knot is one closed line on a lattice of 3 + 3 lines, joined by 4 small loops and 2 corner loops.
Run from android-native: python3 tools/knot_paths.py"""
import math, bisect

def f(v): return f"{v:.1f}".rstrip("0").rstrip(".")
def dpath(ps, close=False): return "M" + " L".join(f"{f(x)} {f(y)}" for x, y in ps) + (" Z" if close else "")

class Knot:
    def __init__(self, rot=45, fit=100, square=False, sp=30, L=46, k=24, K=46, kq=15, fitbox=False):
        U = []
        def seg(a, b, kd):
            n = max(2, int(math.dist(a, b) / 0.4))
            U.extend((a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n, kd) for i in range(n))
        def line(a, b): seg(a, b, "u" if a[0] == b[0] else "v")
        def loop(p0, d0, p1, d1, ext):
            if square:
                a = (p0[0] + d0[0] * kq, p0[1] + d0[1] * kq); b = (p1[0] + d1[0] * kq, p1[1] + d1[1] * kq)
                if d0 == d1: ps = [p0, a, b, p1]
                else:
                    c = (a[0] * abs(d0[0]) + b[0] * abs(d1[0]), a[1] * abs(d0[1]) + b[1] * abs(d1[1]))
                    ps = [p0, a, c, b, p1]
                for x, y in zip(ps, ps[1:]): seg(x, y, "c")
                return
            c1 = (p0[0] + d0[0] * ext, p0[1] + d0[1] * ext); c2 = (p1[0] + d1[0] * ext, p1[1] + d1[1] * ext)
            for i in range(240):
                t = i / 240; m = 1 - t
                U.append((m**3 * p0[0] + 3 * m * m * t * c1[0] + 3 * m * t * t * c2[0] + t**3 * p1[0],
                          m**3 * p0[1] + 3 * m * m * t * c1[1] + 3 * m * t * t * c2[1] + t**3 * p1[1], "c"))
        s = sp
        line((s, -L), (s, L));   loop((s, L), (0, 1), (0, L), (0, 1), k)
        line((0, L), (0, -L));   loop((0, -L), (0, -1), (-s, -L), (0, -1), k)
        line((-s, -L), (-s, L)); loop((-s, L), (0, 1), (-L, s), (-1, 0), K)
        line((-L, s), (L, s));   loop((L, s), (1, 0), (L, 0), (1, 0), k)
        line((L, 0), (-L, 0));   loop((-L, 0), (-1, 0), (-L, -s), (-1, 0), k)
        line((-L, -s), (L, -s)); loop((L, -s), (1, 0), (s, -L), (0, -1), K)
        th = math.radians(rot); co, si = math.cos(th), math.sin(th)
        mp = lambda u, v: (u * co - v * si, u * si + v * co)
        XY = [mp(u, v) for u, v, _ in U]
        big = max(max(abs(x), abs(y)) for x, y in XY) if fitbox else max(math.hypot(x, y) for x, y in XY)
        sc = fit / big
        self.P = [(128 + x * sc, 128 + y * sc) for x, y in XY]
        self.kind = [kd for _, _, kd in U]
        self.cum = [0.0]
        for a, b in zip(self.P, self.P[1:]): self.cum.append(self.cum[-1] + math.dist(a, b))
        self.T = self.cum[-1] + math.dist(self.P[-1], self.P[0])
        # Crossings: u line over when (i + j) is even, which makes the weave alternate all the way round.
        self.unders = []
        vals = [-s, 0, s]
        for i, a in enumerate(vals):
            for j, b in enumerate(vals):
                X = mp(a, b); X = (128 + X[0] * sc, 128 + X[1] * sc)
                near = lambda kd: min((math.dist(p, X), n) for n, p in enumerate(self.P) if self.kind[n] == kd)[1]
                iu, iv = near("u"), near("v")
                self.unders.append((self.cum[iv] if (i + j) % 2 == 0 else self.cum[iu], X))
        self.unders.sort()

    def at(self, a):
        a %= self.T; i = bisect.bisect_right(self.cum, a) - 1
        j = (i + 1) % len(self.P); end = self.cum[i + 1] if i + 1 < len(self.cum) else self.T
        t = (a - self.cum[i]) / (end - self.cum[i]); p, q = self.P[i], self.P[j]
        return (p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t)

    def tn(self, a):
        p, q = self.at(a - .6), self.at(a + .6); d = math.dist(p, q) or 1
        t = ((q[0] - p[0]) / d, (q[1] - p[1]) / d)
        return t, (-t[1], t[0])

    def sub(self, a0, ln):
        a0 %= self.T; a1 = a0 + ln; n = len(self.P)
        out = [self.at(a0)]; j = bisect.bisect_right(self.cum, a0)
        while True:
            arc = self.cum[j % n] + (j // n) * self.T
            if arc >= a1: break
            out.append(self.P[j % n]); j += 1
        return out + [self.at(a1)]

    def pieces(self, g):
        """Pieces between under crossings, each cut back by g on both sides. rel is the arc from the draw origin."""
        us = [u for u, _ in self.unders]
        top = min(self.unders, key=lambda u: u[1][1])[0]
        origin = (top + g) % self.T
        out = []
        for k, u in enumerate(us):
            nxt = us[(k + 1) % len(us)] + (self.T if k + 1 == len(us) else 0)
            a0, ln = u + g, nxt - u - 2 * g
            out.append({"a0": a0 % self.T, "len": ln, "rel": (a0 - origin) % self.T, "pts": self.sub(a0, ln)})
        out.sort(key=lambda p: p["rel"])
        self.origin = origin
        return out

    def rel(self, a): return (a - self.origin) % self.T

KOTLIN = "app/src/main/java/com/nivi/app/ui/shell/KnotPaths.kt"
ICON = "app/src/main/res/drawable/ic_launcher_foreground.xml"
WIDTH = 12

def icon(ps):
    """The launcher foreground: the knot in white, sized so the launcher's mask turns the black background into the disc
    of the logo. Disc radius 118 on the 256 grid becomes the 36 dp visible radius of a 108 dp adaptive icon."""
    s = 36 / 118
    paths = "".join(f'\n    <path android:strokeColor="#FFFFFF" android:strokeWidth="10" android:strokeLineCap="butt" android:strokeLineJoin="round"\n        android:pathData="{dpath(p["pts"][:-1:3] + p["pts"][-1:])}"/>' for p in ps)
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- Made by tools/knot_paths.py from the logo geometry. Do not edit by hand. -->\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n    android:width="108dp" android:height="108dp"\n'
            '    android:viewportWidth="108" android:viewportHeight="108">\n'
            f'  <group android:scaleX="{s:.5f}" android:scaleY="{s:.5f}" android:translateX="{54 - 128 * s:.4f}" android:translateY="{54 - 128 * s:.4f}">'
            + paths + '\n  </group>\n</vector>\n')

def kotlin(k, ps):
    rows = []
    for p in ps:
        pts = p["pts"]
        # Every third point is still under 1.5 grid units apart, which keeps the file small.
        rows.append(f'    KnotPiece({f(p["rel"])}f, {f(p["len"])}f, "{dpath(pts[:-1:3] + pts[-1:])}"),')
    return ("// Made by tools/knot_paths.py from the logo geometry. Do not edit by hand: change the script and run it again.\n"
            "package com.nivi.app.ui.shell\n\n"
            "/** One stretch of the knot between two under crossings. start is the distance along the line from where tying begins. */\n"
            "internal class KnotPiece(val start: Float, val length: Float, val path: String)\n\n"
            "/** The Nivi knot on a 256 by 256 grid, cut into the 9 pieces that show its over and under crossings. */\n"
            "internal object KnotPaths {\n"
            "  const val GRID = 256f\n"
            f"  const val STROKE = {WIDTH}f\n"
            f"  const val TOTAL = {k.T:.1f}f\n"
            "  val PIECES = listOf(\n" + "\n".join(rows) + "\n  )\n}\n")

if __name__ == "__main__":
    k = Knot(); ps = k.pieces(WIDTH / 2 + 4.5)
    print(len(k.unders), "crossings,", len(ps), "pieces, length", round(k.T))
    assert len(k.unders) == 9 and len(ps) == 9
    assert abs(sum(p["len"] for p in ps) + 9 * (WIDTH + 9) - k.T) < 1e-6
    open(KOTLIN, "w").write(kotlin(k, ps))
    # The icon knot sits smaller inside the disc, with a thinner line, as in the final round's solid disc.
    small = Knot(fit=76); sp = small.pieces(10 / 2 + 4.5)
    assert len(sp) == 9
    open(ICON, "w").write(icon(sp))
