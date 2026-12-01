import numpy as np, random, base64, io
from PIL import Image, ImageDraw
W,H=180,320; CX=90; FL,FR=34,145; WL,WR=24,49
random.seed(21)
def new(): 
    i=Image.new("RGB",(W,H),(6,6,8)); return i,ImageDraw.Draw(i)
img,d=new()
def R(x0,y0,x1,y1,c): d.rectangle([x0,y0,x1,y1],fill=c)
def px(x,y,c):
    if 0<=x<W: img.putpixel((x,y%H),c)
def gp(x,y): return img.getpixel((x,y%H))
def add(c,n): return tuple(max(0,min(255,v+n)) for v in c)
BL=(104,12,14); BL2=(140,18,18); BL3=(60,6,8)
# ---------- blood helpers ----------
def splat(cx,cy,r,seed=0):
    rr=random.Random(seed)
    for _ in range(r*r*3):
        a=rr.random()*6.283; k=rr.random()**1.6*r
        x=int(cx+np.cos(a)*k); y=int(cy+np.sin(a)*k*0.9)
        px(x,y,rr.choice([BL,BL,BL2,BL3]))
    for _ in range(r):   # flung droplets
        a=rr.random()*6.283; k=r+rr.random()*r*.8
        px(int(cx+np.cos(a)*k),int(cy+np.sin(a)*k),BL)
def drip(x,y,n):
    for i in range(n): px(x,y+i,BL if i%5 else BL3); 
    px(x,y+n,BL2); px(x,y+n+1,BL)
def hand(x,y):
    R(x,y+3,x+4,y+7,BL); 
    for i,h in enumerate([2,0,0,1]): R(x+i,y+h,x+i,y+3,BL2)
    R(x-1,y+5,x-1,y+6,BL); px(x+2,y+8,BL3); px(x+2,y+9,BL3)
def smear(x0,y0,x1,y1):
    d.line([x0,y0,x1,y1],fill=BL,width=3); d.line([x0+1,y0,x1+1,y1],fill=BL3,width=1)
    for i in range(6): px(x0+random.randint(-2,2),y0+random.randint(0,y1-y0),BL2)

# ---------- FLOOR ----------
cream=(78,74,64); grey=(66,66,62)
for y in range(H):
    for x in range(FL,FR+1):
        tx,ty=(x-FL)//16,y//16
        c=add(cream if (tx+ty)%2==0 else grey,((tx*7+ty*13)%5)-2)
        lx,ly=(x-FL)%16,y%16
        if lx==0 or ly==0: c=(28,27,25)
        elif lx==1 or ly==1: c=add(c,9)
        elif lx==15 or ly==15: c=add(c,-6)
        elif random.random()<.05: c=add(c,random.choice([-4,4]))
        px(x,y,c)
for y in range(H):
    for x in (FL,FL+1,FR,FR-1): px(x,y,(70,24,22))
    px(FL+2,y,(34,12,12)); px(FR-2,y,(34,12,12))
for y in range(H):
    for x in range(CX-14,CX+14):
        if random.random()<.10: px(x,y,add(gp(x,y),-8))
for _ in range(70):
    x=random.randint(FL+4,FR-4); y=random.randint(0,H-1)
    for i in range(random.randint(2,5)): px(x+i,y,add(gp(x+i,y),-12))
for _ in range(7):
    x=random.randint(FL+8,FR-8); y=random.randint(0,H-1)
    for _ in range(random.randint(10,22)):
        px(x,y,(16,15,14)); x+=random.choice([-1,0,1,1]); y+=1
# puddles
for (cx,cy,rx,ry) in [(CX-22,80,10,5),(CX+24,238,9,4),(CX+4,20,7,3)]:
    for yy in range(-ry,ry+1):
        for xx in range(-rx,rx+1):
            if (xx/rx)**2+(yy/ry)**2<=1: px(cx+xx,cy+yy,(30,40,48))
    px(cx-3,cy-1,(90,110,124))
# scattered paper bits (lots)
def paper(x,y,w,h,c=(112,110,100)):
    for yy in range(h):
        for xx in range(w): px(x+xx,y+yy,c if (yy%2==0 or xx==0) else add(c,-16))
for _ in range(80):
    paper(random.randint(FL+4,FR-8),random.randint(0,H-5),random.randint(2,5),random.randint(2,4),random.choice([(112,110,100),(104,106,96),(150,140,90),(110,130,140)]))
# ceiling-tile chunks / plaster debris
for _ in range(14):
    x=random.randint(FL+4,FR-8); y=random.randint(0,H-4); R(x,y,x+random.randint(2,4),y+random.randint(1,3),(96,94,86))
# ---- blood on floor: drag trail from ajar door (y~178) to centre, pool, boot prints ----
pts=[(FL,208),(FL+12,214),(CX-22,226),(CX-14,238),(CX-4,250),(CX+4,262)]
for (a,b) in zip(pts,pts[1:]): smear(a[0],a[1],b[0],b[1])
splat(FL+6,208,5,3); splat(CX+4,264,6,5)
for i,(x,y) in enumerate([(CX+2,272),(CX-3,281),(CX+3,290),(CX-2,299),(CX+2,308),(CX-3,317)]):   # bloody shoe prints fading
    for yy in range(5):
        for xx in range(3):
            if random.random()<1-i*.12: px(x+xx,y+yy,BL if i<3 else BL3)
splat(CX-30,40,3,8); splat(CX+20,128,3,9)
# ---- floor props ----
def wetsign(x,y):
    R(x,y,x+7,y+10,(150,120,20)); R(x+1,y+1,x+6,y+9,(190,150,30)); R(x+3,y+3,x+4,y+6,(40,30,10)); px(x+3,y+8,(40,30,10)); R(x,y+11,x+7,y+11,(20,18,10))
def bucket(x,y):
    R(x,y+4,x+8,y+11,(24,70,110)); R(x+1,y+5,x+7,y+10,(36,96,146)); R(x+1,y+4,x+7,y+5,(10,24,40))
    for i in range(13): px(x+4+i//3,y-8+i,(110,90,60))
    R(x+10,y-10,x+13,y-6,(140,140,130))
def bag(x,y,c=(150,40,40)):
    R(x,y,x+9,y+8,add(c,-30)); R(x+1,y+1,x+8,y+7,c); R(x+2,y+5,x+7,y+7,add(c,-55)); R(x+3,y-1,x+6,y,add(c,-80)); px(x+4,y+3,(200,190,60))
def slipper(x,y,c): R(x,y,x+2,y+5,c); R(x+3,y,x+5,y+5,add(c,-14))
def chair(x,y,w=9):
    R(x,y,x+w,y+1,(40,36,30)); R(x,y,x,y+8,(40,36,30)); R(x+w,y,x+w,y+8,(40,36,30)); R(x,y+8,x+w,y+8,(40,36,30)); R(x+2,y+2,x+w-2,y+6,(58,44,28))
def notebook(x,y,c=(40,70,120)): R(x,y,x+6,y+8,c); R(x+1,y+1,x+5,y+3,(180,180,170)); R(x,y,x,y+8,add(c,-20))
def umbrella(x,y):
    for yy in range(-5,6):
        for xx in range(-7,8):
            if (xx/7)**2+(yy/5)**2<=1: px(x+xx,y+yy,(120,28,28) if (xx//3)%2==0 else (70,16,16))
    R(x,y+6,x,y+12,(30,30,30))
def lockerdoor(x,y):
    R(x,y,x+13,y+6,(52,62,70)); R(x,y,x+13,y,(20,24,28)); 
    for i in range(3): R(x+3,y+2+i*1,x+9,y+2+i*1,(20,24,28)) if i<2 else None
def lunchbox(x,y): R(x,y,x+6,y+4,(30,110,150)); R(x+1,y+1,x+5,y+1,(120,200,230)); px(x+3,y-1,(30,30,30))
def bottle(x,y): R(x,y,x+1,y+6,(80,130,150)); px(x,y-1,(190,190,190)); px(x+1,y+3,(210,230,240))
def phone(x,y): R(x,y,x+3,y+5,(12,12,16)); R(x+1,y+1,x+2,y+3,(70,110,140)); px(x+1,y+1,(150,160,170))
def shards(x,y):
    for _ in range(18): px(x+random.randint(-7,7),y+random.randint(-4,4),random.choice([(150,170,180),(110,130,140),(190,200,205)]))
def books(x,y): R(x,y,x+7,y+2,(130,60,40)); R(x+1,y+3,x+8,y+5,(40,80,60)); R(x,y+6,x+6,y+8,(70,70,120))
def pencils(x,y):
    for i in range(5): d.line([x,y+i,x+6,y+i+random.randint(-1,1)],fill=random.choice([(200,170,40),(60,60,60),(170,50,50)]))
def shoe(x,y): R(x,y,x+3,y+6,(26,26,30)); R(x,y+5,x+3,y+6,(180,180,170)); px(x+1,y+1,(60,60,70))
def tray(x,y): R(x,y,x+9,y+5,(110,110,104)); R(x+1,y+1,x+8,y+4,(80,80,76)); R(x+2,y+2,x+4,y+3,(140,110,40))
def ruler(x,y): d.line([x,y,x+9,y+2],fill=(190,170,60))
def desk(x,y):   # tipped writing desk
    R(x,y,x+12,y+8,(70,52,32)); R(x+1,y+1,x+11,y+7,(98,74,46)); R(x,y+9,x+1,y+12,(30,30,32)); R(x+11,y+9,x+12,y+12,(30,30,32))
CL=[(wetsign,(CX+16,56)),(bucket,(CX-32,208)),(bag,(CX+14,250)),(bag,(CX-34,102,(40,70,130))),
(slipper,(CX-6,118,(40,90,170))),(slipper,(CX+2,122,(40,90,170))),(slipper,(CX+22,34,(150,50,90))),
(chair,(CX-28,22)),(chair,(CX+12,136)),(chair,(CX-14,236)),(chair,(CX+24,298)),
(desk,(CX-6,66)),(desk,(CX-30,264)),(desk,(CX+10,176)),
(umbrella,(CX-16,288)),(lockerdoor,(CX-22,146)),(lunchbox,(CX+6,186)),(bottle,(CX-2,62)),(bottle,(CX+30,110)),
(phone,(CX-2,206)),(shards,(CX+26,258)),(books,(CX+6,302)),(books,(CX-24,50)),(notebook,(CX+4,292)),(notebook,(CX-8,6)),
(pencils,(CX-12,160)),(chair,(CX-46,92)),(desk,(CX+32,36)),(bag,(CX-48,196,(60,60,70))),(books,(CX+38,150)),(bottle,(CX-46,270)),(slipper,(CX+36,276,(150,50,90))),(lunchbox,(CX-40,310)),(shoe,(CX+20,222)),(shoe,(CX+26,214)),(tray,(CX-24,310)),(ruler,(CX+18,78)),(ruler,(CX-20,230))]
for f,a in CL: f(*a)

# ---------- WALL builder (TOP-DOWN PLAN VIEW, left-wall coords; hallway is to the right) ----------
DEF=[]
MX=lambda x:x
def mpx(x,y,c): px(MX(x),y,c)
def mline(x0,y0,x1,y1,c,w=1): d.line([MX(x0),y0,MX(x1),y1],fill=c,width=w)
def leaf(x0,y0,x1,y1,col,w=3):
    mline(x0+2,y0+2,x1+2,y1+2,(10,10,12),w)          # cast shadow
    mline(x0,y0,x1,y1,col,w); mline(x0,y0-1,x1,y1-1,add(col,26),1)
def defer(fn,*a): DEF.append((fn,a))
def wallbase(seed):
    R(WL,0,WR,H-1,(20,22,24)); R(WL,0,41,H-1,(48,50,50)); R(42,0,42,H-1,(88,90,86)); R(43,0,43,H-1,(12,12,14))
    rr=random.Random(seed)
    for y in range(0,H,32): R(WL,y,41,y,(34,36,38))
    for y in range(H):
        for x in range(WL,42):
            if rr.random()<.10: px(x,y,add(gp(x,y),rr.choice([-8,6])))
    for _ in range(4):
        x=rr.randint(WL+2,38); y=rr.randint(0,H-12); R(x,y,x+rr.randint(2,5),y+rr.randint(4,10),(40,44,44))
def lockers(y0,n,col,open_idx=-1):
    for i in range(n):
        y=y0+i*6
        R(42,y,49,y+5,col); R(42,y,43,y+5,add(col,-26)); R(47,y,49,y+5,add(col,36)); R(42,y+5,49,y+5,(12,14,16))
        px(45,y+1,(16,18,20)); px(45,y+3,(16,18,20)); px(48,y+2,(150,150,140))
        if i==open_idx:
            R(42,y,49,y+4,(5,5,7)); R(46,y,46,y+4,(40,44,48)); defer(leaf,49,y+1,57,y+4,(70,78,84),2)
def doorway(y0,y1):
    R(44,y0,WR,y1,(3,3,5))
    R(44,y0-1,49,y0-1,(12,12,14)); R(44,y1+1,49,y1+1,(12,12,14))
    R(46,y0,49,y1,(74,74,70)); R(46,y0,46,y1,(40,40,38))                   # threshold strip
def desks_inside(y0,y1):
    return
    for y in range(y0+3,y1-4,9):
        for x in (27,34): R(x,y,x+4,y+4,(20,20,25)); R(x,y,x+4,y,(30,30,36))
def door_closed(y0,y1,col):
    doorway(y0,y1); R(44,y0,45,y1,col); R(44,y0,44,y1,add(col,24)); R(47,(y0+y1)//2,48,(y0+y1)//2+1,(150,140,90))
def door_ajar(y0,y1,col):
    doorway(y0,y1); desks_inside(y0,y1)
    defer(leaf,46,y0,66,y0+23,col,3)       # leaf swung out into hallway
def door_boarded(y0,y1,col):
    door_closed(y0,y1,col)
    for k,y in enumerate((y0+4,y0+14,y0+24)): R(46,y,51,y+2,(100,76,46)); R(46,y,51,y,(136,104,64)); px(47,y+1,(150,150,150)); px(50,y+1,(150,150,150))
    defer(leaf,52,y1+4,64,y1+9,(90,68,42),2)                                # fallen plank
def door_stair(y0,y1):
    doorway(y0,y1)
    R(44,y0,45,y1,(120,30,26)); R(44,y0,49,y0+1,(120,30,26)); R(44,y1-1,49,y1,(120,30,26))       # red handrail
    for y in range(y0+2,y1,4): R(46,y,49,y+1,(160,130,20))                                       # hazard stripes
def door_broken(y0,y1,col):
    doorway(y0,y1); desks_inside(y0,y1);  defer(leaf,46,y0,60,y0+24,col,3)
    defer(lambda: [mpx(52+random.randint(0,14),y0+random.randint(8,30),random.choice([(150,170,180),(190,200,205),(110,130,140)])) for _ in range(26)])
def door_janitor(y0,y1):
    door_closed(y0,y1,(78,84,86))
    for i in range(3): R(44,y0+6+i*3,45,y0+6+i*3,(20,22,24))
def build(layout,seed):
    global img,d
    img,d=new(); wallbase(seed); layout(); return img
G=(54,62,68)
def windowframe(y0,y1,broken=False):
    R(41,y0,44,y1,(16,18,20)); R(42,y0+1,43,y1-1,(76,104,122)); R(44,y0,44,y1,(88,90,86))
    for y in range(y0+9,y1-2,10): R(41,y,44,y,(14,16,18))
    for y in range(y0+2,y1-1,3): px(42,y,(130,160,176))
    if broken: R(42,y0+4,43,y0+12,(4,4,6)); defer(lambda: [mpx(46+random.randint(0,8),y0+random.randint(3,14),random.choice([(150,170,180),(190,200,205)])) for _ in range(14)])
def frames(y0,y1,tilt=False):
    n=0
    for y in range(y0,y1-8,12):
        R(41,y,44,y+8,(14,14,16)); R(42,y+1,43,y+7,(96,100,102)); px(43,y+4,(176,176,164)); px(41,y+3,(70,70,66)); n+=1
    if tilt: defer(leaf,52,y1,60,y1+5,(96,100,102),3)     # one frame fallen on the floor
def room(y0,y1,seed):
    doorway(y0,y1); m=(y0+y1)//2
    R(44,y0,45,m-1,(62,68,70)); R(44,m+1,45,y1,(62,68,70)); R(44,y0,44,m-1,(92,98,100)); R(44,m+1,44,y1,(92,98,100))   # closed double doors
    R(47,m-3,48,m-2,(150,140,90)); R(47,m+2,48,m+3,(150,140,90))
def left():
    lockers(10,6,G); windowframe(54,76); frames(82,98); room(110,156,1)
    lockers(166,4,(60,66,60)); door_ajar(196,226,(62,68,70)); lockers(238,6,G,open_idx=2); windowframe(282,312,broken=True)
    splat(45,26,4,2); splat(33,128,5,6); R(46,196,48,214,BL); R(46,208,49,226,BL3); splat(47,222,3,5); smear(30,236,33,250)
def right():
    windowframe(8,32); lockers(42,6,(60,52,64)); room(86,132,2); frames(140,156,tilt=True)
    door_stair(166,196); lockers(208,5,G,open_idx=3); door_broken(246,276,(44,70,64)); lockers(288,5,(60,66,60))
    splat(46,56,3,11); splat(31,110,5,12); R(45,86,49,100,BL3); smear(46,88,47,100); splat(46,222,3,13); splat(33,262,4,14)
floorimg=img
DEF.clear(); wl=build(left,3); DEFL=list(DEF); DEF.clear(); wr=build(right,9); DEFR=list(DEF)
F=floorimg
img=F
final=F.copy()
final.paste(wl.crop((WL,0,WR+1,H)),(WL-16,0))
final.paste(wr.crop((WL,0,WR+1,H)).transpose(Image.FLIP_LEFT_RIGHT),(W-WR-1+16,0))
img=final; d=ImageDraw.Draw(final)
for side,fn_list in (('L',DEFL),('R',DEFR)):
    MX=(lambda x:x-16) if side=='L' else (lambda x:W-1-(x-16))
    for fn,args in fn_list: fn(*args)
a=np.array(final).astype(np.float32)
yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
LIGHTS=[ # cy, tube half-width, tube half-height, tube strength, glow strength, glow radius x/y, lit side (0=both,-1=left only,1=right only)
 (34, 38,4,0.95,0.60,66,28, 0),
 (138,22,3,0.80,0.35,40,20,-1),     # narrow fixture, half the tube is dead
 (244,36,5,0.55,0.75,74,36, 0),     # dim, wide, hazy glow
]
def lightmap(act):
    L=np.full((H,W),0.28,np.float32)
    for k,(cy,hw,hh,ts,gs,gx,gy,side) in enumerate(LIGHTS):
        for off in (-H,0,H):
            dy=np.abs(yy-(cy+off)); dx=np.abs(xx-CX)
            tube=(dx<hw)&(dy<hh)
            if side==-1: tube&=(xx<CX+2)
            if side==1: tube&=(xx>CX-2)
            glow=np.clip(1-((dx/gx)**2+(dy/gy)**2),0,1)**1.4
            L+=act[k]*(ts*tube*np.clip(1-dy/(hh+1),.3,1)+gs*glow)
    # a few irregular ceiling-beam shadows
    for by in (84,196,292):
        L*=np.where(np.abs(yy-by)<2,0.8,1.0)
    return L
bay=np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]],np.float32)/16
B=np.tile(bay,(H//4+1,W//4+1))[:H,:W]
vig=np.clip(1-(np.maximum(0,np.abs(xx-CX)-56)/38),0,1)**1.35
def render(act):
    L=(lightmap(act)+0.22*((np.abs(xx-CX)>=55)&(np.abs(xx-CX)<=84)))*vig
    f=np.floor(np.clip(L,0,1.3)*16+B)/16
    o=a*f[...,None]
    g=o[...,0]*.299+o[...,1]*.587+o[...,2]*.114; o=np.stack([g,g,g],-1)*1.15
    return Image.fromarray(np.clip(o,0,255).astype(np.uint8))
frames=[render([1,1,1]),render([1,.1,1]),render([.55,1,.2])]
out="/mnt/user-data/outputs/"
import glob,os
for f in glob.glob(out+"*.png")+glob.glob(out+"*.html"): os.remove(f)
for im,n in zip(frames,["hallway_cluttered_dark","hallway_cluttered_flicker1","hallway_cluttered_flicker2"]):
    im.save(f"{out}{n}_180x320.png"); im.resize((720,1280),Image.NEAREST).save(f"{out}{n}_720x1280.png")
pv=Image.new("RGB",(W*2+8,H*2),(20,0,0))
for i in range(2): pv.paste(frames[0],(0,i*H)); pv.paste(frames[1],(W+8,i*H))
pv.resize((pv.width*3,pv.height*3),Image.NEAREST).save(out+"preview_tiled_seam_check.png")
def b64(im): b=io.BytesIO(); im.save(b,"PNG"); return base64.b64encode(b.getvalue()).decode()
fr=",".join(f"'data:image/png;base64,{b64(i)}'" for i in frames)
html=f"""<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>School Hallway Preview</title>
<style>:root{{--bg:#fff;--fg:#222}}@media(prefers-color-scheme:dark){{:root{{--bg:#0b0b0d;--fg:#ddd}}}}
body{{margin:0;background:var(--bg);color:var(--fg);font:14px system-ui;display:flex;flex-direction:column;align-items:center;gap:10px;padding:12px}}
canvas{{height:min(78vh,640px);aspect-ratio:9/16;image-rendering:pixelated;background:#000;border:1px solid #444}}
label{{display:flex;gap:8px;align-items:center}}</style></head><body>
<canvas id="c" width="180" height="320"></canvas>
<label>Scroll speed <input id="s" type="range" min="0" max="120" value="30"></label>
<div>Endless vertical scroll with flicker: the seam stays invisible.</div>
<script>
const F=[{fr}].map(s=>{{const i=new Image();i.src=s;return i}});
const c=document.getElementById('c'),x=c.getContext('2d');x.imageSmoothingEnabled=false;
let y=0,t=0,cur=0,next=500,last=performance.now();
function loop(n){{const dt=(n-last)/1000;last=n;y=(y+dt*document.getElementById('s').value)%320;
t+=dt*1000;if(t>next){{t=0;cur=Math.random()<.35?1+Math.floor(Math.random()*2):0;next=cur?40+Math.random()*90:300+Math.random()*1400}}
const im=F[cur];if(im.complete){{const o=Math.floor(y);x.drawImage(im,0,o-320);x.drawImage(im,0,o)}}requestAnimationFrame(loop)}}
requestAnimationFrame(loop)
</script></body></html>"""
open(out+"hallway_preview.html","w").write(html)
print("ok")
