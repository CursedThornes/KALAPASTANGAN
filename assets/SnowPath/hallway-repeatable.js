/* Ciudad Olvido Senior High School - snowy park hallway. Plain canvas, no dependencies.
   CO.buildTile() -> {base, back, front}: a SEAMLESS 160x180 hallway segment. Repeat it every 160px.
   back = ground + top trees + top bench/lamp (draw first), front = bottom trees/bench/lamp (draw
   after your character). Order: back -> character -> front -> lamp glow -> snow. */
(function(){
const P=160,VH=180,PT=60,PB=112;
function rng(a){return function(){a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
const R=(c,x,y,w,h,col)=>{c.fillStyle=col;c.fillRect(x|0,y|0,w|0,h|0)};
function mk(w,h){const k=document.createElement('canvas');k.width=w;k.height=h;return k}
function lerp(a,b,t){return a.map((v,i)=>Math.round(v+(b[i]-v)*t))}
function bands(c,w,y0,y1,a,b){for(let y=y0;y<y1;y+=4){c.fillStyle='rgb('+lerp(a,b,(y-y0)/(y1-y0))+')';c.fillRect(0,y,w,4)}}
function pine(c,x,by,h,mw,seed){
  const rr=rng(seed),tr=7;
  R(c,x-mw*.7,by-3,mw*1.5,5,'rgba(70,85,170,.35)');
  R(c,x-2,by-tr,5,tr,'#4b3328');R(c,x+1,by-tr,2,tr,'#2e1f1a');R(c,x-2,by-tr,1,tr,'#6b4a3a');
  const n=5,top=by-tr-h;
  for(let r=0;r<h;r++){
    const p=r/h,tt=Math.min(n-1,Math.floor(p*n)),lc=p*n-tt;
    const w=Math.round(1.5+((tt+1)/n)*mw*(0.4+0.6*lc));
    for(let dx=-w;dx<=w;dx++){
      const nx=dx/w;let col;
      if(Math.abs(dx)===w)col='#1b2a70';
      else if(lc<.28&&nx<.55)col=nx<-.3?'#ffffff':'#e4edff';
      else if(lc<.4&&nx<.2&&rr()<.6)col='#bcd0ff';
      else col=nx<-.35?'#6f93e6':nx<.25?'#4a6fd0':'#2f4ab0';
      if(rr()<.06&&col!=='#1b2a70')col=rr()<.5?'#a9c4ff':'#26398f';
      R(c,x+dx,top+r,1,1,col);
    }
  }
}
function bush(c,x,y){
  for(let r=0;r<10;r++){const w=Math.round(Math.sqrt(1-Math.pow((r-5)/5,2))*9);
    for(let dx=-w;dx<=w;dx++){const nx=dx/(w||1);
      R(c,x+dx,y+r,1,1,r<3?'#f4f8ff':Math.abs(dx)===w?'#1b2a70':nx<0?'#5b81dc':'#3a55b8')}}
}
/* lantern glass has 4 brightness levels (0 dim .. 3 bright) so it can flicker */
const GL=[['#9a6a24','#c98a2c','#7a4f18'],['#d99a34','#f0b645','#b57a24'],['#ffd36a','#fff6c0','#e9a73c'],['#fff1a8','#ffffff','#ffd36a']];
function glass(c,x,fy,lv){const q=GL[lv];R(c,x-4,fy-45,9,9,q[0]);R(c,x-4,fy-45,9,2,q[1]);R(c,x-4,fy-38,9,2,q[2]);R(c,x,fy-45,1,9,'#0a1560')}
function lamp(c,x,fy,lv){
  const D='#0a1560',M='#1c2f9e',L='#5a78ff';
  R(c,x-6,fy-4,13,4,D);R(c,x-6,fy-4,13,1,L);
  R(c,x-3,fy-30,7,26,M);R(c,x-3,fy-30,2,26,L);R(c,x+2,fy-30,2,26,D);
  R(c,x-7,fy-34,15,4,D);R(c,x-7,fy-34,15,1,L);
  R(c,x-6,fy-47,13,13,D);glass(c,x,fy,lv==null?2:lv);
  R(c,x-8,fy-50,17,3,D);R(c,x-7,fy-53,15,3,'#f4f8ff');R(c,x-7,fy-50,15,1,'#a9c4ff');
}
function bench(c,x,fy,back){
  const w=24;
  if(back){R(c,x,fy-18,w,2,'#8a5a3e');R(c,x,fy-14,w,2,'#8a5a3e');R(c,x+1,fy-19,w-2,1,'#fff');R(c,x+1,fy-18,3,1,'#e4edff');R(c,x,fy-18,2,12,'#5c3b2a');R(c,x+w-2,fy-18,2,12,'#5c3b2a')}
  R(c,x,fy-8,w,4,'#9a6a4a');R(c,x,fy-8,w,1,'#c9946c');R(c,x,fy-5,w,1,'#6e4a35');
  R(c,x+1,fy-9,w-6,1,'#fff');R(c,x+2,fy-10,w-10,1,'#e4edff');
  R(c,x+2,fy-4,3,4,'#3b2a45');R(c,x+w-5,fy-4,3,4,'#3b2a45');
}
function sign(c,x,fy){
  const D='#0a1560';
  R(c,x-34,fy-22,4,22,D);R(c,x+30,fy-22,4,22,D);R(c,x-34,fy-22,1,22,'#5a78ff');R(c,x+30,fy-22,1,22,'#5a78ff');
  R(c,x-48,fy-52,96,31,D);R(c,x-47,fy-51,94,29,'#5a78ff');R(c,x-45,fy-49,90,25,'#142096');
  R(c,x-49,fy-55,98,4,'#f4f8ff');R(c,x-46,fy-52,26,2,'#cfe0ff');
  c.textAlign='center';c.textBaseline='alphabetic';
  c.fillStyle='#ffffff';c.font='bold 10px "Courier New",monospace';c.fillText('CIUDAD OLVIDO',x,fy-37);
  c.fillStyle='#8fb0ff';c.font='bold 7px "Courier New",monospace';c.fillText('SENIOR HIGH SCHOOL',x,fy-28);
  c.textAlign='left';
}
/* FRONT-FACING black silhouette (locked-character style) with white eyes. 2 idle frames */
function figureFront(c,x,fy,frame,shadow){
  const F='#06070f',O='#2b3fb0',W='#ffffff',b=frame%2;
  const Q=(dx,dy,w,h,col)=>R(c,x+dx,fy+dy,w,h,col);
  const blk=(dx,dy,w,h)=>{Q(dx,dy,w,h,O);Q(dx+1,dy+1,w-2,h-2,F)};
  if(shadow!==false)Q(-10,-1,21,3,'rgba(40,50,120,.35)');
  blk(-5,-8,4,8);blk(1,-8,4,8);
  blk(-8,-17-b,3,8);blk(5,-17-b,3,8);
  blk(-4,-18-b,9,11);
  const cy=-26-b;
  for(let r=-8;r<=8;r++){const hw=Math.round(10*Math.sqrt(1-r*r/72));Q(-hw,cy+r,hw*2+1,1,O);if(r>-8&&r<8){const iw=hw-1;Q(-iw,cy+r,iw*2+1,1,F)}}
  Q(-5,cy-2,2,5,W);Q(3,cy-2,2,5,W);
}
/* white figure, SIDE VIEW. dir 1 = faces right, -1 = faces left. kind 'idle' (frames 0-1) or 'walk' (frames 0-3). x = centre, fy = feet */
function figure(c,x,fy,frame,dir,kind,shadow){
  if(kind==='front')return figureFront(c,x,fy,frame,shadow);
  const K='#2b3fb0',W='#06070f',S='#06070f',E='#0b0d1f';
  const Q=(dx,dy,w,h,col)=>R(c,dir>0?x+dx:x-dx-w,fy+dy,w,h,col);
  const box=(dx,dy,w,h,f)=>{Q(dx,dy,w,h,K);Q(dx+1,dy+1,w-2,h-2,f||W)};
  const walk=kind==='walk',f=frame%4,b=walk?(f%2):(frame%2);
  const bo=walk?[-2,0,2,0][f]:0,fo=-bo,lift=walk&&f%2?1:0;
  if(shadow!==false)Q(-9,-1,20,3,'rgba(40,50,120,.35)');
  box(-4+bo,-8,4,8,E);
  box(0+fo,-8+lift,4,8-lift,W);
  box(-4,-18-b,9,11,W);Q(2,-17-b,2,9,S);
  box(-1+bo,-16-b,3,7,E);
  const cy=-26-b;
  for(let r=-7;r<=7;r++){const hw=Math.round(9*Math.sqrt(1-r*r/56));Q(-hw,cy+r,hw*2+1,1,K);
    if(r>-7&&r<7){const iw=hw-1;Q(-iw,cy+r,iw*2+1,1,W);if(r>1)Q(iw-3,cy+r,4,1,S)}}
  Q(4,cy-3,2,4,'#ffffff');
}
/* falling snow, a seamless loop of N frames (default 60 @15fps). f may be fractional */
function snowFrame(c,f,w,h,N){
  w=w||480;h=h||180;N=N||60;const r=rng(99);
  for(let i=0;i<130;i++){
    const x0=r()*w,y0=r()*h,sp=r()<.35?6:3,sz=sp===6?2:1,A=r()*5+2,m=r()<.5?1:2,ph=r()*6.283185,col=r()<.8?'#ffffff':'#cfe0ff';
    const y=((y0+sp*f)%h+h)%h,x=(((x0+A*Math.sin(6.283185*m*f/N+ph))%w)+w)%w;
    c.fillStyle=col;c.fillRect(Math.round(x),Math.round(y),sz,sz);
  }
}
function flick(i,T){if(i%3!==1)return 2;const n=Math.sin(T*.35+i*5)+Math.sin(T*.91+i*2.3)*.7+Math.sin(T*1.7+i)*.4;return n>1.1?3:n>-.2?2:n>-1?1:0}
function furnTop(c,ox,o){if(!(o&&o.noBench))bench(c,ox+95,PT-1,true);lamp(c,ox+40,PT-1,2)}
function furnBot(c,ox){bench(c,ox+55,PB+9,false);lamp(c,ox+125,PB+9,2)}
function buildTile(){
  const rd=rng(7),a=mk(P,VH),b=mk(P,VH),A=a.getContext('2d'),B=b.getContext('2d');
  const wr=fn=>[-P,0,P].forEach(fn);
  bands(A,P,0,PT,[60,84,214],[150,176,252]);bands(A,P,PB,VH,[150,176,252],[60,84,214]);
  for(let i=0;i<110;i++){const y=rd()<.5?rd()*PT:PB+rd()*(VH-PB);R(A,rd()*(P-2),y,rd()<.5?2:1,1,rd()<.6?'#d2e0ff':'#3a52d4')}
  for(let i=0;i<5;i++){const y=rd()<.5?20+rd()*30:PB+10+rd()*30,x=rd()*P;wr(o=>{R(A,x+o,y,14,3,'#bcd0ff');R(A,x+o+2,y-1,9,1,'#e6eeff');R(A,x+o+3,y+3,10,1,'#2f45c4')})}
  for(let y=PT,r=0;y<PB;y+=8,r++)for(let k=0;k<=10;k++){
    const x=k*16-(r%2)*8,v=rng((k%10)*977+r*131+5)();
    R(A,x,y,16,8,v<.25?'#a4bcff':v<.4?'#cbdaff':'#b8ccff');
    R(A,x,y,15,1,'#e4edff');R(A,x+15,y,1,8,'#5f7ae6');R(A,x,y+7,16,1,'#5f7ae6');
    if(v>.92)R(A,x+3,y+3,5,2,'#ffffff');
  }
  R(A,0,PT-3,P,3,'#e4edff');R(A,0,PT,P,1,'#2f45c4');R(A,0,PB,P,2,'#2f45c4');R(A,0,PB+2,P,2,'#e4edff');
  for(let i=0;i<6;i++){const x=rd()*P;wr(o=>bush(A,x+o,54))}
  for(let i=0;i<6;i++){const x=rd()*P;wr(o=>bush(A,x+o,118))}
  const top=[],bot=[];
  const row=(arr,n,by0,jy,h,m0,s)=>{for(let i=0;i<n;i++)arr.push([i*P/n+rd()*6-3,by0+rd()*jy,h,m0+rd()*3,s+i])};
  row(top,8,26,6,38,16,100);row(top,9,51,3,44,19,200);
  row(bot,9,142,3,34,17,300);row(bot,8,160,4,40,19,400);row(bot,7,178,0,46,21,500);
  const so=(p,q)=>p[1]-q[1];top.sort(so);bot.sort(so);
  top.forEach(t=>wr(o=>pine(A,t[0]+o,t[1],t[2],t[3],t[4])));
  furnBot(B,0);
  bot.forEach(t=>wr(o=>pine(B,t[0]+o,t[1],t[2],t[3],t[4])));
  const bk=mk(P,VH),K=bk.getContext('2d');K.drawImage(a,0,0);furnTop(K,0);
  return {base:a,back:bk,front:b};
}
const spr=(w,h,fn)=>{const k=mk(w,h);fn(k.getContext('2d'));return k};
window.CO={P,VH,PT,PB,rng,mk,R,pine,bench,lamp,glass,sign,figure,snowFrame,flick,furnTop,furnBot,buildTile,
  lampSprite:lv=>spr(20,60,c=>lamp(c,10,58,lv)),
  glowSprite:lv=>spr(96,96,c=>{const g=c.createRadialGradient(48,48,2,48,48,48);g.addColorStop(0,'rgba(255,214,110,'+(.18+lv*.12)+')');g.addColorStop(1,'rgba(255,214,110,0)');c.fillStyle=g;c.fillRect(0,0,96,96)}),
  figureSprite:(kind,f,dir)=>spr(32,40,c=>figure(c,16,38,f,dir,kind,false)),
  snowCanvas:f=>spr(480,180,c=>snowFrame(c,f,480,180,60))};
})();
