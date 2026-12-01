#!/usr/bin/env python3
"""Generate the shell's bundled item price table.

The client must never phone home, so prices come from data that is already on
this machine. Only one such source exists: the 2009scape server's Grand Exchange
database, which records what the local economy actually trades each item for.

    tools/gen_prices.py                       # ../2009scape-master/... default
    tools/gen_prices.py --db path/to.db --out path/to/prices.json

The table is read by net.runelite.client.item.ItemPrices at startup. Without it
the client falls back to each item's high-alchemy value (60% of its shop value,
the same rule 2009scape applies), so nothing breaks if it is absent.

The numbers are one server's economy snapshot, not RuneLite's prices, and they
are not committed by default: the 2009scape tree is AGPL-3.0 and its data is
that project's. Regenerate whenever you want fresh values.
"""

import argparse
import datetime
import json
import os
import sqlite3
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
DEFAULT_DB = os.path.join(HERE, "..", "..", "2009scape-master", "Server", "data", "eco", "grandexchange.db")
DEFAULT_OUT = os.path.join(HERE, "..", "shell", "src", "main", "resources", "net", "runelite", "client", "item",
                           "prices.json")


def read_prices(path):
    con = sqlite3.connect("file:" + path + "?mode=ro", uri=True)
    try:
        return {int(item_id): int(value) for item_id, value in con.execute("SELECT item_id, value FROM price_index")}
    finally:
        con.close()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--db", default=DEFAULT_DB, help="2009scape grandexchange.db")
    parser.add_argument("--out", default=DEFAULT_OUT, help="where to write the JSON table")
    args = parser.parse_args()

    if not os.path.isfile(args.db):
        sys.exit("no such database: " + args.db)

    prices = read_prices(args.db)
    if not prices:
        sys.exit("no prices in " + args.db)

    table = {
        "source": os.path.basename(args.db),
        "generated": datetime.date.today().isoformat(),
        "prices": {str(item_id): price for item_id, price in sorted(prices.items())},
    }
    os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
    with open(args.out, "w", encoding="utf-8") as out:
        json.dump(table, out, separators=(",", ":"))
        out.write("\n")

    print("wrote %d prices to %s" % (len(prices), args.out))


if __name__ == "__main__":
    main()
