# PitWall

A Formula 1 2026 season tracker — standings, race results, qualifying and the
championship points fight — in Java 21 with zero shipped dependencies, plus a
live dashboard. Data comes from the free, keyless
[Jolpica Ergast F1 API](https://api.jolpi.ca/ergast/f1) (the Ergast archive).

**Live demo:** https://judd69.github.io/pitwall/
**Repository:** https://github.com/judd69/pitwall

## The problem

The 2026 F1 season is complete — 23 races, a new world champion — but following
it after the fact means digging through the Ergast archive's raw JSON by hand.
PitWall turns that archive into clean standings tables, race reports and a
points-progression chart, in the terminal and in the browser.

## What it does

- **Driver & constructor standings** for 2026, with position change vs the
  previous round (▲/▼/–/NEW).
- **Calendar** — all 23 races, dates, circuits and places.
- **Race results & qualifying** for any round (default: the last round, Abu Dhabi).
- **Next race** — honest about the fact that the 2027 calendar has not been
  published yet; it says so instead of inventing a date.
- **Driver season view** — every Grand Prix result for a driver, with sprint
  points folded in and a running cumulative total.
- **Points-progression chart** — ASCII sparklines in the CLI, an SVG chart on
  the dashboard, for the top five drivers.
- **Dashboard** (`docs/index.html`) — champion hero, standings with tabs and
  clickable driver rows, last-race panel with a round selector and a
  qualifying-vs-race table, SVG title-fight chart, 23-race calendar strip,
  shareable `?round=` URLs, 60-minute auto-refresh.
- **Machine-readable output** — every command accepts `--json`.
- **Offline replay** — `--from-file <dir>` replays saved API snapshots
  (see `examples/`), so the CLI works with no network at all.

## The 2026 season, in brief

Andrea Kimi Antonelli (Mercedes) won the drivers' championship with **442
points and 10 wins**. Max Verstappen (Red Bull) finished second on 341,
George Russell (Mercedes) third on 294. Mercedes won the constructors' title
with 736 points and 13 wins, ahead of Ferrari (545) and Red Bull (485).
The final round, the Abu Dhabi Grand Prix on 6 December 2026, was won by
Verstappen from fourth on the grid; Isack Hadjar took pole (1:23.956).

## How to run it

Requires Java 21+. Build, test and package:

```sh
./build.sh
```

Run the CLI (live data):

```sh
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar standings
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar results
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar driver ANT
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar chart
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar --serve 8080
```

Replay the saved snapshots instead of the network:

```sh
java -Djava.net.preferIPv6Addresses=true -jar build/pitwall.jar --from-file examples standings
```

## Commands

```
pitwall                              2026 standings summary (drivers + constructors)
pitwall standings [--drivers|--constructors]
pitwall calendar                     all 23 races
pitwall results [--round N]          race results (default: last round, 23)
pitwall qualifying [--round N]       qualifying results (default: last round, 23)
pitwall next                         next race — 2027 calendar not yet published
pitwall driver <code>                season results (code or driverId, e.g. ANT, VER)
pitwall chart                        top-5 championship points progression, rounds 1–23
pitwall --json <command>             machine-readable JSON output
pitwall --from-file <dir> <command>  replay saved snapshots instead of the network
pitwall --serve [port]               serve the dashboard on localhost (default 8080)
pitwall --help | --version
```

Exit codes: 0 ok, 1 data/API error, 2 usage error.

## Example output

All output below is the exact output of the CLI run against the saved
snapshots in `examples/` (verbatim Jolpica API responses, 9 December 2026).

`pitwall --from-file examples standings` (change column vs round 12, the
latest earlier-round snapshot in `examples/`):

```
Formula 1 — 2026 Driver Standings (after round 23)
POS  CODE DRIVER                   TEAM                PTS WINS Δ R12
1    ANT  Andrea Kimi Antonelli    Mercedes            442   10     –
2    VER  Max Verstappen           Red Bull            341    5    ▲4
3    RUS  George Russell           Mercedes            294    3    ▼1
4    NOR  Lando Norris             McLaren             284    3     –
5    HAM  Lewis Hamilton           Ferrari             283    1    ▼2
6    LEC  Charles Leclerc          Ferrari             262    1    ▼1
7    PIA  Oscar Piastri            McLaren             200    0     –
8    HAD  Isack Hadjar             Red Bull            130    0     –
9    LAW  Liam Lawson              RB F1 Team           91    0     –
10   GAS  Pierre Gasly             Alpine F1 Team       54    0     –
11   LIN  Arvid Lindblad           RB F1 Team           38    0     –
12   COL  Franco Colapinto         Alpine F1 Team       35    0     –
13   BEA  Oliver Bearman           Haas F1 Team         24    0     –
14   BOR  Gabriel Bortoleto        Audi                 15    0     –
15   HUL  Nico Hülkenberg          Audi                 14    0     –
16   SAI  Carlos Sainz             Williams             11    0     –
17   OCO  Esteban Ocon             Haas F1 Team          7    0    ▲1
18   ALO  Fernando Alonso          Aston Martin          7    0    ▲1
19   ALB  Alexander Albon          Williams              5    0    ▼2
20   TSU  Yuki Tsunoda             RB F1 Team            1    0     –
21   HIR  Ryo Hirakawa             Haas F1 Team          1    0   NEW
22   STR  Lance Stroll             Aston Martin          0    0    ▼1
23   BOT  Valtteri Bottas          Cadillac F1 Team      0    0    ▼1
24   PER  Sergio Pérez             Cadillac F1 Team      0    0    ▼1
25   CAM  Rafael Camara            Haas F1 Team          0    0   NEW
```

`pitwall --from-file examples standings --constructors`:

```
Formula 1 — 2026 Constructor Standings (after round 23)
POS  TEAM               NATIONALITY     PTS WINS
1    Mercedes           German          736   13
2    Ferrari            Italian         545    2
3    Red Bull           Austrian        485    5
4    McLaren            British         484    3
5    RB F1 Team         Italian         116    0
6    Alpine F1 Team     French           89    0
7    Haas F1 Team       American         32    0
8    Audi               German           29    0
9    Williams           British          16    0
10   Aston Martin       British           7    0
11   Cadillac F1 Team   American          0    0
```

`pitwall --from-file examples results` (round 23, Abu Dhabi):

```
Round 23 — Abu Dhabi Grand Prix (2026-12-06)
POS  CODE DRIVER                   TEAM           PTS GRID STATUS             TIME
1    VER  Max Verstappen           Red Bull        25    4 Finished     1:27:36.635
2    PIA  Oscar Piastri            McLaren         18    5 Finished         +1.672
3    ANT  Andrea Kimi Antonelli    Mercedes        15    2 Finished         +2.315
4    RUS  George Russell           Mercedes        12    3 Finished         +9.533
5    NOR  Lando Norris             McLaren         10    7 Finished        +13.790
6    HAM  Lewis Hamilton           Ferrari          8    6 Finished        +15.802
7    LEC  Charles Leclerc          Ferrari          6    8 Finished        +17.050
8    HAD  Isack Hadjar             Red Bull         4    1 Finished        +23.772
9    GAS  Pierre Gasly             Alpine F1 Team     2   11 Finished      +1:14.443
10   BEA  Oliver Bearman           Haas F1 Team     1   14 Finished      +1:23.174
11   COL  Franco Colapinto         Alpine F1 Team     0   13 Finished      +1:25.366
12   HUL  Nico Hülkenberg          Audi             0   12 Finished      +1:26.310
13   LAW  Liam Lawson              RB F1 Team       0   10 Finished      +1:26.852
14   SAI  Carlos Sainz             Williams         0   15 Lapped          +25.512
15   CAM  Rafael Camara            Haas F1 Team     0   18 Lapped          +27.573
16   ALO  Fernando Alonso          Aston Martin     0   19 Lapped          +28.556
17   ALB  Alexander Albon          Williams         0   17 Lapped          +29.295
18   STR  Lance Stroll             Aston Martin     0   20 Lapped          +47.508
19   PER  Sergio Pérez             Cadillac F1 Team     0   22 Lapped          +11.733
R    BOR  Gabriel Bortoleto        Audi             0   16 Retired               —
R    BOT  Valtteri Bottas          Cadillac F1 Team     0   21 Retired               —
R    LIN  Arvid Lindblad           RB F1 Team       0    9 Retired               —
Fastest lap: VER 1:27.335
```

`pitwall --from-file examples chart`:

```
Championship points progression — top 5 drivers, 2026 (rounds 1–23, incl. sprint points)
ANT 442   ▁▁▂▂▃▃▃▃▄▄▄▅▅▅▆▆▇▇▇▇██  442
VER 341      ▁▁▁▁▁▂▂▂▂▃▃▃▄▄▅▅▆▆▆  341
RUS 294   ▁▁▁▂▂▂▂▃▃▃▃▄▄▄▄▄▄▅▅▅▅▅  294
NOR 284     ▁▁▁▁▁▂▂▂▃▃▃▃▃▄▄▄▄▅▅▅  284
HAM 283   ▁▁▁▁▂▂▂▃▃▃▃▃▃▄▄▄▄▅▅▅▅▅  283
         ····|····|····|····|···
         rounds 1-23 (tick every 5 rounds)
```

`pitwall --from-file examples next`:

```
2026 season complete — the 2027 calendar has not been published yet.
No next race is scheduled. Check back once the FIA publishes the 2027 calendar.
```

`pitwall --from-file examples driver ANT` (first rounds shown):

```
Andrea Kimi Antonelli (ANT) — Mercedes — 2026 season
Championship: P1, 442 points, 10 wins
RND  GRAND PRIX                       POS      PTS STATUS        CUM
1    Australian Grand Prix            2         18 Finished       18
2    Chinese Grand Prix               1         25 Finished       47 (incl. 4 sprint)
3    Japanese Grand Prix              1         25 Finished       72
4    Miami Grand Prix                 1         25 Finished      100 (incl. 3 sprint)
5    Canadian Grand Prix              1         25 Finished      131 (incl. 6 sprint)
6    Monaco Grand Prix                1         25 Finished      156
...
23   Abu Dhabi Grand Prix             3         15 Finished      442
```

## API & honest labelling

- Source: Jolpica Ergast F1 API (`https://api.jolpi.ca/ergast/f1`), free and
  keyless. The dashboard calls it directly from the browser (CORS `*`).
- **Sprint points matter.** A driver's 23 Grand Prix results alone do not add
  up to their championship total — Antonelli scored 411 race points plus 31
  sprint points = 442. PitWall merges each driver's sprint results into the
  progression chart and the driver season view, and says so in the output.
  The per-round standings endpoints (cumulative points) are the cross-check:
  Antonelli stood on 242 points after round 12, which the merged progression
  reproduces exactly.
- **No invented dates.** `next.json` currently returns the 2027 season with an
  empty race list, so `pitwall next` and the dashboard banner say the 2027
  calendar has not been published yet. If the API is unreachable, the CLI
  exits 1 with a clear message and the dashboard says so — neither shows
  sample standings.
- **Source quirks are shown faithfully.** Round 16 is named "Bahrain Grand
  Prix in Malaysia" in the API (Kuala Lumpur); PitWall displays that name
  rather than "correcting" it. Round-1 standings list Lance Stroll with no
  numeric position (positionText "-"); the parser falls back to list order.
- "Live" means the latest completed session from the API. Nothing here is a
  live timing feed.

## Project layout

```
src/pitwall/
  Main.java            CLI (commands, flags, exit codes)
  F1Client.java        proxy-aware HttpClient for the Jolpica API
  F1Data.java          model records + parsers for every endpoint used
  Json.java            hand-rolled minimal JSON parser (zero dependencies)
  PointsProgression.java  cumulative points per round + ASCII sparklines
  Report.java          human-readable tables + JSON output
  Serve.java           built-in HttpServer serving docs/
  SnapshotStore.java   offline replay from saved API snapshots
  DataSource.java      live/snapshot data-source interface
test/pitwall/         JUnit 5 tests (61) against the real snapshots
docs/index.html        self-contained dashboard (inline CSS + JS, no CDN)
examples/              saved Jolpica API responses used by --from-file and tests
build.sh               compile, test, package build/pitwall.jar
```

## Tests

```sh
./build.sh   # runs the full JUnit 5 suite (61 tests) before packaging
```

Tests parse the real saved snapshots and assert the verified figures:
Antonelli 442 points / 10 wins, Verstappen 341, Mercedes 736 / 13 wins,
23 races, Abu Dhabi winner Verstappen 1:27:36.635 with fastest lap 1:27.335,
Hadjar on pole 1:23.956, and the merged race+sprint progression ending at
exactly the standings totals for all five top drivers.

## License

MIT — see [LICENSE](LICENSE).
