"""Draws the README pictures: the animated banner, the buttons and the results chart. Words become shapes, so no font is needed.
Run: pip install fonttools, then python tools/site/readme_art.py"""
from pathlib import Path
ROOT=str(Path(__file__).resolve().parents[2])+'/'
import math
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
F=ROOT+'app/src/main/res/font/poppins_%s.ttf'; OUT=ROOT+'docs/images/readme/'
fonts={w:TTFont(F%w) for w in ('light','regular','medium')}
class Pen(SVGPathPen):
    def __init__(s,gs): super().__init__(gs,lambda v:('%.0f'%v))
def glyph(w,c):
    f=fonts[w]; gs=f.getGlyphSet(); n=f.getBestCmap()[ord(c)]; p=Pen(gs); gs[n].draw(p); return p.getCommands(),gs[n].width
used={}
def text(s,x,y,size,w='light',fill='#F3ECF8',anchor='start',track=0,extra=''):
    k=size/fonts[w]['head'].unitsPerEm; adv=[glyph(w,c)[1]+track/k for c in s]; W=sum(adv)*k
    x0=x-(W/2 if anchor=='middle' else W if anchor=='end' else 0); out=[];pos=0
    for c,a in zip(s,adv):
        if c!=' ':
            i=f'{w[0]}{ord(c)}'; used[i]=glyph(w,c)[0]; out.append(f'<use href="#{i}" x="{pos:.0f}"/>')
        pos+=a
    return f'<g fill="{fill}" transform="translate({x0:.1f} {y}) scale({k:.4f} -{k:.4f})"{extra}>{"".join(out)}</g>',W
def defs(): 
    d=''.join(f'<path id="{i}" d="{p}"/>' for i,p in used.items()); used.clear(); return d
COL=dict(period='#E56B93',after='#3FB98A',ovulation='#F0B43C',early='#A78BFA',late='#7F8BF2')
NAME=dict(period='Period',after='After your period',ovulation='Around ovulation',early='After ovulation',late='Days before your period')
phase=lambda d:'period' if d<=5 else 'after' if d<=11 else 'ovulation' if d<=15 else 'early' if d<=22 else 'late'
sm=lambda t:(lambda t:t*t*(3-2*t))(min(1,max(0,t)))
bloom=lambda d:.06+.94*sm((d-1)/13) if d<=14 else 1-.86*sm((d-14)/14)
hx=lambda h:[int(h[i:i+2],16) for i in(1,3,5)]
mix=lambda a,b,t:'#'+''.join('%02x'%round(p+(q-p)*t) for p,q in zip(hx(a),hx(b)))
N=28; T=56  # seconds for one cycle: two a day
START=15    # the picture starts, and stays still, on day 15
LAY=[(7,1,.40,78,9,0),(6,.90,.40,62,7,.35),(5,.74,.40,50,5,.7)]
def banner():
    W,H=1280,560; cx,cy,rx=935,318,318; ry=rx*.30; R=rx*.80; css=[]; body=[]
    # time t in 0..1 -> day at the front. t=0 is START
    dayat=lambda t:(START-1+t*N)%N+1
    S=56
    # petals
    pet=[]; grads=[]; k=0
    for li,(n,ln,w,op,sh,tone) in enumerate(LAY):
        base=mix('#6B3FA0','#B05AA8',tone); tip=mix(mix('#D878A8','#F9BCC9',tone),'#F0B43C',.16)
        grads.append(f'<linearGradient id="p{li}" x1="0" y1="0" x2="0" y2="{-R*ln:.0f}" gradientUnits="userSpaceOnUse"><stop stop-color="{base}"/><stop offset="1" stop-color="{tip}"/></linearGradient>')
        L=R*ln; wd=R*w; edge=mix('#4A2078',tip,.45)
        d=f'M0 0C{wd*.75:.1f} {-L*.18:.1f} {wd*.95:.1f} {-L*.62:.1f} 0 {-L:.1f}C{-wd*.95:.1f} {-L*.62:.1f} {-wd*.75:.1f} {-L*.18:.1f} 0 0Z'
        for i in sorted(range(n),key=lambda i:-abs(i-(n-1)/2)):
            t=i/(n-1)*2-1
            def tr(b): return f'rotate({t*(sh+(op-sh)*b):.2f}deg) scale({.62+.38*b:.3f},{(1-.16*abs(t)*b)*(.86+.14*b):.3f})'
            K=28
            css.append(f'@keyframes q{k}{{'+''.join(f'{j/K*100:.2f}%{{transform:{tr(bloom(dayat(j/K)))}}}' for j in range(K+1))+'}')
            css.append(f'.q{k}{{transform:{tr(bloom(START))};animation-name:q{k}}}')
            pet.append(f'<path class="q q{k}" fill="url(#p{li})" stroke="{edge}" stroke-opacity=".55" stroke-width="1.3" d="{d}"/>'); k+=1
    # beads: all share one orbit, each starts further along it
    K=56; orb='';fr='';bk=''
    for j in range(K+1):
        a=-j/K*2*math.pi; z=math.cos(a); near=(z+1)/2; ch=max(0,1-abs(((j/K*N+N/2)%N)-N/2)); s=.45+.75*near+1.0*ch
        orb+=f'{j/K*100:.2f}%{{transform:translate({rx*math.sin(a):.1f}px,{ry*z:.1f}px) scale({s:.3f});opacity:{.42+.58*near:.2f}}}'
    css.append('@keyframes orb{'+orb+'}')
    css.append('@keyframes front{0%,25%{visibility:visible}25.01%,75%{visibility:hidden}75.01%,100%{visibility:visible}}@keyframes back{0%,25%{visibility:hidden}25.01%,75%{visibility:visible}75.01%,100%{visibility:hidden}}')
    def beads(half):
        o=''
        for d in range(1,N+1):
            off=((START-d)%N)/N   # how far past the front this day already is
            a=-off*2*math.pi; z=math.cos(a); near=(z+1)/2; ch=1 if d==START else 0; s=.45+.75*near+ch
            vis=(z>=0)==(half=='front')
            o+=f'<g class="h {half}" style="animation-delay:-{off*T:.2f}s;visibility:{"visible" if vis else "hidden"}"><circle class="b" r="7.2" fill="{COL[phase(d)]}" style="animation-delay:-{off*T:.2f}s;transform:translate({rx*math.sin(a):.1f}px,{ry*z:.1f}px) scale({s:.3f});opacity:{.42+.58*near:.2f}"/></g>'
        return o
    # glow per phase, and words per day
    css.append(''.join(f'@keyframes g{p}{{'+''.join(f'{j/28*100:.2f}%{{opacity:{1 if phase(int(round(dayat(j/28)))if j%28 else START)==p else 0}}}' for j in range(29))+'}' for p in COL))
    glow=''.join(f'<radialGradient id="g{p}"><stop stop-color="{c}" stop-opacity=".34"/><stop offset="1" stop-color="{c}" stop-opacity="0"/></radialGradient>' for p,c in COL.items())
    glows=''.join(f'<ellipse class="w" style="animation-name:g{p};opacity:{1 if p==phase(START) else 0}" cx="{cx}" cy="{cy-60}" rx="{345}" ry="{258}" fill="url(#g{p})"/>' for p in COL)
    css.append('@keyframes day{0%,'+f'{100/N-.004:.3f}'+'%{visibility:visible}'+f'{100/N-.002:.3f}'+'%,100%{visibility:hidden}}')
    words=''; ty=cy+ry+66
    for d in range(1,N+1):
        off=((d-START)%N)/N*T - T/N/2
        left=N+1-d; when=f'Next period in {left-2} to {left+2} days' if left>3 else 'Your period could start any day'
        a,_=text(f'Day {d}',cx,ty,42,'light',anchor='middle',track=-.6); b,_=text(NAME[phase(d)],cx,ty+28,18,'regular','#BFB2D0','middle'); c,_=text(when,cx,ty+56,18,'medium',anchor='middle')
        delay=off-T if off>0 else off
        words+=f'<g class="d" style="animation-delay:{delay:.3f}s;visibility:{"visible" if d==START else "hidden"}">{a}{b}{c}</g>'
    t='';y=196
    for line in ('A period tracker','that tells you','how sure it is.'): g,_=text(line,72,y,64,'light',track=-1.4); t+=g; y+=72
    for i,line in enumerate(('Your next period as a range, with a chance','for each day. Kept on your phone.')): g,_=text(line,74,y+4+i*31,20.5,'regular','#BFB2D0'); t+=g
    lt,_=text('Oryvi',122,83,27,'medium'); t+=lt
    import re
    lg=open(ROOT+'docs/logo.svg').read(); lg=re.sub(r'<svg[^>]*>','<svg x="68" y="48" width="46" height="46" viewBox="24 24 60 60">',lg,count=1).replace('id="p','id="L').replace('url(#p','url(#L')
    st='.q,.b{transform-box:view-box;transform-origin:0 0}.q,.b,.h,.d,.w,.r{animation-duration:%ds;animation-timing-function:linear;animation-iteration-count:infinite}.b{animation-name:orb}.front{animation-name:front}.back{animation-name:back}.d{animation-name:day}.r{animation-name:rip;animation-duration:9s;transform-origin:0 0}@keyframes rip{0%%{transform:scale(.4);opacity:0}20%%{opacity:.35}100%%{transform:scale(1.28);opacity:0}}@media(prefers-reduced-motion:reduce){*{animation:none!important}}'%T
    css=[re.sub(r'\b(\d+)\.00%',r'\1%',c) for c in css]
    rip=''.join(f'<ellipse class="r" style="animation-delay:-{i*3}s;opacity:0" rx="{rx}" ry="{ry:.0f}" fill="none" stroke="#BFB2D0" stroke-width="1.2"/>' for i in range(3))
    s=(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" role="img" aria-label="Oryvi: a period tracker that tells you how sure it is. A lotus stands in a ring of 28 beads, one for each day. The ring turns through a month, and the flower opens and closes with it."><style>{"".join(css)}{st}</style><defs>{glow}{"".join(grads)}<clipPath id="c"><rect width="{W}" height="{H}" rx="28"/></clipPath>@@</defs>'
       f'<g clip-path="url(#c)"><rect width="{W}" height="{H}" fill="#1B1230"/>{glows}<g transform="translate({cx} {cy})">{rip}{beads("back")}<g opacity=".16" transform="scale(1 -.3)">{"".join(pet)}</g>{"".join(pet)}{beads("front")}<circle cy="{ry:.1f}" r="23" fill="none" stroke="#fff" stroke-opacity=".8" stroke-width="2.4"/></g>{words}{t}{lg}</g></svg>').replace('@@',defs())
    open(OUT+'banner.svg','w').write(s); print('banner',len(s)//1024,'KB')
def button(name,label,main=False,icon=''):
    h=56; pad=30; ic=30 if icon else 0
    g,w=text(label,pad+ic,35.5,18,'medium','#3A1030' if main else '#F3ECF8'); W=round(w+pad*2+ic)
    bg='#F7A1B5' if main else '#2D2148'; st='' if main else ' stroke="#6A5790" stroke-width="1.5"'
    s=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {h}" width="{W}" height="{h}" role="img" aria-label="{label}"><defs>@@</defs><rect x="1" y="1" width="{W-2}" height="{h-2}" rx="27" fill="{bg}"{st}/>{icon}{g}</svg>'.replace('@@',defs())
    open(OUT+name+'.svg','w').write(s)
banner()
dl='<path d="M37 18v15m-6.5-6 6.500 6.500 6.500-6.500M29.500 38.500h15" fill="none" stroke="#3A1030" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>'
button('install','Install the beta',True,dl); button('website','See the website'); button('research','Read the research')

def held():
    W,H=880,410; x0,x1=330,740; X=lambda v:x0+(v-60)/40*(x1-x0); o=''
    rows=[('Real women, mostly regular',89,87,90,'89%',1),('Typical (simulated)',85.2,84.7,85.6,'85.2%',0),('Irregular, app not told',74.8,74.3,75.3,'74.8%',0),('Irregular, app told',80.5,80,81,'80.5%',0),('PMOS, app not told',72.9,72.3,73.5,'72.9%',0),('PMOS, app told',81.1,80.5,81.7,'81.1%',0)]
    for v,l,w,c in((60,'60%','regular','#655574'),(80,'Aim: 80%','medium','#2A1636'),(100,'100%','regular','#655574')): o+=text(l,X(v),48,15,w,c,'middle')[0]
    o+=f'<path d="M{X(80)} 62V376" stroke="#655574" stroke-width="1.5"/>'
    for i,(n,v,lo,hi,t,real) in enumerate(rows):
        y=88+i*54; o+=text(n,36,y+6,17,'regular','#2A1636')[0]+f'<path d="M{x0} {y}H{x1}" stroke="#D3C6DF"/><path d="M{X(lo):.1f} {y}H{X(hi):.1f}" stroke="#9A3568" stroke-opacity=".45" stroke-width="5" stroke-linecap="round"/>'
        o+=f'<circle cx="{X(v):.1f}" cy="{y}" r="{10 if real else 7.5}" fill="{"#9A3568" if real else "#FBF8FD"}" stroke="#9A3568" stroke-width="3"/>'+text(t,W-36,y+6,17,'medium','#2A1636','end')[0]
    al='How often the range held the true cycle length, against an aim of 80%. '+'. '.join(f'{r[0]}: {r[4]}' for r in rows)+'.'
    open(OUT+'held.svg','w').write(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" role="img" aria-label="{al}"><defs>@@</defs><rect width="{W}" height="{H}" rx="22" fill="#FBF8FD"/>{o}</svg>'.replace('@@',defs()))
held()
