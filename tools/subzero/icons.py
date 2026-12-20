import sys, os
from PIL import Image, ImageDraw
def quad(p0,c,p1,n=24):
    return [((1-t)**2*p0[0]+2*(1-t)*t*c[0]+t*t*p1[0], (1-t)**2*p0[1]+2*(1-t)*t*c[1]+t*t*p1[1]) for t in [i/n for i in range(1,n+1)]]
segs=[((54,27),(55.6,46),(57.4,50.6)),((57.4,50.6),(62,52.4),(81,54)),((81,54),(62,55.6),(57.4,57.4)),((57.4,57.4),(55.6,62),(54,81)),((54,81),(52.4,62),(50.6,57.4)),((50.6,57.4),(46,55.6),(27,54)),((27,54),(46,52.4),(50.6,50.6)),((50.6,50.6),(52.4,46),(54,27))]
pts=[(54,27)]
for a,b,c in segs: pts+=quad(a,b,c)
def render(size, round_=False):
    S=size*8
    img=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(img)
    # legacy icon: full-bleed 72/108 crop -> scale so the visible 72dp maps to the canvas
    sc=S/72.0; off=-18
    if round_: d.ellipse([0,0,S-1,S-1],fill=(0,0,0,255))
    else: d.rounded_rectangle([0,0,S-1,S-1],radius=int(S*0.22),fill=(0,0,0,255))
    d.polygon([((x+off)*sc,(y+off)*sc) for x,y in pts],fill=(255,255,255,255))
    return img.resize((size,size),Image.LANCZOS)
out=sys.argv[1]
for dens,sz in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
    for name in ["ic_launcher","ic_launcher_private"]:
        render(sz).save(f"{out}/mipmap-{dens}/{name}.png")
        render(sz,True).save(f"{out}/mipmap-{dens}/{name}_round.png")
render(512).save(sys.argv[2])
