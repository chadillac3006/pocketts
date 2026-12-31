"""Counts the objects in a heap dump by class: what is still there after everything was closed."""
import struct, sys
from collections import Counter


def count(path):
    data = open(path, "rb").read()
    at = data.index(b"\0") + 1
    size = struct.unpack(">I", data[at:at + 4])[0]
    at += 12
    ref = ">I" if size == 4 else ">Q"
    names, classes, found = {}, {}, Counter()
    prim = {4: 1, 5: 2, 6: 4, 7: 8, 8: 1, 9: 2, 10: 4, 11: 8, 2: size}
    roots = {0xFF: size, 0x01: 2 * size, 0x02: size + 8, 0x03: size + 8, 0x04: size + 4, 0x05: size, 0x06: size + 4, 0x07: size, 0x08: size + 8,
             0x89: size, 0x8A: size, 0x8B: size, 0x8C: size, 0x8D: size, 0x8E: size + 8, 0x90: size, 0xFE: 4 + size}
    rid = lambda o: struct.unpack_from(ref, data, o)[0]
    while at < len(data):
        tag, _, length = struct.unpack_from(">BII", data, at)
        at += 9
        end = at + length
        if tag == 0x01:
            names[rid(at)] = data[at + size:end].decode("utf-8", "replace")
        elif tag == 0x02:
            classes[rid(at + 4)] = names.get(rid(at + 8 + size), "?").replace("/", ".")
        elif tag in (0x0C, 0x1C):
            o = at
            while o < end:
                sub = data[o]
                o += 1
                if sub in roots:
                    o += roots[sub]
                elif sub == 0x20:
                    o += 7 * size + 8
                    n = struct.unpack_from(">H", data, o)[0]; o += 2
                    for _ in range(n):
                        o += 3 + prim[data[o + 2]]
                    n = struct.unpack_from(">H", data, o)[0]; o += 2
                    for _ in range(n):
                        o += size + 1 + prim[data[o + size]]
                    n = struct.unpack_from(">H", data, o)[0]; o += 2 + n * (size + 1)
                elif sub == 0x21:
                    found[rid(o + size + 4)] += 1
                    o += 2 * size + 8 + struct.unpack_from(">I", data, o + 2 * size + 4)[0]
                elif sub == 0x22:
                    o += 2 * size + 8 + size * struct.unpack_from(">I", data, o + size + 4)[0]
                elif sub == 0x23:
                    o += size + 9 + prim[data[o + size + 8]] * struct.unpack_from(">I", data, o + size + 4)[0]
                else:
                    raise ValueError(f"unknown record {sub:#x} at {o}")
        at = end
    return Counter({classes.get(c, "?"): n for c, n in found.items()})


if __name__ == "__main__":
    for name, n in count(sys.argv[1]).most_common(40):
        print(n, name)
