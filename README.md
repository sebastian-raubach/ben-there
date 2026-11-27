# Self-hosted driving distances to the Scottish hills (OSRM)

Run a local [OSRM](https://github.com/Project-OSRM/osrm-backend) routing server on OpenStreetMap data, then ask it for the drive time and distance from any starting point to every hill in `scottish_hills.json` / `scottish_hills.sql`.

> Status of this guide: the commands follow the OSRM README and HTTP API docs. Anything marked **(untested)** has not been run and should be checked on a small extract first.

## Contents

1. [Requirements](#requirements)
2. [Download the map data](#1-download-the-map-data)
3. [Choose a routing profile](#2-choose-a-routing-profile)
4. [Process the data](#3-process-the-data)
5. [Run the server](#4-run-the-server)
6. [Query it](#5-query-it)
7. [Move it to the Raspberry Pi](#6-move-it-to-the-raspberry-pi)
8. [Notes and limits](#notes-and-limits)
9. [Attribution](#attribution)

## Requirements

- Docker. On Mac/Windows, raise Docker Desktop's memory limit (Settings > Resources) before building a large region.
- A bash shell (Linux, macOS, or WSL on Windows).
- `curl`.
- Disk space: the Scotland extract is ~330 MB and its processed files ~620 MB. Great Britain is several times larger.

Work from an empty folder; every command below assumes you are in it and uses `${PWD}` to mount it into the container as `/data`.

## 1. Download the map data

OpenStreetMap extracts are published by Geofabrik: <https://download.geofabrik.de>

| Region | File |
|---|---|
| Scotland | `https://download.geofabrik.de/europe/great-britain/scotland-latest.osm.pbf` |
| Great Britain | `https://download.geofabrik.de/europe/great-britain-latest.osm.pbf` |

Check these URLs on the Geofabrik site if a download fails; they may have moved.

```bash
curl -L -O https://download.geofabrik.de/europe/great-britain/scotland-latest.osm.pbf
```

Pick the region by where your **starting points** will be. All the hills are in Scotland, but a start point in England needs the English roads, so use Great Britain for that. A start point outside the extract fails with `NoSegment`.

Tip: start with Scotland to check the whole process, memory use and timings, then repeat with Great Britain if you need it.

In the commands below, replace `scotland-latest` with your file name (without `.osm.pbf`).

## 2. Choose a routing profile

The profile decides which roads cars may use. It is read only during extraction, so changing it means re-extracting.

### Option A: default car profile

Nothing to do. The Docker image already contains it at `/opt/car.lua`.

### Option B: car profile without unpaved roads (untested)

Copy the default profile out of the image:

```bash
mkdir -p profiles
docker run --rm -v "${PWD}/profiles:/out" ghcr.io/project-osrm/osrm-backend sh -c "cp -r /opt/car.lua /opt/lib /out/"
cp profiles/car.lua profiles/car_paved.lua
grep -n "process_way\|surface\|tracktype\|smoothness" profiles/car_paved.lua
```

Keep `car_paved.lua` next to the `lib` folder. In `car_paved.lua`, directly below the line beginning `function process_way(`, add:

```lua
  local hw = way:get_value_by_key('highway')
  local surf = way:get_value_by_key('surface')
  local unpaved = { unpaved=true, gravel=true, fine_gravel=true, dirt=true, ground=true,
                    earth=true, mud=true, sand=true, grass=true, compacted=true }
  if hw == 'track' or (surf and unpaved[surf]) then
    return
  end
```

Returning nothing from `process_way` tells OSRM to skip that road. If extraction fails with a Lua error, the message gives a line number to fix.

Caveats:

- Many rural tracks have no `surface` tag, so a surface rule alone misses them; excluding `highway=track` and `access=private` / `access=no` catches more.
- Excluding every unpaved road can push a hill's snapped point far from its summit (some trailhead car parks sit on gravel). Watch the snap distance (see [Query it](#5-query-it)).
- Docs say profiles can also declare "excludable" classes, which lets each request choose `exclude=...` instead of needing a separate build. Not tried here.

## 3. Process the data

Run these three steps in order (this is the **MLD** pipeline). Extraction is the slow, memory-hungry one.

```bash
# default profile
docker run -t -v "${PWD}:/data" ghcr.io/project-osrm/osrm-backend \
  osrm-extract -p /opt/car.lua /data/scotland-latest.osm.pbf

# OR the no-unpaved profile from option B
docker run -t -v "${PWD}:/data" ghcr.io/project-osrm/osrm-backend \
  osrm-extract -p /data/profiles/car_paved.lua /data/scotland-latest.osm.pbf

docker run -t -v "${PWD}:/data" ghcr.io/project-osrm/osrm-backend osrm-partition /data/scotland-latest.osrm
docker run -t -v "${PWD}:/data" ghcr.io/project-osrm/osrm-backend osrm-customize /data/scotland-latest.osrm
```

To keep two variants side by side (for example default vs no-unpaved), copy the `.osm.pbf` to a second name first (`cp scotland-latest.osm.pbf scotland-paved.osm.pbf`) and process that copy, so the output files do not overwrite each other.

OSRM also has a second algorithm, **CH**, which uses `osrm-extract` then `osrm-contract` and is served with `--algorithm ch`. It is an alternative to partition and customize, not an extra step. It does not shrink the MLD files. Use one or the other.

Output: a set of `<name>.osrm.*` files (about 620 MB for Scotland, roughly 1.9x the size of the `.pbf`). The `.pbf` itself is only an input and is not needed to run the server.

## 4. Run the server

```bash
docker run -t -i -p 5000:5000 -v "${PWD}:/data" ghcr.io/project-osrm/osrm-backend \
  osrm-routed --algorithm mld /data/scotland-latest.osrm
```

To run a second variant at the same time, map a different host port (for example `-p 5001:5000`).

Because you will ask for all ~1,355 coordinates in one request (your start plus every hill), raise the table size limit. I believe the option is `--max-table-size` on `osrm-routed`; confirm with `osrm-routed --help` and set it above 1,355. Without it you get a `TooBig` error.

Memory: serving needs roughly the size of the loaded `.osrm.*` files (about 0.5-0.6 GB for Scotland; not measured, so check with `docker stats`). I believe `--mmap` lets the OS page data from disk instead of loading everything; confirm with `--help`.

## Notes and limits

- **Road snapping.** Each hill is snapped to the nearest road, which can be far away or an unhelpful road (estate track, wrong side of a loch). For ranking it is good enough; keep the snap-distance column and add manual start-point overrides for a few hills if needed (`start_latitude` / `start_longitude` columns in the SQL schema).
- **When to rebuild.** Only when you want fresher map data (every few months is plenty), change the profile, change region, or upgrade OSRM to a version with a different data format.
- **Speed.** Rebuilding is the only expensive part. Queries are cheap.

## Attribution

- Map data and routes: (c) OpenStreetMap contributors, ODbL. Keep this attribution if you share results. <https://www.openstreetmap.org/copyright>
- Hill data: Database of British and Irish Hills v18.6, CC BY 4.0. <http://www.hills-database.co.uk>
- Walkhighlands links point to <https://www.walkhighlands.co.uk>.