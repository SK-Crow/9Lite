#!/usr/bin/env python3
"""Read a model out of a Jagex main_file_cache (dat2/idx) store.

Usage: rip_model.py <cache dir> <index> <archive id> <output file> [file id]

The format is the one RuneLite's cache module uses: 520-byte sectors in
main_file_cache.dat2 with an 8-byte header (archive, part, next sector, index)
for archives below 65536, and 6-byte entries in main_file_cache.idxN (24-bit
length, 24-bit first sector). Container compression: 0 none, 1 bzip2, 2 gzip.
"""
import bz2
import gzip
import struct
import sys

SECTOR = 520
DATA_PER_SECTOR = 512


def read_sector(dat, sector):
    dat.seek(SECTOR * sector)
    return dat.read(SECTOR)


def read_archive(dat, first_sector, length):
    data = bytearray()
    sector = first_sector
    part = 0
    while len(data) < length:
        block = read_sector(dat, sector)
        if len(block) != SECTOR:
            raise SystemExit("short sector %d" % sector)
        archive = (block[0] << 8) | block[1]
        current_part = (block[2] << 8) | block[3]
        next_sector = (block[4] << 16) | (block[5] << 8) | block[6]
        if current_part != part:
            raise SystemExit("part %d != %d (archive %d)" % (current_part, part, archive))
        chunk = block[8:8 + DATA_PER_SECTOR]
        data += chunk[:length - len(data)]
        part += 1
        if len(data) < length:
            if next_sector == 0:
                raise SystemExit("chain ended early")
            sector = next_sector
    return bytes(data)


def decompress(container):
    """Decompress a container. Current caches put the uncompressed length
    between the 5-byte header and the stream, so find the stream's magic."""
    kind = container[0]
    header = container[:16]
    if kind == 0:
        size = struct.unpack(">I", container[1:5])[0]
        return container[5:5 + size]
    magic = b"BZh" if kind == 1 else b"\x1f\x8b\x08"
    start = header.find(magic)
    if start < 0:
        raise SystemExit("no compressed stream in container")
    stream = container[start:]
    if kind == 1:
        return bz2.decompress(stream)
    if kind == 2:
        return gzip.decompress(stream)
    raise SystemExit("unknown container compression %d" % kind)


def main():
    if len(sys.argv) < 5:
        raise SystemExit(__doc__)
    folder, index, archive, output = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
    with open(folder + "/main_file_cache.idx%d" % index, "rb") as idx:
        idx.seek(archive * 6)
        entry = idx.read(6)
    if len(entry) != 6:
        raise SystemExit("archive %d not in index %d" % (archive, index))
    length = (entry[0] << 16) | (entry[1] << 8) | entry[2]
    sector = (entry[3] << 16) | (entry[4] << 8) | entry[5]
    if length <= 0 or sector <= 0:
        raise SystemExit("archive %d has no data" % archive)
    with open(folder + "/main_file_cache.dat2", "rb") as dat:
        container = read_archive(dat, sector, length)
    payload = decompress(container)
    with open(output, "wb") as out:
        out.write(payload)
    head = " ".join("%02x" % b for b in payload[:12])
    tail = " ".join("%02x" % b for b in payload[-4:])
    print("%s: %d bytes (container %d, sector %d)\n  head %s\n  tail %s"
          % (output, len(payload), kind_name(container), sector, head, tail))


def kind_name(container):
    return {0: "none", 1: "bzip2", 2: "gzip"}.get(container[0], "?")


main()
