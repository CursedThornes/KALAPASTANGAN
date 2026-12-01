import numpy as np, base64, io
from PIL import Image
out="/mnt/user-data/outputs/"
REF=open("/home/claude/ref.txt").read().split()
from collections import deque
SH=0
Ww=len(REF[0]); Hh=len(REF)+SH
sil=[[False]*Ww for _ in range(Hh)]       # body+head silhouette from your reference, shifted down for hair room
orig=[[False]*Ww for _ in range(Hh)]
# interior of reference via flood fill
oh=len(REF); oe=[[False]*Ww for _ in range(oh)]; q=deque()
for x in range(Ww):
    for y in (0,oh-1):
        if REF[y][x]=='.' and not oe[y][x]: oe[y][x]=True; q.append((x,y))
for y in range(oh):
    for x in (0,Ww-1):
        if REF[y][x]=='.' and not oe[y][x]: oe[y][x]=True; q.append((x,y))
while q:
    x,y=q.popleft()
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        nx,ny=x+dx,y+dy
        if 0<=nx<Ww and 0<=ny<oh and REF[ny][nx]=='.' and not oe[ny][nx]: oe[ny][nx]=True; q.append((nx,ny))
for y in range(oh):
    for x in range(Ww):
        if not oe[y][x]: sil[y+SH][x]=True
        if REF[y][x]=='#': orig[y+SH][x]=True
# ---- hair mask: dome + zig-zag bangs + side locks + small tuft ----
ZZ=[0,1,0,2,1,0,1,0]
bang=lambda x:14+ZZ[x%8]
hair=[[False]*Ww for _ in range(Hh)]
for y in range(0,22):
    for x in range(Ww):
        if ((x-9.5)/10)**2+((y-11)/10.6)**2<=1 and y<bang(x): hair[y][x]=True
for y in range(12,20):
    for x in list(range(0,3))+list(range(17,20)):
        if sil[y][x] and y<=19: hair[y][x]=True
for (x,y) in [(9,0),(10,0),(10,1),(9,1),(11,0),(12,1)]: hair[y][x]=True
hair=[[False]*Ww for _ in range(Hh)]
full=[[sil[y][x] or hair[y][x] for x in range(Ww)] for y in range(Hh)]
ext=[[False]*Ww for _ in range(Hh)]; q=deque()
for x in range(Ww):
    for y in (0,Hh-1):
        if not full[y][x] and not ext[y][x]: ext[y][x]=True; q.append((x,y))
for y in range(Hh):
    for x in (0,Ww-1):
        if not full[y][x] and not ext[y][x]: ext[y][x]=True; q.append((x,y))
while q:
    x,y=q.popleft()
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        nx,ny=x+dx,y+dy
        if 0<=nx<Ww and 0<=ny<Hh and not full[ny][nx] and not ext[ny][nx]: ext[ny][nx]=True; q.append((nx,ny))
def edge(x,y):
    for dx,dy in ((1,0),(-1,0),(0,1),(0,-1)):
        nx,ny=x+dx,y+dy
        if not(0<=nx<Ww and 0<=ny<Hh) or ext[ny][nx]: return True
    return False
EYES={(6,11+SH),(6,12+SH),(6,13+SH),(13,11+SH),(13,12+SH),(13,13+SH)}
BLACK=(8,8,10,255); RIM=(62,62,68,255); HAIRLINE=(40,40,46,255); STRAND=(26,26,32,255)
spr=Image.new("RGBA",(Ww,Hh),(0,0,0,0))
for y in range(Hh):
    for x in range(Ww):
        if ext[y][x]: continue
        if (x,y) in EYES: c=(214,214,214,255)
        elif edge(x,y) and (hair[y][x] or orig[y][x]): c=RIM
        elif orig[y][x] and not hair[y][x]: c=RIM            # your outline lines (chin, arms, legs)
        elif hair[y][x] and y>=bang(x)-1 and y<22 and not (x in (0,1,2,17,18,19) and y>14): c=HAIRLINE   # bangs edge
        else: c=BLACK
        spr.putpixel((x,y),c)
for x,y0,y1 in [(5,5,9),(8,3,8),(11,4,9),(14,5,9),(3,9,12),(16,9,12)]:     # hair strand marks
    for y in range(y0,y1):
        if hair[y][x] and spr.getpixel((x,y))==BLACK: spr.putpixel((x,y),STRAND)
spr.save(out+"figure_sprite_20x29.png"); spr.resize((Ww*4,Hh*4),Image.NEAREST).save(out+"figure_sprite_80x116.png")
FX,FY=80,5   # centre of hallway, far (top) end
def comp(base):
    im=base.convert("RGBA")
    sh=Image.new("RGBA",im.size,(0,0,0,0))
    for yy in range(-2,3):
        for xx in range(-7,8):
            if (xx/7)**2+(yy/2)**2<=1: sh.putpixel((FX+10+xx,FY+28+yy),(0,0,0,150))
    im=Image.alpha_composite(im,sh); im.alpha_composite(spr,(FX,FY)); return im.convert("RGB")
names=["hallway_cluttered_dark","hallway_cluttered_flicker1","hallway_cluttered_flicker2"]
frames=[Image.open(out+n+"_180x320.png") for n in names]
comps=[comp(f) for f in frames]
comps[0].save(out+"hallway_with_figure_180x320.png")
comps[0].resize((720,1280),Image.NEAREST).save(out+"hallway_with_figure_720x1280.png")
# live preview: hallway scrolls, figure stays fixed on screen
def b64(im):
    b=io.BytesIO(); im.save(b,"PNG"); return base64.b64encode(b.getvalue()).decode()
fr=",".join(f"'data:image/png;base64,{b64(i)}'" for i in frames)
sp="data:image/png;base64,"+b64(spr)
html=f"""<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>School Hallway Preview</title>
<style>:root{{--bg:#fff;--fg:#222}}@media(prefers-color-scheme:dark){{:root{{--bg:#0b0b0d;--fg:#ddd}}}}
body{{margin:0;background:var(--bg);color:var(--fg);font:14px system-ui;display:flex;flex-direction:column;align-items:center;gap:10px;padding:12px}}
canvas{{height:min(78vh,640px);aspect-ratio:9/16;image-rendering:pixelated;background:#000;border:1px solid #444}}
label{{display:flex;gap:8px;align-items:center}}</style></head><body>
<canvas id="c" width="180" height="320"></canvas>
<label>Scroll speed <input id="s" type="range" min="0" max="120" value="30"></label>
<div>The hallway scrolls endlessly; the figure stays fixed in the middle.</div>
<script>
const F=[{fr}].map(s=>{{const i=new Image();i.src=s;return i}});
const S=new Image();S.src='{sp}';
const c=document.getElementById('c'),x=c.getContext('2d');x.imageSmoothingEnabled=false;
let y=0,t=0,cur=0,next=500,last=performance.now();
function loop(n){{const dt=(n-last)/1000;last=n;y=(y+dt*document.getElementById('s').value)%320;
t+=dt*1000;if(t>next){{t=0;cur=Math.random()<.35?1+Math.floor(Math.random()*2):0;next=cur?40+Math.random()*90:300+Math.random()*1400}}
const im=F[cur];if(im.complete){{const o=Math.floor(y);x.drawImage(im,0,o-320);x.drawImage(im,0,o)}}
x.fillStyle='rgba(0,0,0,.6)';x.beginPath();x.ellipse({FX+10},{FY+28},7,2,0,0,6.283);x.fill();
if(S.complete)x.drawImage(S,{FX},{FY});
requestAnimationFrame(loop)}}
requestAnimationFrame(loop)
</script></body></html>"""
open(out+"hallway_preview.html","w").write(html)
print("ok")
