#!/usr/bin/env python3
"""Illustrate the real MonitorLayout rectangles with synthetic imagery; not a device screenshot."""
import json,pathlib,subprocess,os
from PIL import Image,ImageDraw,ImageFont
root=pathlib.Path(__file__).resolve().parents[1]
chain=pathlib.Path(os.environ.get('TOOLCHAIN',root/'build/toolchain'))
subprocess.run(['java','-jar',str(chain/'ecj.jar'),'-1.8','-cp',str(root/'build/tests'),'-d',str(root/'build/tests'),str(root/'tools/LayoutPreview.java')],check=True)
font_path='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
def font(n):return ImageFont.truetype(font_path,n)
for aw,ah,suffix in [(4,3,''),(16,9,'-16x9')]:
    p=json.loads(subprocess.check_output(['java','-cp',str(root/'build/tests'),'art.photoui.companion.LayoutPreview',str(aw),str(ah)]))
    canvas=Image.new('RGB',(1520,776),'#070d11');screen=Image.new('RGB',(1520,720),'black');d=ImageDraw.Draw(screen)
    video=p['video'];vw,vh=video[2]-video[0],video[3]-video[1]
    scene=Image.new('RGB',(vw,vh),'#293b50');s=ImageDraw.Draw(scene)
    for x in range(0,vw,40):s.line((x,0,x,vh),fill='#3d5166')
    for y in range(0,vh,40):s.line((0,y,vw,y),fill='#3d5166')
    for x,y,r,col in [(vw//2,vh//2,30,'#e2b861'),(vw//3,vh//3,48,'#75cabc'),(vw*3//4,vh*2//3,60,'#c099e4')]:s.ellipse((x-r,y-r,x+r,y+r),outline=col,width=4)
    s.text((14,12),'Full camera frame',font=font(24),fill='#dce6f0')
    screen.paste(scene,(video[0],video[1]));d=ImageDraw.Draw(screen)
    for key in ('left','right','scope'):
        if p[key]:d.rounded_rectangle(p[key],radius=20,fill='#112726',outline='#426c66',width=2)
    l=p['left'];d.text(((l[0]+l[2])/2,l[1]+2),'HDMI',font=font(22),fill='white',anchor='mt')
    def card(rect,label):
        d.rounded_rectangle(rect,radius=15,fill='#173633',outline='#548a80',width=2);d.text(((rect[0]+rect[2])/2,(rect[1]+rect[3])/2),label,font=font(20),fill='#d5ede8',anchor='mm')
    for i,label in enumerate(['Connect','Frame','Settings']):card((l[0]+8,l[1]+32+i*96,l[2]-8,l[1]+32+(i+1)*96),label)
    r=p['right'];cols=p['columns'];cw=(r[2]-r[0]-16)//cols
    for i,label in enumerate(['Focus','Light','Grid']):
        x=r[0]+8+(i%cols)*cw;y=r[1]+8+(i//cols)*96;card((x+2,y+2,x+cw-2,y+94),label)
    q=p['scope']
    if q:
        d.text((q[0]+5,q[1]+6),'Histo' if q[2]-q[0]<160 else 'Histogram',font=font(18),fill='#c9ddd7')
        for x in range(q[0]+6,q[2]-6,4):
            import math
            height=int((q[3]-q[1]-38)*(.25+.65*math.exp(-((x-q[0]-60)/55)**2)))
            d.line((x,q[3]-8,x,q[3]-8-height),fill='#8bc3b3',width=2)
    b=p['inset'];crop=p['crop']
    if b:
        source=(round(crop[0]*vw),round(crop[1]*vh),round(crop[2]*vw),round(crop[3]*vh))
        tile=scene.crop(source).resize((b[2]-b[0],b[3]-b[1]),Image.Resampling.BILINEAR);screen.paste(tile,(b[0],b[1]));d=ImageDraw.Draw(screen);d.rectangle(b,outline='#f4ce79',width=2)
        d.rectangle((video[0]+source[0],video[1]+source[1],video[0]+source[2],video[1]+source[3]),outline='#f4ce79',width=2)
        d.rectangle((b[0]+1,b[3]-30,b[2]-1,b[3]-1),fill='#0a1119');d.text((b[0]+5,b[3]-29),'Focus 2×',font=font(18),fill='white')
    canvas.paste(screen,(0,56));c=ImageDraw.Draw(canvas);c.text((12,8),'MonitorLayout preview - not an Android screenshot',font=font(24),fill='#bfd3df')
    target=root/'docs/images'/('monitor-layout-0.16.0'+suffix+'.png');canvas.save(target);print(target)
