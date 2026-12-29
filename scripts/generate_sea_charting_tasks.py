#!/usr/bin/env python3
"""Regenerate the task rows in SailingChartingTable.java from the game's own data.

Usage: python3 scripts/generate_sea_charting_tasks.py <game cache folder> <runelite-api jar>

The cache folder is the one RuneLite keeps up to date (~/.runelite/jagexcache/oldschool/LIVE).
Its SAILING_CHARTING_CORE table has one row per task with the hint text, sea, hazard and dock. The
cache doesn't say which varbit belongs to a row, but the two share a name in RuneLite's gameval
constants: row SAILING_CHARTING_X_CORE is completed when varbit SAILING_CHARTING_X_COMPLETE is
set. Those constants are read from the jar with javap. The rows between the table's start and end
markers are replaced in place; compare the counts it prints with the OSRS Wiki before committing.
"""
import bz2
import os
import re
import subprocess
import sys
import zlib
from collections import Counter

CONFIG_INDEX, DBROW_ARCHIVE = 2, 38
STRING_TYPE, LONG_TYPE = 36, 35

# Table ids and columns, named in net.runelite.api.gameval.DBTableID.
CORE, SEA, HAZARD, DOCK = 154, 201, 200, 194
CORE_HINT, CORE_SEA, CORE_SEA_SECONDARY, CORE_TYPE, CORE_HAZARD, CORE_DOCK = 1, 2, 3, 5, 6, 7
SEA_ID, SEA_NAME, SEA_TYPE, SEA_OCEAN = 0, 2, 3, 4
SEA_TYPE_MISCELLANEOUS = 2
HAZARD_NAME, DOCK_LEVEL = 1, 4

# Charting type table id -> (exported type, Sailing level its tool needs)
TYPES = {155: ('generic', 1), 156: ('spyglass', 1), 158: ('crate', 12),
         157: ('current', 22), 160: ('diving', 38), 159: ('weather', 57)}
# Sailing level of the boat part that makes each hazard passable, from the OSRS Wiki.
HAZARD_LEVELS = {'Stormy seas': 24, 'Fetid waters': 40, 'Crystal-flecked waters': 66,
                 'Tangled kelp': 72, 'Icy seas': 78}
# The one row whose varbit has another name. They are each other's only leftover.
VARBIT_NAMES = {'WEATHER_TROLL_PORTH_GWENITH': 'WEATHER_TROLL_VAGABONDS_REST'}
NOT_A_TASK = 'FULL_COMPLETION_EVER'

TABLE = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'java', 'io', 'kimpton',
                     'accountdataexporter', 'exporters', 'SailingChartingTable.java')
START, END = 'Arrays.asList(\n', '\n\t));'


class Reader:
    def __init__(self, data):
        self.data, self.pos = data, 0

    def uint(self, size):
        self.pos += size
        return int.from_bytes(self.data[self.pos - size:self.pos], 'big')

    def int32(self):
        self.pos += 4
        return int.from_bytes(self.data[self.pos - 4:self.pos], 'big', signed=True)

    def smart(self):
        return self.uint(1) if self.data[self.pos] < 128 else self.uint(2) - 0x8000

    def big_smart(self):
        return self.uint(2) if self.data[self.pos] < 128 else self.uint(4) & 0x7fffffff

    def varint(self):
        value = shift = 0
        while True:
            byte = self.uint(1)
            value |= (byte & 127) << shift
            shift += 7
            if byte < 128:
                return value

    def string(self):
        end = self.data.index(0, self.pos)
        text = self.data[self.pos:end].decode('cp1252')
        self.pos = end + 1
        return text


def read_container(cache, index, archive):
    """One archive, reassembled from its 520-byte sectors and decompressed."""
    with open(os.path.join(cache, f'main_file_cache.idx{index}'), 'rb') as f:
        f.seek(archive * 6)
        entry = f.read(6)
    size, sector = int.from_bytes(entry[:3], 'big'), int.from_bytes(entry[3:], 'big')
    data = b''
    with open(os.path.join(cache, 'main_file_cache.dat2'), 'rb') as f:
        while len(data) < size:
            f.seek(sector * 520)
            block = f.read(520)
            assert int.from_bytes(block[:2], 'big') == archive and block[7] == index, 'corrupt cache'
            sector = int.from_bytes(block[4:7], 'big')
            data += block[8:]
    compression, length = data[0], int.from_bytes(data[1:5], 'big')
    if compression == 0:
        return data[5:5 + length]
    body = data[9:9 + length]
    return bz2.decompress(b'BZh1' + body) if compression == 1 else zlib.decompress(body, 31)


def read_file_ids(cache, index, archive):
    """The ids of the files inside an archive, from the index's reference table."""
    r = Reader(read_container(cache, 255, index))
    protocol = r.uint(1)
    if protocol >= 6:
        r.uint(4)
    flags = r.uint(1)
    number = r.big_smart if protocol >= 7 else lambda: r.uint(2)

    def ids(count):
        out, last = [], 0
        for _ in range(count):
            last += number()
            out.append(last)
        return out

    archives = ids(number())
    names, whirlpool, sizes, extra = (flags & bit for bit in (1, 2, 4, 8))
    r.pos += len(archives) * (8 + (4 if names else 0) + (64 if whirlpool else 0) + (8 if sizes else 0)
                              + (4 if extra else 0))
    counts = [number() for _ in archives]
    return {a: ids(count) for a, count in zip(archives, counts)}[archive]


def read_files(cache, index, archive):
    ids, data = read_file_ids(cache, index, archive), read_container(cache, index, archive)
    chunks = data[-1]
    sizes = Reader(data)
    sizes.pos = len(data) - 1 - chunks * len(ids) * 4
    files, pos = [b''] * len(ids), 0
    for _ in range(chunks):
        size = 0
        for i in range(len(ids)):
            size += sizes.int32()
            files[i] += data[pos:pos + size]
            pos += size
    return dict(zip(ids, files))


def read_row(data):
    """(table id, {column: first value}). Every column used here holds a single value."""
    r, table, columns = Reader(data), None, {}
    read = {STRING_TYPE: r.string, LONG_TYPE: lambda: r.uint(8)}
    while opcode := r.uint(1):
        if opcode == 3:
            r.uint(1)
            while (column := r.uint(1)) != 255:
                types = [r.smart() for _ in range(r.uint(1))]
                values = [read.get(t, r.int32)() for _ in range(r.smart()) for t in types]
                columns[column] = values[0] if values else None
        elif opcode == 4:
            table = r.varint()
        else:
            raise ValueError(f'unknown opcode {opcode}')
    return table, columns


def read_constants(jar):
    """({row id: task name}, {task names that have a varbit})"""
    out = subprocess.run(['javap', '-constants', '-cp', jar, 'net.runelite.api.gameval.VarbitID',
                          'net.runelite.api.gameval.DBTableID$SailingChartingCore$Row'],
                         check=True, capture_output=True, text=True).stdout
    rows = {int(m[2]): m[1] for m in re.finditer(r'int SAILING_CHARTING_(\w+)_CORE = (\d+);', out)}
    varbits = set(re.findall(r'int SAILING_CHARTING_(\w+)_COMPLETE = \d+;', out)) - {NOT_A_TASK}
    return rows, varbits


def quote(text):
    return '"' + text.replace('\\', '\\\\').replace('"', '\\"') + '"'


def main():
    cache, jar = sys.argv[1:]
    tables = {CORE: {}, SEA: {}, HAZARD: {}, DOCK: {}}
    for row_id, data in read_files(cache, CONFIG_INDEX, DBROW_ARCHIVE).items():
        table, columns = read_row(data)
        if table in tables:
            tables[table][row_id] = columns
    seas = tables[SEA]

    names, varbits = read_constants(jar)
    assert names.keys() == tables[CORE].keys(), 'the cache and the jar are from different game updates'
    names = {row_id: VARBIT_NAMES.get(name, name) for row_id, name in names.items()}
    assert sorted(names.values()) == sorted(varbits), set(names.values()) ^ varbits

    rows = []
    for row_id, task in tables[CORE].items():
        kind, level = TYPES[task[CORE_TYPE]]
        sea = seas[task[CORE_SEA]]
        miscellaneous = sea[SEA_TYPE] == SEA_TYPE_MISCELLANEOUS
        if miscellaneous:  # filed under e.g. "Bonus Drinks", so the second sea is where it is
            sea = seas[task[CORE_SEA_SECONDARY]]
        hazard = tables[HAZARD][task[CORE_HAZARD]][HAZARD_NAME] if CORE_HAZARD in task else None
        if hazard:
            level = max(level, HAZARD_LEVELS[hazard])
        if CORE_DOCK in task:
            level = max(level, tables[DOCK][task[CORE_DOCK]][DOCK_LEVEL])
        ocean = seas[sea[SEA_OCEAN]]
        rows.append((sea[SEA_ID], miscellaneous, level, row_id, kind, hazard, task[CORE_HINT],
                     sea[SEA_NAME], ocean[SEA_NAME]))
    rows.sort(key=lambda r: r[:4])

    lines = [f'\t\tnew Task({quote(hint)}, "{kind}", {level}, {quote(sea)}, {quote(ocean)}, '
             f'{str(misc).lower()}, {quote(hazard) if hazard else "null"}, '
             f'VarbitID.SAILING_CHARTING_{names[row_id]}_COMPLETE)'
             for _, misc, level, row_id, kind, hazard, hint, sea, ocean in rows]
    with open(TABLE, encoding='utf-8') as f:
        src = f.read()
    head, rest = src.split(START, 1)
    with open(TABLE, 'w', encoding='utf-8') as f:
        f.write(head + START + ',\n'.join(lines) + rest[rest.index(END):])

    print(dict(Counter(r[4] for r in rows)))
    print(dict(Counter('Miscellaneous' if r[1] else r[8] for r in rows)))
    print('total', len(rows))


if __name__ == '__main__':
    main()
