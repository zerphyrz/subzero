import sys, os
from PIL import Image, ImageDraw, ImageFont
sys.path.insert(0, os.path.dirname(sys.argv[0]))
FONT="/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"
def quad(p0,c,p1,n=24):
    return [((1-t)**2*p0[0]+2*(1-t)*t*c[0]+t*t*p1[0], (1-t)**2*p0[1]+2*(1-t)*t*c[1]+t*t*p1[1]) for t in [i/n for i in range(1,n+1)]]
segs=[((54,27),(55.6,46),(57.4,50.6)),((57.4,50.6),(62,52.4),(81,54)),((81,54),(62,55.6),(57.4,57.4)),((57.4,57.4),(55.6,62),(54,81)),((54,81),(52.4,62),(50.6,57.4)),((50.6,57.4),(46,55.6),(27,54)),((27,54),(46,52.4),(50.6,50.6)),((50.6,50.6),(52.4,46),(54,27))]
pts=[(54,27)]
for a,b,c in segs: pts+=quad(a,b,c)
def icon(S):
    img=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.rounded_rectangle([0,0,S-1,S-1],radius=int(S*0.24),fill=(0,0,0,255))
    sc=S/72.0
    d.polygon([((x-18)*sc,(y-18)*sc) for x,y in pts],fill=(255,255,255,255))
    return img
def text(h, color, w=None):
    f=ImageFont.truetype(FONT, int(h*0.82))
    bbox=f.getbbox("Subzero")
    tw=bbox[2]-bbox[0]; W=w or tw+int(h*0.1)
    img=Image.new("RGBA",(W,h),(0,0,0,0)); d=ImageDraw.Draw(img)
    d.text((-bbox[0], (h-(bbox[3]-bbox[1]))//2-bbox[1]), "Subzero", font=f, fill=color)
    return img
def wordmark(W,H,color):
    S=H*8; img=Image.new("RGBA",(W*8,S),(0,0,0,0))
    ic=icon(S); img.paste(ic,(0,0),ic)
    t=text(int(S*0.62),color); img.paste(t,(int(S*1.25),(S-t.size[1])//2),t)
    return img.resize((W,H),Image.LANCZOS)
DARK=(20,20,20,255); WHITE=(255,255,255,255)
for dens,(w,h) in {"mdpi":(434,80),"hdpi":(651,120),"xhdpi":(868,160),"xxhdpi":(1302,240),"xxxhdpi":(1736,320),"nodpi":(1736,320)}.items():
    wordmark(w,h,DARK).save(f"drawable-{dens}/ic_logo_wordmark_normal.png")
    wordmark(w,h,WHITE).save(f"drawable-{dens}/ic_logo_wordmark_private.png")
ic=icon(320*8).resize((320,320),Image.LANCZOS); ic.save("drawable-nodpi/ic_wordmark_logo.png")
def textimg(color):
    t=text(134*8,color); return t.resize((t.size[0]//8,134),Image.LANCZOS)
textimg(DARK).save("drawable-nodpi/ic_wordmark_text_normal.png")
os.makedirs("drawable-night-nodpi",exist_ok=True)
textimg(WHITE).save("drawable-night-nodpi/ic_wordmark_text_normal.png")
textimg(WHITE).save("drawable-nodpi/ic_wordmark_text_private.png")
wordmark(1736,320,WHITE).save(sys.argv[1])
