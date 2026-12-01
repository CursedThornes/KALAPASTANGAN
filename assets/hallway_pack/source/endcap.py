import numpy as np, base64, io, random
from PIL import Image
out="/mnt/user-data/outputs/"
W,H=180,320; CX=90; FX,FY=80,145
names=["hallway_cluttered_dark","hallway_cluttered_flicker1","hallway_cluttered_flicker2"]
frames=[Image.open(out+n+"_180x320.png").convert("L") for n in names]
xx=np.arange(W,dtype=np.float32)[None,:]
vig=np.clip(1-(np.maximum(0,np.abs(xx-CX)-56)/38),0,1)**1.35
rr=random.Random(5)
def endcap(f,k):
    a=np.array(f).astype(np.float32)
    WALL=30
    base=np.zeros((WALL,W),np.float32)
    for y in range(WALL):
        for x in range(W):
            v=44+rr.randint(-3,3)
            if y%10==0: v=30                                   # block seams
            if (y//10)%2==0 and x%24==0: v=30
            if (y//10)%2==1 and (x+12)%24==0: v=30
            if y>=22: v-=8                                     # darker wainscot
            base[y,x]=v
    base[WALL-2,:]=62; base[WALL-1,:]=14                       # baseboard + shadow line
    for (x,l) in [(66,20),(92,26),(108,16),(122,22)]:          # dark drips down the wall
        base[3:3+l,x]=18; base[3+l:5+l,x]=26
    for (x,y) in [(76,8),(100,12),(114,6)]:
        base[y:y+3,x-1:x+2]=20
    light=vig*(0.55+0.45*np.exp(-((xx-CX)/56.0)**2))*(1.0 if k!=1 else 0.9)
    a[:WALL,:]=np.clip(base*light*1.2,0,255)
    return Image.fromarray(a.astype(np.uint8)).convert("RGB")
caps=[endcap(f,k) for k,f in enumerate(frames)]
for im,n in zip(caps,["hallway_end_cap","hallway_end_cap_flicker1","hallway_end_cap_flicker2"]):
    im.save(f"{out}{n}_180x320.png"); im.resize((720,1280),Image.NEAREST).save(f"{out}{n}_720x1280.png")
spr=Image.open(out+"figure_sprite_20x29.png").convert("RGBA")
# composite for preview
c=caps[0].convert("RGBA"); sh=Image.new("RGBA",c.size,(0,0,0,0))
for yy in range(-2,3):
    for x in range(-7,8):
        if (x/7)**2+(yy/2)**2<=1: sh.putpixel((FX+10+x,FY+28+yy),(0,0,0,150))
c=Image.alpha_composite(c,sh); c.alpha_composite(spr,(FX,FY))
c.convert("RGB").save(out+"hallway_end_with_figure_180x320.png"); c.convert("RGB").resize((720,1280),Image.NEAREST).save(out+"hallway_end_with_figure_720x1280.png")
# player sprite: light-grey version of the same layout (so you can tell player from the black figure)
pl=Image.new("RGBA",spr.size,(0,0,0,0))
for y in range(spr.height):
    for x in range(spr.width):
        r,g,b,al=spr.getpixel((x,y))
        if al==0: continue
        if (r,g,b)==(8,8,10): pl.putpixel((x,y),(150,150,156,255))
        elif (r,g,b)==(214,214,214): pl.putpixel((x,y),(20,20,24,255))
        else: pl.putpixel((x,y),(22,22,26,255))
pl.save(out+"player_placeholder_20x29.png")
def b64(im): b=io.BytesIO(); im.save(b,"PNG"); return base64.b64encode(b.getvalue()).decode()
d=lambda im:"'data:image/png;base64,"+b64(im)+"'"
Fr=",".join(d(Image.open(out+n+"_180x320.png")) for n in names); Er=",".join(d(i) for i in caps)
html="""<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>Hallway Walkthrough</title>
<style>:root{--bg:#fff;--fg:#222;--btn:#ddd}@media(prefers-color-scheme:dark){:root{--bg:#0b0b0d;--fg:#ddd;--btn:#2a2a30}}
body{margin:0;background:var(--bg);color:var(--fg);font:14px system-ui;display:flex;flex-direction:column;align-items:center;gap:8px;padding:10px;touch-action:none}
canvas{height:min(68vh,600px);aspect-ratio:9/16;image-rendering:pixelated;background:#000;border:1px solid #444}
.pad{display:grid;grid-template-columns:repeat(3,56px);gap:6px}.pad button{height:48px;border:0;border-radius:8px;background:var(--btn);color:var(--fg);font-size:20px;touch-action:none}
</style></head><body>
<canvas id="c" width="180" height="320"></canvas>
<div id="st">Walk up the hallway (arrow keys / WASD or the pad).</div>
<div class="pad"><span></span><button data-k="up">&#9650;</button><span></span><button data-k="left">&#9664;</button><button data-k="down">&#9660;</button><button data-k="right">&#9654;</button></div>
<script>
const mk=a=>a.map(s=>{const i=new Image();i.src=s;return i});
const F=mk([@FR@]),E=mk([@ER@]),S=mk([@SP@]),P=mk([@PL@]);
const SPR=S[0],PLR=P[0];
const TW=180,TH=320,N=9,TOP=(N+1)*TH,FX=FXV,FY=FYV;
const figTop=TOP-FY,figFeet=figTop-28;
const c=document.getElementById('c'),x=c.getContext('2d');x.imageSmoothingEnabled=false;
function fit(){const k=Math.max(1,Math.floor(Math.min(innerHeight*0.78/320,(innerWidth-24)/180)));c.style.height=(320*k)+'px';c.style.width=(180*k)+'px'}fit();addEventListener('resize',fit);
let px=90,py=12,camY=160,cur=0,t=0,next=600,last=performance.now();
const keys={};addEventListener('keydown',e=>{keys[e.key.toLowerCase()]=1});addEventListener('keyup',e=>{keys[e.key.toLowerCase()]=0});
document.querySelectorAll('.pad button').forEach(b=>{const k=b.dataset.k;const on=e=>{e.preventDefault();keys['pad'+k]=1},off=e=>{keys['pad'+k]=0};
b.addEventListener('pointerdown',on);b.addEventListener('pointerup',off);b.addEventListener('pointerleave',off);b.addEventListener('pointercancel',off)});
const sy=wy=>160-(wy-camY);
function shadow(cx,wy){x.fillStyle='rgba(0,0,0,.6)';x.beginPath();x.ellipse(cx,sy(wy),7,2,0,0,6.283);x.fill()}
function loop(n){const dt=Math.min((n-last)/1000,.05);last=n;
 const up=keys.arrowup||keys.w||keys.padup,dn=keys.arrowdown||keys.s||keys.paddown,lf=keys.arrowleft||keys.a||keys.padleft,rt=keys.arrowright||keys.d||keys.padright;
 const sp=55;px=Math.max(42,Math.min(138,px+((rt?1:0)-(lf?1:0))*sp*dt));py=Math.max(4,Math.min(figFeet-10,py+((up?1:0)-(dn?1:0))*sp*dt));
 camY=Math.round(Math.max(160,Math.min(TOP-160,py+50)));
 t+=dt*1000;if(t>next){t=0;cur=Math.random()<.35?1+Math.floor(Math.random()*2):0;next=cur?40+Math.random()*90:300+Math.random()*1500}
 for(let i=0;i<=N;i++){const top=sy((i+1)*TH);if(top>320||top+TH<0)continue;const im=(i<N?F:E)[cur];if(im.complete)x.drawImage(im,0,Math.round(top))}
 shadow(px,py);shadow(FX+10,figFeet);
 if(SPR.complete)x.drawImage(SPR,FX,Math.round(sy(figTop)));
 if(PLR.complete)x.drawImage(PLR,Math.round(px-10),Math.round(sy(py+28)));
 const tile=Math.min(N+1,Math.floor(py/TH)+1),near=figFeet-py<40;
 document.getElementById('st').textContent=near?'You found the figure at the end of the hallway.':'Hallway section '+tile+' of '+(N+1)+'  ('+Math.max(0,Math.round(figFeet-py))+' px to the end)';
 requestAnimationFrame(loop)}
requestAnimationFrame(loop)
</script></body></html>"""
html=html.replace("@FR@",Fr).replace("@ER@",Er).replace("@SP@",d(spr)).replace("@PL@",d(pl)).replace("FXV",str(FX)).replace("FYV",str(FY))
open(out+"hallway_preview.html","w").write(html)
print(len(html))
