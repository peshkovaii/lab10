"""Generate SVG/PNG previews with Graphviz. Editable source models are in uml/*.puml."""
from pathlib import Path
import re, subprocess, html
ROOT=Path(__file__).resolve().parents[1]
U=ROOT/'uml'
I=ROOT/'images'
I.mkdir(exist_ok=True)
def write(name,dot):
    p=U/(name+'.dot');p.write_text(dot,encoding='utf-8')
    for fmt in ('svg','png'):
        subprocess.run(['dot','-T'+fmt,str(p),'-o',str(I/(name+'.'+fmt))],check=True)
header='digraph G { graph [bgcolor="white",fontname="DejaVu Sans",fontsize=20,pad=.3,nodesep=.5,ranksep=.8,labelloc=t]; node [fontname="DejaVu Sans",fontsize=11,color="#34495e"]; edge [fontname="DejaVu Sans",fontsize=10,color="#34495e",arrowsize=.8];'
def classes(name):
    t=(U/(name+'.puml')).read_text(encoding='utf-8')
    lines=[header, 'graph [rankdir=TB, label="'+re.search(r'^title (.+)$',t,re.M)[1]+'"]; node [shape=plain];']
    for kind,cl,body in re.findall(r'(?m)^(abstract class|class|enum) (\w+) \{\n(.*?)^\}',t,re.S):
        head=html.escape(cl)
        if kind=='abstract class': head='<I>'+head+'</I>'
        if kind=='enum':head='«enumeration»<BR/>'+head
        parts=[[],[]]
        for x in body.strip().splitlines():
            x=x.strip()
            if not x:continue
            if kind=='enum' or '(' not in x: parts[0].append(x)
            else:parts[1].append(x)
        row=lambda xs: '<TR><TD ALIGN="LEFT" BALIGN="LEFT">'+'<BR ALIGN="LEFT"/>'.join(html.escape(x) for x in xs)+'</TD></TR>'
        lab='<TABLE BORDER="1" CELLBORDER="1" CELLSPACING="0" CELLPADDING="6" COLOR="#34495e"><TR><TD BGCOLOR="#eaf1f7"><B>'+head+'</B></TD></TR>'+''.join(row(xs) for xs in parts if xs)+'</TABLE>'
        lines.append(f'{cl} [label=<{lab}>];')
    for x in t.splitlines():
        m=re.fullmatch(r'(\w+) <\|-- (\w+)',x)
        if m:
            lines.append(f'{m[1]} -> {m[2]} [dir=back,arrowtail=empty,weight=4];')
            continue
        m=re.fullmatch(r'(\w+) "([^"]+)" (o--|\*--|-->|--) "([^"]+)" (\w+) : (.+)',x)
        if m:
            a,l,typ,r,b,desc=m.groups()
            arrow={'o--':'dir=back,arrowtail=odiamond','*--':'dir=back,arrowtail=diamond','-->':'arrowhead=vee','--':'dir=none'}[typ]
            ports={('Faculty','Dean'):'tailport=w,headport=e,',('Faculty','Institute'):'tailport=s,headport=n,',('Participation','ResearchAssociate'):'tailport=w,headport=ne,',('Institute','ResearchAssociate'):'tailport=w,headport=e,'}.get((a,b),'')
            lines.append(f'{a} -> {b} [{ports}{arrow},taillabel="{l}",headlabel="{r}",label="{desc}",labeldistance=1.5,constraint=false];')
            continue
        m=re.fullmatch(r'(\w+) \.\.> (\w+)(?: : (.+))?',x)
        if m:
            lines.append(f'{m[1]} -> {m[2]} [style=dashed,arrowhead=vee,constraint=false];')
    lines.append('Faculty -> Institute [style=invis]; Institute -> Course [style=invis]; Course -> Student [style=invis]; Project -> Participation [style=invis];')
    if name=='class-after': lines.append('Course -> Enrollment [style=invis]; Enrollment -> Student [style=invis];')
    lines.append('}')
    write(name,'\n'.join(lines))
classes('class-before')
classes('class-after')
write('use-case', header+'''
graph [label="Диаграмма прецедентов",rankdir=LR];
node [shape=box,style=filled,fillcolor="#f4f7fa"];
research [label="«actor»\nНаучный сотрудник"]; lecturer [label="«actor»\nПреподаватель"]; dean [label="«actor»\nДекан"]; student [label="«actor»\nСтудент"];
{rank=same;research;lecturer;dean;student;}
lecturer -> research [arrowhead=empty,constraint=false];
dean -> lecturer [arrowhead=empty,constraint=false];
subgraph cluster_system {
 label="Университетская информационная система"; color="#34495e"; style=rounded; fontname="DejaVu Sans"; fontsize=14;
 node [shape=ellipse,fillcolor="#edf4fb",width=3.5,height=.62];
 uc1 [label="UC1. Добавить подразделение"];
 uc2 [label="UC2. Добавить научного сотрудника"];
 uc3 [label="UC3. Просмотреть состав подразделения"];
 uc4 [label="UC4. Создать учебный курс"];
 uc5 [label="UC5. Участвовать в научном проекте"];
 uc6 [label="UC6. Записаться на учебный курс"];
 {rank=same;uc1;uc2;uc3;uc4;uc5;uc6;}
 uc5 -> uc4 -> uc1 -> uc2 -> uc3 -> uc6 [style=invis];
}
research -> uc5 [dir=none]; lecturer -> uc4 [dir=none]; dean -> uc1 [dir=none]; dean -> uc2 [dir=none]; dean -> uc3 [dir=none]; student -> uc6 [dir=none];
}''')
write('activity',header+'''
graph [label="UC6 — Записаться на учебный курс",rankdir=TB];
node [shape=box,style="rounded,filled",fillcolor="#edf4fb",margin=".2,.12"];
start [shape=circle,label="",width=.22,fixedsize=true,fillcolor="#263747",style=filled];
choose [label="Студент выбирает курс"];
request [label="Запросить запись на курс"];
already [shape=diamond,label="Студент уже записан?",style=filled,fillcolor="#fff3d6"];
space [shape=diamond,label="Есть свободное место?",style=filled,fillcolor="#fff3d6"];
duplicate [label="Вернуть ALREADY_ENROLLED"];
full [label="Вернуть NO_PLACES"];
create [label="Создать Enrollment"];
add [label="Добавить запись в список курса"];
success [label="Вернуть SUCCESS"];
merge [shape=diamond,label="",height=.23,width=.38,fixedsize=true,style=filled,fillcolor="white"];
result [label="Показать результат записи"];
end [shape=doublecircle,label="",width=.24,fixedsize=true,fillcolor="#263747",style=filled];
start->choose->request->already;
already->duplicate [label="да"]; already->space [label="нет"];
space->create [label="да"]; space->full [label="нет"]; create->add->success;
duplicate->merge; full->merge;success->merge;merge->result->end;
}''')
