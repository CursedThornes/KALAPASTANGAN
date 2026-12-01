const {P,VH,PT,PB}=CO,cv=document.getElementById('c'),g=cv.getContext('2d');
const VW=480,NT=15,WW=P*NT,END=WW-130;
const tile=CO.buildTile(),cA=CO.mk(WW,VH),cB=CO.mk(WW,VH),A=cA.getContext('2d'),B=cB.getContext('2d');
const lamps=[];let li=0;
for(let i=0;i<NT;i++){A.drawImage(tile.base,i*P,0);B.drawImage(tile.front,i*P,0)}
for(let i=0;i<NT;i++){CO.furnTop(A,i*P,{noBench:i===1});lamps.push({x:i*P+40,fy:PT-1,k:li++,top:1});lamps.push({x:i*P+125,fy:PB+9,k:li++,top:0})}
CO.sign(A,280,PT-1);
function amar(c,x,fy,f,dir,mv){
  const Q=(dx,dy,w,h,col)=>CO.R(c,dir>0?x+dx:x-dx-w,fy+dy,w,h,col);
  const l=mv?(f%2):0;
  Q(-6,-1,12,3,'rgba(40,50,120,.35)');
  Q(-4,-7,3,7-l,'#26294d');Q(1,-7,3,6+l,'#1b1e3b');Q(-4,-2-l,3,2,'#e8e8f4');Q(1,-1+l,3,2,'#e8e8f4');
  Q(-5,-17,10,10,'#3b6fe0');Q(1,-17,4,10,'#2d56b8');Q(-3,-11,6,2,'#2d56b8');Q(-3,-17,6,2,'#6d96f0');
  Q(-7,-16,2,8,'#3b6fe0');Q(5,-16,2,8,'#2d56b8');Q(-7,-9,2,2,'#f0c19a');Q(5,-9,2,2,'#d9a37c');
  Q(-5,-26,10,9,'#f0c19a');Q(3,-26,2,9,'#d9a37c');
  Q(-6,-29,12,4,'#20140f');Q(-6,-26,2,5,'#20140f');Q(-5,-30,8,1,'#3a2418');
  Q(-3,-22,2,2,'#1a1a1a');Q(2,-22,2,2,'#1a1a1a');Q(-1,-19,3,1,'#b5745a');
}
let ax=30,ay=88,dir=1,step=0,keys={},T=0,tc=0;
const DIALOGUE=false; // set true to bring back the text box when you reach the figure
const msg=['* ...','* YOU CAME ALL THE WAY OUT HERE,','  AMAR.'];
function frame(){
  T++;let mv=false;
  if(keys.ArrowRight||keys.d||keys.tR){ax+=1.3;dir=1;mv=true}
  if(keys.ArrowLeft||keys.a||keys.tL){ax-=1.3;dir=-1;mv=true}
  if(keys.ArrowUp||keys.w)ay-=.9;if(keys.ArrowDown||keys.s)ay+=.9;
  ax=Math.max(10,Math.min(END-24,ax));ay=Math.max(76,Math.min(104,ay));
  if(mv)step+=.2;
  const cam=Math.max(0,Math.min(WW-VW,Math.round(ax-VW/2)));
  g.drawImage(cA,cam,0,VW,VH,0,0,VW,VH);
  lamps.forEach(l=>{if(l.top){const v=CO.flick(l.k,T);if(v!==2)CO.glass(g,l.x-cam,l.fy,v)}});
  CO.figure(g,END-cam,92,Math.floor(T/40),1,'front');
  amar(g,Math.round(ax)-cam,Math.round(ay),Math.floor(step),dir,mv);
  g.drawImage(cB,cam,0,VW,VH,0,0,VW,VH);
  g.globalCompositeOperation='lighter';
  lamps.forEach(l=>{const sx=l.x-cam;if(sx<-50||sx>VW+50)return;const v=CO.flick(l.k,T),sy=l.fy-41;
    if(!l.top&&v!==2)CO.glass(g,sx,l.fy,v);
    const gr=g.createRadialGradient(sx,sy,2,sx,sy,48);gr.addColorStop(0,'rgba(255,214,110,'+(.14+v*.1)+')');gr.addColorStop(1,'rgba(255,214,110,0)');
    g.fillStyle=gr;g.fillRect(sx-48,sy-48,96,96)});
  g.globalCompositeOperation='multiply';g.fillStyle='#a0b0ff';g.fillRect(0,0,VW,VH);
  g.globalCompositeOperation='source-over';
  CO.snowFrame(g,T*.25,VW,VH,60);
  if(DIALOGUE&&ax>END-110){
    tc=Math.min(95,tc+.6);
    CO.R(g,16,122,448,50,'#000');CO.R(g,18,124,444,46,'#fff');CO.R(g,20,126,440,42,'#000');
    g.fillStyle='#fff';g.font='bold 11px "Courier New",monospace';g.textBaseline='top';
    let left=tc|0;
    msg.forEach((s,i)=>{const t=s.slice(0,Math.max(0,left));left-=s.length;g.fillText(t,30,131+i*13)});
  }else tc=0;
  requestAnimationFrame(frame);
}
addEventListener('keydown',e=>{keys[e.key]=true;if(e.key.startsWith('Arrow'))e.preventDefault()});
addEventListener('keyup',e=>keys[e.key]=false);
cv.addEventListener('pointerdown',e=>{const b=cv.getBoundingClientRect();keys.tR=e.clientX-b.left>b.width/2;keys.tL=!keys.tR});
addEventListener('pointerup',()=>{keys.tR=keys.tL=false});
frame();
