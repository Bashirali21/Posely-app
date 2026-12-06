#!/usr/bin/env python3
"""
Review board for the For you images. Run: python3 review/review_server.py  then open http://localhost:8765
 ✓ = keep: the order you tick is the order in the feed (1st tick = first image)
 ↻ = change: the image gets regenerated with a different model and scene
 🗑 = remove: gone from the feed completely, nothing regenerated
Decisions are saved at once to review/decisions.json.
"""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
THUMBS = HERE.parents[0].parent / "template_thumbs" / "trending"
DECISIONS = HERE / "decisions.json"

PAGE = r"""<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1">
<title>For you review</title>
<style>
body{margin:0;font:14px system-ui;background:#111;color:#eee}
header{position:sticky;top:0;z-index:5;background:#000e;backdrop-filter:blur(6px);padding:10px 16px;display:flex;gap:14px;align-items:center;flex-wrap:wrap}
header b{font-size:16px} button.f{background:#222;color:#eee;border:1px solid #444;border-radius:16px;padding:5px 12px;cursor:pointer}
button.f.on{background:#eee;color:#000}
#grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(210px,1fr));gap:10px;padding:12px}
.c{position:relative;background:#222;border-radius:8px;overflow:hidden;border:3px solid transparent}
.c img{display:block;width:100%;aspect-ratio:3/4;object-fit:cover}
.c.ok{border-color:#2ecc71}.c.no{border-color:#f0a020;opacity:.75}.c.rm{border-color:#e74c3c;opacity:.35}
.bar{display:flex}.bar button{flex:1;border:0;padding:11px;font-size:20px;cursor:pointer;color:#fff}
.y{background:#1e8e4e}.n{background:#b7791f}.r{background:#b33a2e}
.badge{position:absolute;top:6px;left:6px;background:#2ecc71;color:#000;font-weight:700;border-radius:14px;padding:2px 9px;font-size:15px}
.nt{width:100%;box-sizing:border-box;border:0;border-top:1px solid #444;background:#1a1a1a;color:#fff;padding:7px 8px;font:13px system-ui;resize:none;display:block}
.cap{position:absolute;bottom:84px;left:0;right:0;background:#000a;padding:3px 6px;font-size:11px}
</style>
<header><b>For you review</b><span id=stat></span>
<button class=f data-f=all>All</button><button class=f data-f=todo>Not decided</button><button class=f data-f=ok>Ticked</button><button class=f data-f=no>Change</button><button class=f data-f=rm>Removed</button>
<button class=f id=ordered>Sort by tick order</button></header>
<div id=grid></div>
<script>
let items=[],dec={ok:[],no:[],rm:[],notes:{}},filter='all',byTick=false;
const $=s=>document.querySelector(s);
async function load(){items=await (await fetch('/api/items')).json();dec=Object.assign({ok:[],no:[],rm:[],notes:{}},await (await fetch('/api/decisions')).json());draw()}
async function save(){await fetch('/api/decisions',{method:'POST',body:JSON.stringify(dec)});draw()}
function note(id,v){v=v.trim();if(v)dec.notes[id]=v;else delete dec.notes[id];fetch('/api/decisions',{method:'POST',body:JSON.stringify(dec)})}
function clr(id){dec.ok=dec.ok.filter(x=>x!=id);dec.no=dec.no.filter(x=>x!=id);dec.rm=dec.rm.filter(x=>x!=id)}
function tick(id){dec.no=dec.no.filter(x=>x!=id);dec.rm=dec.rm.filter(x=>x!=id);dec.ok=dec.ok.includes(id)?dec.ok.filter(x=>x!=id):[...dec.ok,id];save()}
function cross(id){const was=dec.no.includes(id);clr(id);if(!was)dec.no.push(id);save()}
function remove(id){const was=dec.rm.includes(id);clr(id);if(!was)dec.rm.push(id);save()}
function draw(){
 const st=id=>dec.ok.includes(id)?'ok':dec.no.includes(id)?'no':dec.rm.includes(id)?'rm':'todo';
 let list=items.filter(i=>filter=='all'||st(i.id)==filter);
 if(byTick)list=[...list].sort((a,b)=>dec.ok.indexOf(a.id)-dec.ok.indexOf(b.id)).filter(i=>st(i.id)=='ok');
 $('#stat').textContent=`ticked ${dec.ok.length} · change ${dec.no.length} · removed ${dec.rm.length} · left ${items.length-dec.ok.length-dec.no.length-dec.rm.length} of ${items.length}`;
 document.querySelectorAll('button.f[data-f]').forEach(b=>b.classList.toggle('on',b.dataset.f==filter));
 $('#ordered').classList.toggle('on',byTick);
 $('#grid').innerHTML=list.map(i=>{const s=st(i.id);return `<div class="c ${s=='todo'?'':s}"><img loading=lazy src="/img/${i.id}.jpg">
 ${s=='ok'?`<span class=badge>${dec.ok.indexOf(i.id)+1}</span>`:''}<div class=cap>${i.style} · ${i.gender=='w'?'woman':'man'}</div>
 <textarea class=nt rows=2 placeholder="what to change (comment)…" onchange="note('${i.id}',this.value)">${(dec.notes[i.id]||'').replace(/&/g,'&amp;').replace(/</g,'&lt;')}</textarea>
 <div class=bar><button class=y onclick="tick('${i.id}')">✓</button><button class=n onclick="cross('${i.id}')" title="change: regenerate with another model and scene">↻</button><button class=r onclick="remove('${i.id}')" title="remove completely">🗑</button></div></div>`}).join('')}
document.querySelectorAll('button.f[data-f]').forEach(b=>b.onclick=()=>{filter=b.dataset.f;byTick=false;draw()});
$('#ordered').onclick=()=>{byTick=!byTick;draw()};
load();
</script>"""


class H(BaseHTTPRequestHandler):
    def log_message(self, *a):
        pass

    def send(self, code, body, kind="application/json"):
        data = body if isinstance(body, bytes) else body.encode()
        self.send_response(code)
        self.send_header("Content-Type", kind)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_GET(self):
        if self.path == "/":
            return self.send(200, PAGE, "text/html; charset=utf-8")
        if self.path == "/api/items":
            items = json.loads((ROOT / "remote_config" / "for_you.json").read_text())["items"]
            return self.send(200, json.dumps([{"id": i["id"], "style": i["style"], "gender": i["gender"]} for i in items]))
        if self.path == "/api/decisions":
            return self.send(200, DECISIONS.read_text() if DECISIONS.exists() else '{"ok":[],"no":[],"rm":[],"notes":{}}')
        if self.path.startswith("/img/"):
            f = THUMBS / Path(self.path[5:]).name
            if f.exists():
                return self.send(200, f.read_bytes(), "image/jpeg")
        self.send(404, "not found", "text/plain")

    def do_POST(self):
        if self.path == "/api/decisions":
            body = self.rfile.read(int(self.headers.get("Content-Length", 0)))
            DECISIONS.write_text(json.dumps(json.loads(body), indent=1, ensure_ascii=False))
            return self.send(200, "{}")
        self.send(404, "not found", "text/plain")


if __name__ == "__main__":
    print("Review board: http://localhost:8765")
    HTTPServer(("127.0.0.1", 8765), H).serve_forever()
