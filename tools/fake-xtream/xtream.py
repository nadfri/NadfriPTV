"""Fake Xtream server with invented data, for measuring the app on the emulator (docs/PLAN.md).
Channels come in quality variants (4 per channel) and xmltv.php serves a gzip guide over 3 days.
Streams (/live/, /movie/, /series/) serve the test videos made by make_media.sh, with Range support.

Usage: python3 -I xtream.py <channels> <movies> <series>   (e.g. 10000 25000 15000). Test values only."""
import gzip, json, os, re, sys, time
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs

LIVE, MOVIES, SERIES, CATS = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3]), 40
Q = ["SD", "HD", "FHD", "4K"]

def cats(prefix):
    return [{"category_id": str(i), "category_name": f"{prefix} {i}", "parent_id": 0} for i in range(CATS)]

def live():
    # Four quality variants per channel, each in its own provider category (« Live 3 HD », « Live 3 FHD »…).
    return [{"num": i, "name": f"Chaîne {i // 4} {Q[i % 4]}", "stream_type": "live", "stream_id": i,
             "stream_icon": f"http://img.example.test/{i // 4}.png", "epg_channel_id": f"ch{i // 4}.fr",
             "added": "1700000000", "category_id": str((i // 4) % (CATS // 4) * 4 + i % 4), "tv_archive": 0}
            for i in range(LIVE)]

def live_cats():
    return [{"category_id": str(i), "category_name": f"Thème {i // 4} {Q[i % 4]}", "parent_id": 0} for i in range(CATS)]

TITLES = ["Le Journal", "Grand Format", "Le Magazine", "Film du soir", "Documentaire", "Sport en direct", "La Météo",
          "Débat", "Série inédite", "Jeunesse"]

def guide():
    # Starts 15 h early: the emulator clock may lag behind the Mac by several hours.
    start = int(time.time()) // 1800 * 1800 - 15 * 3600
    end = start + 3 * 86400
    out = ['<?xml version="1.0" encoding="UTF-8"?>\n<tv>']
    for c in range(LIVE // 4):
        t, k = start, c
        while t < end:
            length = (30, 45, 60, 90, 120)[k % 5] * 60
            fmt = lambda x: time.strftime("%Y%m%d%H%M%S +0000", time.gmtime(x))
            out.append(f'<programme start="{fmt(t)}" stop="{fmt(t + length)}" channel="ch{c}.fr">'
                       f'<title>{TITLES[k % len(TITLES)]} {k % 7 + 1}</title><desc>Programme inventé numéro {k}.</desc></programme>')
            t += length
            k += 1
    out.append("</tv>")
    return gzip.compress("\n".join(out).encode())

def movies():
    return [{"num": i, "name": f"Film n°{i} (20{i % 25:02d})", "stream_id": i, "stream_icon": f"http://img.example.test/m{i}.jpg",
             "rating": f"{i % 10}.5", "added": str(1700000000 + i), "category_id": str(i % CATS),
             "container_extension": "mkv"} for i in range(MOVIES)]

def series():
    return [{"num": i, "name": f"Série {i}", "series_id": i, "cover": f"http://img.example.test/s{i}.jpg",
             "rating": "7", "last_modified": str(1700000000 + i), "category_id": str(i % CATS)} for i in range(SERIES)]

BODIES = {
    None: {"user_info": {"username": "demo", "password": "demo", "auth": 1, "status": "Active", "exp_date": "1924988400",
                         "max_connections": "2"}, "server_info": {"url": "example.test", "timezone": "Europe/Paris"}},
    "get_live_categories": live_cats(), "get_vod_categories": cats("Films"), "get_series_categories": cats("Séries"),
    "get_live_streams": live(), "get_vod_streams": movies(), "get_series": series(),
}
def series_info(sid):
    # Invented episodes: three seasons, 6 to 8 episodes each.
    eps = {}
    for season in (1, 2, 3):
        eps[str(season)] = [{"id": str(sid * 100 + season * 10 + n), "episode_num": n, "title": f"Épisode {n}",
                             "container_extension": "mkv", "season": season,
                             "info": {"duration_secs": 2700 + n * 60, "plot": f"Résumé inventé {n}."}}
                            for n in range(1, 6 + season)]
    return json.dumps({"seasons": [], "info": {"name": f"Série {sid}", "plot": "Une histoire inventée pour les essais.",
                       "genre": "Drame", "cast": "Lou Arden, Malik Sorel", "director": "Ines Varga",
                       "backdrop_path": []}, "episodes": eps}, ensure_ascii=False).encode()

CACHE = {k: json.dumps(v, ensure_ascii=False).encode() for k, v in BODIES.items()}
GUIDE = guide()
sys.stderr.write(f"guide: {len(GUIDE)} bytes gzip\n")

MEDIA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "media")
STREAMS = {"live": ("live.ts", "video/mp2t"), "movie": ("movie.mp4", "video/mp4"), "series": ("movie.mp4", "video/mp4")}

class Handler(BaseHTTPRequestHandler):
    def stream(self, kind):
        name, mime = STREAMS[kind]
        path = os.path.join(MEDIA, name)
        if not os.path.exists(path):
            return self.send_error(404, "run make_media.sh first")
        size = os.path.getsize(path)
        start, end = 0, size - 1
        # Live is an endless stream, as Xtream sends it: no length and no Range.
        live = kind == "live"
        match = None if live else re.match(r"bytes=(\d*)-(\d*)", self.headers.get("Range", ""))
        if match and match.group(1):
            start = int(match.group(1))
            end = int(match.group(2)) if match.group(2) else end
        self.send_response(206 if match else 200)
        self.send_header("Content-Type", mime)
        if not live:
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Content-Length", str(end - start + 1))
        if match:
            self.send_header("Content-Range", f"bytes {start}-{end}/{size}")
        self.end_headers()
        with open(path, "rb") as f:
            f.seek(start)
            left = end - start + 1
            try:
                while left > 0:
                    chunk = f.read(min(65536, left))
                    if not chunk:
                        break
                    self.wfile.write(chunk)
                    left -= len(chunk)
            except (BrokenPipeError, ConnectionResetError):
                pass  # The player zapped away or seeked.

    def do_GET(self):
        url = urlparse(self.path)
        q = parse_qs(url.query)
        kind = url.path.split("/")[1] if url.path.count("/") >= 4 else None
        if kind in STREAMS:
            return self.stream(kind)
        if url.path == "/xmltv.php":
            self.send_response(200)
            self.send_header("Content-Type", "application/xml")
            self.send_header("Content-Length", str(len(GUIDE)))
            self.end_headers()
            self.wfile.write(GUIDE)
            return
        if url.path != "/player_api.php":
            return self.send_error(404)
        if q.get("username") != ["demo"] or q.get("password") != ["demo"]:
            body = json.dumps({"user_info": {"auth": 0}}).encode()
        elif q.get("action") == ["get_series_info"]:
            body = series_info(int(q.get("series_id", ["0"])[0]))
        else:
            body = CACHE.get(q.get("action", [None])[0], b"[]")
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, fmt, *args):
        sys.stderr.write("%s\n" % (fmt % args))

ThreadingHTTPServer(("127.0.0.1", 8085), Handler).serve_forever()
