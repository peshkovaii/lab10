from pathlib import Path
from xml.sax.saxutils import escape
import subprocess
root=Path(__file__).resolve().parents[1]
svg=['<svg xmlns="http://www.w3.org/2000/svg" width="1160" height="920" viewBox="0 0 1160 920"><defs><marker id="arrow" markerWidth="9" markerHeight="7" refX="8" refY="3.5" orient="auto-start-reverse"><path d="M0,0 L8,3.5 L0,7 Z" fill="#263747"/></marker></defs><rect width="100%" height="100%" fill="white"/>']
def line(x,y,x2,y2,dash=False,arrow=False):
    svg.append(f'<line x1="{x}" y1="{y}" x2="{x2}" y2="{y2}" stroke="#263747" stroke-width="1.5"'+(' stroke-dasharray="6 5"' if dash else '')+(' marker-end="url(#arrow)"' if arrow else '')+'/>')
def rect(x,y,w,h,fill='none',stroke='#263747'):
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{fill}" stroke="{stroke}" stroke-width="1.4"/>')
def text(x,y,t,size=16,align='start',weight='normal'):
    svg.append(f'<text x="{x}" y="{y}" font-family="DejaVu Sans" font-size="{size}" text-anchor="{align}" font-weight="{weight}" fill="#172a39">{escape(t)}</text>')
def msg(x,y,x2,t,dash=False):
    line(x,y,x2,y,dash,True);text((x+x2)/2,y-9,t,15,'middle')
def actor(x):
    svg.append(f'<circle cx="{x}" cy="75" r="13" fill="white" stroke="#263747" stroke-width="1.7"/>')
    line(x,88,x,115);line(x-20,97,x+20,97);line(x,115,x-17,133);line(x,115,x+17,133)
    text(x,154,'Студент',15,'middle')
def part(x,y,w,t):
    rect(x-w/2,y,w,42,'#eaf1f7');text(x,y+26,t,15,'middle')
def frame(x,y,w,h,guard):
    rect(x,y,w,h);rect(x,y,44,24,'#edf4fb');text(x+9,y+17,'alt',14,weight='bold');text(x+175,y+17,guard,14)
def selfmsg(x,y,t):
    line(x,y,x+77,y);line(x+77,y,x+77,y+22);line(x+77,y+22,x,y+22,False,True);text(x+85,y+16,t,14)
text(580,35,'UC6 — Записаться на учебный курс',23,'middle','bold')
actor(130);part(390,104,210,'student : Student');part(690,104,210,'course : Course')
for x in [130,390,690]:line(x,160,x,872,True)
rect(385,184,10,657,'#dbe9f5');rect(685,240,10,544,'#dbe9f5')
msg(130,192,385,'enrollIn(course)');msg(395,248,685,'enroll(student)');selfmsg(695,285,'hasEnrollment(student)')
frame(235,335,865,455,'[Студент уже записан]')
msg(685,390,395,'ALREADY_ENROLLED',True)
line(235,424,1100,424,True);text(415,443,'[Студент ещё не записан]',14)
selfmsg(695,465,'hasCapacity()')
frame(275,518,790,252,'[Нет свободных мест]')
msg(685,565,395,'NO_PLACES',True)
line(275,601,1065,601,True);text(415,620,'[Есть свободное место]',14)
part(950,649,202,'enrollment : Enrollment')
msg(695,670,849,'Enrollment(student)')
line(950,691,950,872,True)
msg(685,730,395,'SUCCESS',True)
msg(385,825,130,'EnrollmentResult',True)
svg.append('</svg>')
p=root/'images/sequence.svg';p.write_text(''.join(svg),encoding='utf-8')
subprocess.run(['inkscape',str(p),'--export-filename='+str(root/'images/sequence.png')],check=True)
