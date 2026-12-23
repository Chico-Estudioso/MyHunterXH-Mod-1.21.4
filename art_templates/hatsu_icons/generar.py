#!/usr/bin/env python3
"""Genera los iconos 32x32 de las técnicas Hatsu.

Uso:  python3 art_templates/hatsu_icons/generar.py [carpeta_salida]
Salida por defecto: src/main/resources/assets/myhunterxh/textures/gui/hatsu/

Son un punto de partida: para usar un dibujo propio, sustituye el PNG y no vuelvas a generar ese icono.
"""
import os, sys
from math import sin, cos, pi
from PIL import Image, ImageDraw, ImageFilter

K = 8                       # sobremuestreo
GOLD=(255,205,60); BLUE=(60,150,255); RED=(240,60,50); GREEN=(70,210,90); PURP=(165,80,255); PINK=(255,95,180)
WHITE=(245,248,255); DARK=(28,22,40); SKIN=(238,190,150); SKIN2=(200,145,110); GREY=(150,155,170); STEEL=(205,215,230)
def mix(a,b,t): return tuple(int(x+(y-x)*t) for x,y in zip(a,b))
def lt(c,t=.45): return mix(c,(255,255,255),t)
def dk(c,t=.4): return mix(c,(10,8,24),t)

class C:
    def __init__(s): s.im=Image.new('RGBA',(32*K,32*K)); s.d=ImageDraw.Draw(s.im)
    def q(s,p): return [(x*K,y*K) for x,y in p]
    def P(s,p,c): s.d.polygon(s.q(p),fill=c); return s
    def E(s,x,y,r,c,ry=None): ry=r if ry is None else ry; s.d.ellipse([(x-r)*K,(y-ry)*K,(x+r)*K,(y+ry)*K],fill=c); return s
    def L(s,p,w,c):
        s.d.line(s.q(p),fill=c,width=int(w*K),joint='curve')
        for x,y in (p[0],p[-1]): s.E(x,y,w/2,c)
        return s
    def R(s,x0,y0,x1,y1,c,r=0): s.d.rounded_rectangle([x0*K,y0*K,x1*K,y1*K],r*K,fill=c); return s
    def O(s,x,y,r,w,c,a0=0,a1=360): s.d.arc([(x-r)*K,(y-r)*K,(x+r)*K,(y+r)*K],a0,a1,fill=c,width=int(w*K)); return s
    def ball(s,x,y,r,c): s.E(x,y,r,dk(c)); s.E(x-r*.08,y-r*.1,r*.86,c); s.E(x-r*.3,y-r*.35,r*.42,lt(c)); s.E(x-r*.38,y-r*.45,r*.17,WHITE); return s
    def star(s,x,y,r,c,n=5,k=.45,rot=0):
        s.P([(x+(r if i%2==0 else r*k)*sin(rot+pi*i/n),y-(r if i%2==0 else r*k)*cos(rot+pi*i/n)) for i in range(2*n)],c); return s
    def bolt(s,p,w,c): s.L(p,w+1.6,dk(c,.25)); s.L(p,w,c); s.L(p,w*.4,WHITE); return s
    def spiral(s,x,y,r,turn,w,c,rot=0):
        n=60; s.L([(x+r*i/n*cos(rot+turn*2*pi*i/n),y+r*i/n*sin(rot+turn*2*pi*i/n)) for i in range(4,n+1)],w,c); return s
    def fist(s,x,y,z,c=SKIN,a=GOLD):
        d=dk(c,.35)
        s.R(x-6*z,y-5*z,x+6*z,y+5*z,d,2*z); s.R(x-6*z,y-5*z,x+5.4*z,y+4*z,c,2*z)
        for i in (-3,0,3): s.L([(x+i*z,y-4.6*z),(x+i*z,y+.2*z)],.9*z,d)
        s.R(x-6*z,y+.6*z,x+2*z,y+3.2*z,lt(c,.15),1.2*z); s.L([(x-6*z,y+.4*z),(x+2.2*z,y+.4*z)],.8*z,d); return s
    def person(s,x,y,z,c): s.E(x,y-6*z,3*z,c); s.R(x-3.2*z,y-2.8*z,x+3.2*z,y+3.4*z,c,1.4*z); s.L([(x-1.6*z,y+3*z),(x-2*z,y+8.4*z)],2.3*z,c); s.L([(x+1.6*z,y+3*z),(x+2*z,y+8.4*z)],2.3*z,c); return s
    def needle(s,x0,y0,x1,y1,c):
        s.L([(x0,y0),(x1,y1)],2.2,dk(STEEL,.35)); s.L([(x0,y0),(x1,y1)],1.2,WHITE); s.ball(x0,y0,3.4,c); return s
    def link(s,x,y,c,rot=False):
        a,b=((3.6,2.5) if not rot else (2.5,3.6)); s.E(x,y,a+1,dk(c),b+1); s.E(x,y,a,c,b)
        s.d.ellipse([(x-a+1.6)*K,(y-b+1.6)*K,(x+a-1.6)*K,(y+b-1.6)*K],fill=(0,0,0,0)); return s
    def eye(s,x,y,w,c,iris):
        s.P([(x-w,y),(x-w*.5,y-w*.5),(x,y-w*.64),(x+w*.5,y-w*.5),(x+w,y),(x+w*.5,y+w*.5),(x,y+w*.64),(x-w*.5,y+w*.5)],c)
        s.E(x,y,w*.45,iris); s.E(x,y,w*.2,DARK); s.E(x-w*.14,y-w*.16,w*.1,WHITE); return s
    def smoke(s,x,y,z,c): 
        for dx,dy,r in ((0,0,5),(-4.4,1.4,3.8),(4.4,1.2,4),(-1.6,-3.6,3.6),(3,-3,3)): s.E(x+dx*z,y+dy*z,r*z,c)
        s.E(x-1.4*z,y-1.6*z,2.6*z,lt(c,.35)); return s
    def flame(s,x,y,z,c,h):
        s.P([(x-6*z,y+3*z),(x-6*z,y-1*z),(x-3.4*z,y-4*z),(x-2.6*z,y-1.4*z),(x,y-10*z),(x+3*z,y-4*z),(x+4*z,y-6*z),(x+6.4*z,y),(x+6*z,y+3.4*z),(x+3*z,y+7*z),(x-3*z,y+7*z)],c)
        s.P([(x-3*z,y+4*z),(x-1*z,y-1*z),(x+.4*z,y-4*z),(x+3*z,y+1*z),(x+3*z,y+4.4*z),(x+1*z,y+6.6*z),(x-1.6*z,y+6.6*z)],h); return s
    def done(s):
        im=s.im.resize((32,32),Image.BOX); r,g,b,a=im.split()
        a=a.point(lambda v:255 if v>105 else 0)

        # des-premultiplicar los bordes suavizados
        px=im.load(); out=Image.new('RGBA',(32,32)); o=out.load(); am=a.load()
        for y in range(32):
            for x in range(32):
                if am[x,y]: o[x,y]=tuple(min(255,int(v/8)*8+3) for v in px[x,y][:3])+(255,)
        for y in range(32):
            for x in range(32):
                if not am[x,y] and any(0<=x+i<32 and 0<=y+j<32 and am[x+i,y+j] for i,j in((1,0),(-1,0),(0,1),(0,-1))): o[x,y]=(16,12,26,255)
        return out

I={}
def icon(f): I[f.__name__]=f; return f
def rays(c,x,y,r0,r1,n,w,col,rot=0):
    for i in range(n): a=rot+2*pi*i/n; c.L([(x+r0*cos(a),y+r0*sin(a)),(x+r1*cos(a),y+r1*sin(a))],w,col)

# ── Potenciador ──
@icon
def jajanken_rock(c): c.star(16,16,15,dk(GOLD,.15),9,.72); c.star(16,16,13,GOLD,9,.72); c.fist(16,16.5,1.35)
@icon
def aura_burst(c): c.star(16,16,15,GOLD,12,.55); c.star(16,16,10,lt(GOLD,.5),12,.6); c.ball(16,16,4.5,(255,150,40))
@icon
def jajanken_scissors(c):
    for sx in(-1,1): c.P([(16+sx*1,20),(16+sx*3.4,18.6),(16+sx*10.5,2.5),(16+sx*7,4)],STEEL); c.P([(16+sx*1.6,19),(16+sx*2.4,18.8),(16+sx*9.6,3.4),(16+sx*8.6,3.6)],WHITE)
    c.O(10.5,25,5,2.4,GOLD); c.O(21.5,25,5,2.4,GOLD); c.E(16,19.6,1.8,dk(GOLD))
@icon
def muscle_reinforce(c):
    c.L([(5,26),(15,26)],7,dk(SKIN,.3)); c.L([(5,25.4),(15,25.4)],6,SKIN); c.L([(23,24),(21,9)],7.5,dk(SKIN,.3)); c.L([(22.6,24),(20.8,9)],6.2,SKIN)
    c.E(15,20.6,6.6,dk(SKIN,.3)); c.E(15,20.2,5.8,SKIN); c.E(13.4,18.4,2.6,lt(SKIN)); c.fist(20.5,7,.95); c.L([(5,9),(9,5)],1.8,GOLD); c.L([(4,15),(9,12)],1.8,GOLD)
@icon
def nen_regen_boost(c): c.O(16,16,13.5,1.8,GOLD,200,520); c.O(16,16,10.5,1.4,lt(GOLD),20,300); c.fist(16,17.5,1.05); c.star(20,11,6.5,WHITE,4,.28)
@icon
def cookie_heal(c):
    k=(214,150,80); c.E(16,16.5,12,dk(k,.35)); c.E(15.6,15.8,11.3,k); c.E(13,12.6,6,lt(k,.25)); c.d.ellipse([22*K,1*K,34*K,13*K],fill=(0,0,0,0))
    for x,y in((11,12),(18,17),(10,20),(16,24),(21,21),(16.5,9.5)): c.E(x,y,1.9,(92,50,30))
    c.R(23,3.4,25.4,10.6,GREEN); c.R(20.6,5.8,27.8,8.2,GREEN)
@icon
def big_bang_impact(c): c.star(16,16,15.4,(200,50,30),11,.62); c.star(16,16,12,(255,140,30),11,.62,.2); c.star(16,16,8.6,(255,225,90),9,.62); c.E(16,16,3.8,WHITE)
@icon
def skin_fortification(c):
    m=(120,125,145); c.P([(1,29),(11,8),(16,14),(21,5),(31,29)],dk(m,.3)); c.P([(3,28),(11,10.4),(16,17),(16,28)],m); c.P([(11,8.4),(8,14.6),(11,13),(13,15),(14,12)],WHITE); c.P([(21,5.4),(17.4,12.6),(20.6,11.4),(23.4,14),(25,13)],WHITE)
    c.L([(17,12),(14.6,17),(18.6,20),(15,24),(17,29)],2.4,DARK); c.L([(17,12),(14.6,17),(18.6,20),(15,24),(17,29)],1.1,GOLD)
@icon
def nen_roar(c):
    c.P([(3,8),(10,4),(15,8),(12,13),(15,16),(12,19),(15,24),(10,28),(3,24)],(200,70,50)); c.P([(7,10),(12,9),(9.6,14),(9.6,18),(12,23),(7,22)],(90,16,24)); c.P([(10,8.4),(13.6,9),(11.6,12.4)],WHITE); c.P([(10,23.6),(13.6,23),(11.6,19.6)],WHITE)
    for r,w in((6,2.2),(10.5,2.2),(15,2.2)): c.O(14,16,r,w,GOLD,-42,42)
@icon
def aura_ward(c): c.star(16,17,15,dk(GOLD,.45),10,.6); c.fist(9,22,.74); c.fist(23,20.5,.74); c.fist(16,10,.9)

# ── Transmutador ──
@icon
def lightning_palm(c):
    for i,(x,h) in enumerate(((8.4,9),(13,5),(17.6,5.4),(22,9))): c.L([(x,18),(x,h)],4.4,dk(SKIN,.3)); c.L([(x,18),(x,h)],3.3,SKIN)
    c.L([(26.6,20),(23,24)],4.4,dk(SKIN,.3)); c.R(6,14.6,24.4,28.6,dk(SKIN,.3),4); c.R(6.8,15,23.8,27.8,SKIN,4); c.bolt([(18,12),(12.4,19.6),(17.6,20.2),(13,28)],2.6,(255,235,80))
@icon
def speed_burst(c):
    for i,x in enumerate((4,11,18)): 
        k=mix(dk(BLUE,.3),(120,230,255),i/2); c.P([(x,6),(x+5,6),(x+11.5,16),(x+5,26),(x,26),(x+6,16)],k)
@icon
def electric_dash(c):
    for y,x in((9,3),(16,1.6),(23,4)): c.L([(x,y),(x+7,y)],1.7,(110,200,255))
    c.bolt([(30,5),(17,14),(23,17),(9,27)],4.4,(120,215,255))
@icon
def bungee_gum(c):
    g=(255,60,160); c.L([(6,26),(10,17),(17,16),(24,7)],5.4,dk(g,.3)); c.L([(6,26),(10,17),(17,16),(24,7)],3.8,g); c.L([(8.4,20.6),(11,16.4),(16.6,15.2)],1.1,lt(g,.7)); c.ball(6.6,25.4,5.2,g); c.ball(24.6,7.4,6.2,g)
@icon
def texture_surprise(c):
    c.P([(5,8),(19,4),(25,25),(11,29)],dk(WHITE,.35)); c.P([(5.8,8.6),(18.4,5),(24,24.6),(11.6,28)],WHITE); r=(230,40,70)
    c.E(12.6,14.4,3,r); c.E(17.2,13.2,3,r); c.P([(9.7,15.6),(20.2,12.8),(17.2,21.4)],r)
    for x,y,z in((26,6,1.7),(29,11,1.3),(27.6,16,1.6),(30,21,1.1),(28.6,26,1.3)): c.R(x-z,y-z,x+z,y+z,(255,120,190))
@icon
def bungee_pull(c):
    g=(255,60,160); c.L([(3,16),(13,16)],4.6,dk(g,.3)); c.L([(3,16),(13,16)],3,g); c.P([(1.6,16),(10,8),(10,24)],g); c.P([(4,15.4),(9,10.6),(9,14.4)],lt(g,.6)); c.ball(23,16,7.6,(120,130,160)); c.L([(16,12),(19.6,16),(16,20)],2.6,g); c.E(20.6,14.6,1.2,DARK); c.E(25,14.6,1.2,DARK)
@icon
def double_orb(c): c.L([(2,29),(9,22)],2.4,dk(BLUE,.2)); c.L([(12,30),(19,24)],2.4,dk(BLUE,.2)); c.ball(12,12,9,BLUE); c.ball(23,21,7.4,(110,220,255))
@icon
def rhythm_echo(c):
    p=PURP; c.P([(3,20),(7,9),(16,5),(18,1.6),(21,6.4),(27,5),(24.6,10),(30,17),(28,20),(20,19),(14,21),(16,24),(26,23),(23,28),(12,29),(5,26)],dk(p,.35)); c.P([(5,20),(8.4,10.4),(16.6,6.8),(23,9),(28.4,17.4),(19.4,17.4),(12,20),(13,25),(22,25),(20,27),(12,27.4),(6.4,25)],p)
    c.P([(9,12),(16,8.4),(20,10),(12,14)],lt(p)); c.E(19.4,12.6,1.9,(255,235,90)); c.E(19.8,12.6,.8,DARK)
    for x in(18,22,25.4): c.P([(x-1.2,18.8),(x+1.2,18.8),(x,21.6)],WHITE)
@icon
def ripper_cyclotron(c):
    c.P([(16+(15 if i%2==0 else 10.6)*cos(i*pi/9+(.28 if i%2 else 0)),16+(15 if i%2==0 else 10.6)*sin(i*pi/9+(.28 if i%2 else 0))) for i in range(18)],STEEL); c.E(16,16,10,dk(BLUE,.35)); c.spiral(16,16,9.4,1.6,2.2,(120,215,255)); c.E(16,16,2.2,WHITE)
@icon
def blink_step(c): c.person(7,17,.95,(40,70,140)); c.person(14,16.5,1,(60,120,215)); c.person(22.6,16,1.12,(150,225,255))
@icon
def frost_nova(c):
    k=(150,225,255)
    for i in range(6):
        a=i*pi/3+pi/6; dx,dy=cos(a),sin(a); c.L([(16,16),(16+13.6*dx,16+13.6*dy)],2.6,k)
        for s in(-1,1): b=a+s*.7; c.L([(16+8.4*dx,16+8.4*dy),(16+8.4*dx+4.6*cos(b),16+8.4*dy+4.6*sin(b))],1.9,k)
    c.star(16,16,5,WHITE,6,.6)
@icon
def chain_lightning(c): y=(255,235,90); c.bolt([(5,6),(12,10),(10,14),(17,17)],2.4,y); c.bolt([(17,17),(23,11),(27,7)],2,y); c.bolt([(17,17),(18,23),(24,27)],2,y); c.ball(5,6,3.8,BLUE); c.ball(27,7,3.4,BLUE); c.ball(25,26.6,3.4,BLUE); c.ball(16.6,17,3.8,BLUE)

# ── Emisor ──
@icon
def nen_punch_ranged(c):
    for y,x in((9,1.8),(14,1),(19.4,1.4),(24,3)): c.L([(x,y),(x+9,y)],2,(255,130,90))
    c.E(20,16.6,11.4,(255,90,60)); c.E(20,16.6,9.6,(255,165,110)); c.fist(20.4,16.8,1.16)
@icon
def medical_nen(c): c.E(16,16,14,dk(GREEN,.35)); c.E(16,15.6,12.8,GREEN); c.R(12.8,6.6,19.2,25,WHITE,1); c.R(6.8,12.6,25.2,19,WHITE,1)
@icon
def nen_wave(c):
    for r,k in((9,(255,205,120)),(17,(255,130,70)),(25,RED)): c.O(1,16,r,4,k,-46,46)
    c.ball(4,16,3.6,RED)
@icon
def nen_ball(c): c.ball(17,16,12.6,RED); c.O(6,4,15,1.6,dk(RED,.5),10,78); c.O(28,28,15,1.6,dk(RED,.5),190,258)
@icon
def devils_gallery(c):
    k=(200,40,50); c.P([(4,3),(11,9),(8,14)],(240,225,200)); c.P([(28,3),(21,9),(24,14)],(240,225,200)); c.P([(6,11),(16,7.6),(26,11),(25,21),(16,30),(7,21)],dk(k,.3)); c.P([(7.4,12),(16,9),(24.6,12),(23.6,20.4),(16,28),(8.4,20.4)],k)
    c.P([(9,14),(14.4,16.6),(10,18.6)],(255,235,90)); c.P([(23,14),(17.6,16.6),(22,18.6)],(255,235,90)); c.P([(11,21),(21,21),(18,25),(14,25)],DARK); c.P([(12.4,21),(14.4,21),(13.4,23.6)],WHITE); c.P([(17.6,21),(19.6,21),(18.6,23.6)],WHITE)
@icon
def nen_volley(c):
    for x,y,r in((25,5,3.8),(28,14,3.4),(23,24,3.8),(17,10.4,3.4),(16,19,3.4)): c.L([(3,28-(28-y)*.16),(x,y)],1.4,(255,150,90)); c.ball(x,y,r,RED)
    c.E(4,24.4,2.8,(255,205,120))
@icon
def aura_radiation(c):
    c.E(16,16,14.6,dk((190,220,40),.62))
    for i in range(3): a=-90+i*120; c.d.pieslice([2.6*K,2.6*K,29.4*K,29.4*K],a-30,a+30,fill=(200,235,50))
    c.E(16,16,5.2,dk((190,220,40),.62)); c.E(16,16,3.3,(235,255,120))
@icon
def nen_absorption(c):
    for i in range(4):
        a=pi/4+i*pi/2; x,y=16+13.4*cos(a),16+13.4*sin(a); u,v=16+7.6*cos(a),16+7.6*sin(a); c.L([(x,y),(u,v)],3,(255,130,90)); p=a+pi/2; c.P([(u+3.4*cos(p),v+3.4*sin(p)),(u-3.4*cos(p),v-3.4*sin(p)),(16+4*cos(a),16+4*sin(a))],(255,130,90))
    c.ball(16,16,5.4,(120,230,255))
@icon
def rose_bomb(c):
    r=(225,35,80); c.L([(16,20),(15,30)],2.2,(50,140,60)); c.P([(15.4,26),(8,21.6),(8.4,27.4)],(60,170,70)); c.P([(15.6,27.6),(24,23.4),(22.6,29)],(60,170,70))
    for i in range(6): a=i*pi/3; c.E(16+5.6*cos(a),12+5.2*sin(a),5.4,dk(r,.22)); c.E(16+5*cos(a),11.6+4.7*sin(a),4.5,r)
    c.spiral(16,11.8,6,1.7,1.7,lt(r,.55)); c.star(27,5,4.4,(255,235,90),4,.3)
@icon
def blood_lance(c): k=(215,25,45); c.L([(3,29),(20,12)],3.4,dk(k,.4)); c.L([(3,29),(20,12)],1.9,k); c.P([(30,2),(24.6,16),(20.4,14.4),(17.4,11),(16,7.4)],dk(k,.25)); c.P([(29,3),(22.6,13),(19,9.4)],lt(k,.35)); c.E(24.6,23.6,3.6,k); c.P([(21.4,22.4),(24.6,16.6),(27.8,22.4)],k); c.E(23.6,23.4,1.1,WHITE)
@icon
def flame_field(c): c.E(16,27,14.4,dk(RED,.45),3.6); c.flame(8,20,.72,(255,100,30),(255,225,90)); c.flame(24.4,20,.72,(255,100,30),(255,225,90)); c.flame(16,17.6,1.22,(255,75,30),(255,225,90))
@icon
def star_rain(c):
    for x,y,r in((9,21,6),(21.6,13,5),(24,26,4)): c.L([(x+7*r/6,y-10*r/6),(x,y)],r*.5,(255,120,80)); c.star(x,y,r,dk(GOLD,.3)); c.star(x,y,r*.76,(255,230,110))

# ── Conjurador ──
@icon
def nen_chain(c):
    for i in range(5): c.link(4.6+i*5.7,27-i*5.6,STEEL if i%2==0 else GREEN,bool(i%2))
@icon
def dowsing_chain(c): w=(170,110,60); c.L([(4,28),(19,13)],4.4,dk(w)); c.L([(4,28),(19,13)],2.8,w); c.star(22,10,9.4,(255,170,40),8,.5); c.star(22,10,5.6,WHITE,8,.5); c.L([(5,24.4),(8,27.4)],1.6,GOLD)
@icon
def judgment_chain(c):
    k=(220,40,70); c.E(11.2,14,5.6,k); c.E(20.8,14,5.6,k); c.P([(6.2,16.6),(25.8,16.6),(16,28)],k); c.E(10,12.4,1.8,lt(k,.6)); c.link(6,24,STEEL); c.link(11,20.6,STEEL,True); c.link(16,17,STEEL); c.link(21,13.4,STEEL,True); c.P([(22,9.4),(26,13),(31,2.4)],STEEL)
@icon
def deme_chan(c):
    k=(110,120,150); c.O(12,13,10.5,3.4,dk(k),180,360); c.O(12,13,10.2,2,k,180,360); c.R(2,12,13,28,dk(k),4); c.R(3,12.6,12,27,k,3.6); c.E(7.4,17,2.6,WHITE); c.E(7.4,17.4,1.2,DARK); c.R(17,13,30,28,dk((200,60,90)),3); c.R(18.4,16,28.8,25.6,(70,12,30),1.6)
    for x in(19.8,23.4,27): c.P([(x-1.6,16),(x+1.6,16),(x,19.6)],WHITE); c.P([(x-1.6,25.6),(x+1.6,25.6),(x,22)],WHITE)
@icon
def nen_shield(c): c.P([(16,1.8),(28,6),(27,18),(16,30.4),(5,18),(4,6)],dk(GREEN,.4)); c.P([(16,4),(26,7.4),(25,17.4),(16,27.8),(7,17.4),(6,7.4)],GREEN); c.P([(16,4),(16,27.8),(7,17.4),(6,7.4)],lt(GREEN,.35)); c.star(16,14.6,5.8,WHITE,4,.4)
@icon
def nen_barrier(c):
    k=(125,150,125); c.R(2,5,30,28,dk(k,.55))
    for r in range(4):
        for x in range(-1,4): x0=2.8+x*9.2+(4.6 if r%2 else 0); a,b=max(2.8,x0),min(29.2,x0+8.2); b>a+1 and c.R(a,5.8+r*5.6,b,10.6+r*5.6,k if (r+x)%2 else lt(k,.22))
    c.L([(3,2.8),(29,2.8)],1.8,GREEN)
def cube(c,x,y,z,k): c.P([(x,y-7*z),(x+7*z,y-3.5*z),(x,y),(x-7*z,y-3.5*z)],lt(k,.45)); c.P([(x-7*z,y-3.5*z),(x,y),(x,y+8*z),(x-7*z,y+4.5*z)],k); c.P([(x+7*z,y-3.5*z),(x,y),(x,y+8*z),(x+7*z,y+4.5*z)],dk(k,.35))
@icon
def gallery_fake(c): cube(c,10.4,11.4,1.12,(150,110,75)); cube(c,21.6,21,1.12,(90,220,130))
@icon
def copy_object(c):
    def dia(x,y,z,k): c.P([(x-7*z,y-2*z),(x-4*z,y-6*z),(x+4*z,y-6*z),(x+7*z,y-2*z),(x,y+7*z)],dk(k,.3)); c.P([(x-5.4*z,y-2*z),(x-3.2*z,y-4.8*z),(x+3.2*z,y-4.8*z),(x+5.4*z,y-2*z),(x,y+5*z)],k); c.P([(x-2*z,y-2*z),(x,y-4.8*z),(x+2*z,y-2*z),(x,y+4*z)],lt(k,.6))
    dia(11,12,1.2,(90,220,230)); dia(21.6,20,1.2,GREEN); c.R(24,3,26,11,GOLD); c.R(21,6,29,8,GOLD)
@icon
def fake_double(c): c.person(21.4,16,1.3,(95,150,110)); c.person(11.4,16.6,1.36,(130,235,160)); c.L([(16.6,3),(16.6,6)],1.4,WHITE)
@icon
def doctor_blythe(c):
    c.L([(3,29),(8,24)],1.7,STEEL); c.L([(9,23),(20,12)],8.6,dk(WHITE,.35)); c.L([(9,23),(20,12)],6.6,WHITE); c.L([(9,23),(14.4,17.6)],6.4,GREEN); c.L([(18.4,7),(25.6,14.2)],2.8,STEEL); c.L([(22,10),(27,5)],2.6,STEEL); c.L([(24.4,2.4),(29.6,7.6)],2.8,GREY)
    c.R(23.4,20,26.4,30,GREEN); c.R(20,23.4,30,26.6,GREEN)
def strings(c,pts,k=(215,220,240)):
    for x0,y0,x1,y1 in pts: c.L([(x0,y0),(x1,y1)],.9,k)
@icon
def terpsichora(c):
    k=(255,120,170); strings(c,((8,1,7,11),(16,1,16,6),(25,1,26,9))); c.E(16,8.4,3.6,WHITE); c.L([(16,12.6),(7,11)],2.3,WHITE); c.L([(16,12.6),(26,9)],2.3,WHITE); c.P([(13.4,12),(18.6,12),(18,17),(27,23),(5,23),(14,17)],k); c.P([(14.6,12.6),(17,12.6),(16,21.6),(9,21.6)],lt(k)); c.L([(14,23),(12,30)],2.1,WHITE); c.L([(18,23),(24,28.4)],2.1,WHITE)
@icon
def puppeteer_dance(c):
    w=(175,115,65); c.L([(4,5),(28,5)],4,dk(w)); c.L([(4,5),(28,5)],2.5,w); c.L([(16,1.6),(16,9)],3.6,dk(w)); c.L([(16,1.6),(16,9)],2.2,w); strings(c,((5,6,8,19),(27,6,24,19),(16,9,16,14)),GREEN); c.person(16,21,.92,(195,205,225)); c.L([(13.6,20),(8,19)],2.1,(195,205,225)); c.L([(18.4,20),(24,19)],2.1,(195,205,225)); c.L([(14.4,15),(15.4,16)],.9,RED); c.L([(16.6,16),(17.6,15)],.9,RED)

# ── Manipulador ──
@icon
def needle_curse(c): c.O(12,20,9.6,2,PURP,120,400); c.needle(25,7,5,27,PURP); c.P([(20.4,22),(25.6,23.4),(21.4,27)],PURP)
@icon
def hypnotic_needle(c): c.E(13.4,18.6,12.4,dk(PURP,.55)); c.spiral(13.4,18.6,11.2,2.2,2.2,lt(PURP,.35)); c.needle(26,5.6,13.4,18.6,(255,215,70))
@icon
def pin_needle(c): c.needle(8,6,12,28,RED); c.needle(17,4,16,29,(255,215,70)); c.needle(26,7,20,28,PURP)
@icon
def scale_powder(c):
    k=PURP
    for s in(-1,1): c.P([(16,14),(16+s*5,4),(16+s*13,3.4),(16+s*14,11),(16+s*8,17)],dk(k,.3)); c.P([(16+s*1.4,14),(16+s*6,5.8),(16+s*12,5),(16+s*12.4,10.6),(16+s*7.6,15.6)],k); c.P([(16,16),(16+s*9,18),(16+s*8,25.6),(16+s*2,23)],lt(k,.3)); c.E(16+s*9.6,8.6,1.9,(255,225,120))
    c.L([(16,9),(16,23)],2.4,DARK); 
    for x,y in((5,24),(9,28.4),(24,29),(28,24),(16,29.4)): c.E(x,y,1.3,(255,225,120))
@icon
def spiritual_message(c):
    c.P([(29.6,2.4),(28,9),(13,21.6),(10.4,19)],dk(STEEL,.3)); c.P([(29,3),(26.6,8),(12.6,20.4),(11.4,19.2)],WHITE); c.L([(7.4,17),(15,24.6)],2.8,GOLD); c.L([(10,22),(5,27)],3,(130,75,50)); c.E(4.4,27.6,2,GOLD)
    for x,y in((4,6),(8,3),(3,12)): c.L([(x,y+4),(x+5,y)],1.6,PURP)
    c.L([(19,28),(27,20)],1.6,PURP)
@icon
def spore_cloud(c):
    c.R(12.4,15,19.6,29,(232,220,200),2.6); c.R(13.4,15,16,28,WHITE,1); c.d.pieslice([3*K,3*K,29*K,29*K],180,360,fill=dk(PURP,.2)); c.d.pieslice([4.4*K,4.4*K,27.6*K,27.6*K],180,360,fill=PURP); c.R(3,15,29,17.6,dk(PURP,.35),1.2)
    for x,y,r in((11,10.6,2.2),(19,8.6,2.6),(24,13,1.7),(7.4,14,1.3)): c.E(x,y,r,(240,215,255))
    for x,y in((5,22),(8,27),(25,22),(28,26.4),(23.4,28)): c.E(x,y,1.4,GREEN)
@icon
def deep_purple(c): c.smoke(9,23,1.05,(105,70,160)); c.smoke(24,24,.92,(105,70,160)); c.smoke(16,13,1.55,(150,105,215)); c.E(12.6,13.4,1.7,(255,240,140)); c.E(19.4,13.4,1.7,(255,240,140)); c.L([(12.6,18),(19.4,18)],1.4,DARK)
@icon
def smoky_jail(c):
    c.smoke(16,18,1.5,(165,150,195)); c.person(16,18,.78,DARK)
    for x in(5,12.2,19.8,27): c.L([(x,5),(x,28)],2.2,dk(PURP,.3)); c.L([(x-.3,5),(x-.3,28)],1,lt(PURP))
    c.L([(3,4),(29,4)],2.8,PURP); c.L([(3,28.6),(29,28.6)],2.8,PURP)
@icon
def smoke_clone(c): c.person(16,14.6,1.4,(200,190,225)); c.smoke(9,25,1,(150,135,185)); c.smoke(23,25.4,1,(150,135,185)); c.smoke(16,27,.8,(175,160,205)); c.E(14.2,6,.9,DARK); c.E(17.8,6,.9,DARK)

# ── Especialista ──
@icon
def nen_vision(c):
    c.eye(16,11,14,WHITE,PINK)
    for x,k in((7,(90,220,230)),(16,GOLD),(25,GREEN)): c.P([(x-3.6,24.6),(x-1.8,21.6),(x+1.8,21.6),(x+3.6,24.6),(x,29.6)],k); c.P([(x-1.4,24.6),(x,22),(x+1,24.6),(x,28)],lt(k,.55))
@icon
def nen_whisper(c):
    k=(195,225,240)
    for y,x1,r,s in((9,20,4.4,1),(16,25,4,-1),(23,17,4,1)): c.L([(2,y),(x1,y)],2.8,k); c.O(x1,y-s*r+ (0),r,2.8,k,-90 if s>0 else -90,90)
    c.E(6,16,1.6,PINK)
@icon
def aura_sense(c): k=PINK; c.P([(16,1.4),(24,10),(21,29),(11,29),(8,10)],dk(k,.3)); c.P([(16,3.4),(16,28),(12,28),(9.6,10.6)],lt(k,.4)); c.P([(16,3.4),(22.4,10.6),(20,28),(16,28)],k); c.P([(26,15),(30,20),(28,29),(23,29)],k); c.P([(6,17),(2,22),(4,29),(9,29)],lt(k,.25)); c.L([(12.4,10),(13.4,20)],1.2,WHITE)
@icon
def nen_copy(c): c.P([(2,7),(15,9),(15,29),(2,26)],dk(WHITE,.25)); c.P([(30,7),(17,9),(17,29),(30,26)],WHITE); c.L([(16,8.6),(16,29.4)],2.2,(150,60,110)); [c.L([(4.6,y),(12.6,y+1.2)],1.2,GREY) for y in(12,16,20)]; c.star(23.4,17.4,5.4,PINK); c.star(16,4.6,4.2,GOLD,4,.35)
@icon
def aura_reading(c): 
    for i in range(7): a=pi+pi*i/6; c.L([(16+14*cos(a)*.98,18+13*sin(a)),(16+10.6*cos(a),18+9.4*sin(a))],2,lt(PINK,.2))
    c.eye(16,19,13.6,WHITE,BLUE); c.L([(7,29),(25,29)],2,PINK)
@icon
def nen_insight(c):
    g=(255,200,50)
    for x,h in((9,9),(13.4,5),(17.8,5.4),(22,9)): c.L([(x,18),(x,h)],4.2,dk(g,.35)); c.L([(x,18),(x,h)],3,g)
    c.L([(26.4,20),(23,24)],4.2,dk(g,.35)); c.R(6.6,14.4,24.6,29,dk(g,.35),4); c.R(7.4,15,23.8,28,g,4); c.R(9,16.4,14,25,lt(g,.5),2); c.star(26.4,6,5,WHITE,4,.28); c.star(5,25,3.4,WHITE,4,.28)
@icon
def gravity_well(c): c.E(16,16,14.6,dk(PURP,.55)); c.spiral(16,16,14,1.4,2.6,PINK); c.spiral(16,16,14,1.4,2.2,lt(PURP,.3),pi); c.E(16,16,5.6,(8,4,16)); c.O(16,16,6,1.2,WHITE,200,340)

# ── Genéricos por tipo (Hatsus creados por el jugador) ──
def tipo(name,k,n):
    def f(c): c.P([(16+14.4*sin(i*pi/3),16-14.4*cos(i*pi/3)) for i in range(6)],dk(k,.5)); c.P([(16+12*sin(i*pi/3),16-12*cos(i*pi/3)) for i in range(6)],dk(k,.2)); c.star(16,16,10,lt(k,.35),n,.45); c.E(16,16,2.8,WHITE)
    I['type_'+name]=f
for n,k,p in(('enhancer',GOLD,4),('transmuter',BLUE,3),('emitter',RED,8),('conjurer',GREEN,6),('manipulator',PURP,5),('specialist',PINK,7),('unknown',GREY,4)): tipo(n,k,p)

if __name__=='__main__':
    here=os.path.dirname(os.path.abspath(__file__))
    out=sys.argv[1] if len(sys.argv)>1 else os.path.join(here,'../../src/main/resources/assets/myhunterxh/textures/gui/hatsu')
    os.makedirs(out,exist_ok=True)
    for name,f in I.items():
        c=C(); f(c); c.done().save(os.path.join(out,name+'.png'))
    print(len(I),'iconos en',os.path.normpath(out))
