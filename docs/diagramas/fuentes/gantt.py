import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Patch
import datetime as dt
plt.rcParams["font.family"]="DejaVu Sans"
COL={"Jafet":"#4C78A8","Walter":"#F58518","Michel":"#54A24B","Segundo":"#B279A2","Equipo":"#8C8C8C"}
# ---------- Gantt 1: ciclo completo (semanas 1-16)
acts=[ # (fase, actividad, responsable, sem_ini, sem_fin)
("Sprint 1","Kickoff, conformación del equipo y roles Scrum","Equipo",1,1),
("Sprint 1","Levantamiento de requerimientos y Product Backlog","Jafet",1,3),
("Sprint 1","Selección de arquitectura MVC y pila tecnológica","Walter",2,3),
("Sprint 2","Modelado relacional 3FN (borrador)","Michel",4,6),
("Sprint 2","Wireframes de interfaces en SceneBuilder","Michel",4,5),
("Sprint 2","Plan de sprints, cronograma y riesgos","Walter",5,6),
("Sprint 3","Diseño detallado y arquitectura preliminar","Walter",7,9),
("Sprint 3","Redacción del documento de avance parcial","Equipo",7,9),
("Sprint 4","Sustentación del avance parcial (hito)","Equipo",10,10),
("Sprint 4","Refinamiento del backlog y requerimientos","Jafet",10,12),
("Sprint 4","Revisión de arquitectura y Git Flow","Walter",11,12),
("Sprint 5","Repositorio Maven, BD (DDL, SP, triggers, seed)","Michel",14,14),
("Sprint 5","Login/RBAC, Nodos, OT, Inventario y Tickets","Michel",14,14),
("Sprint 5","Plan de pruebas y casos de prueba","Segundo",14,14),
("Sprint 5","Requerimientos 8.2 y casos de uso","Jafet",14,15),
("Sprint 5","Gantt 8.1 y documentación Scrum/Linear 8.3","Walter",14,15),
("Sprint 6","Diagramas UML de diseño (clases, secuencia, etc.)","Walter",14,15),
("Sprint 6","Pruebas JUnit, ejecución y evidencias 8.5","Segundo",14,14),
("Sprint 6",".jar, manual de instalación 8.6 y backup .bak","Segundo",14,15),
("Sprint 6","Sección 8.4 Desarrollo (implementación por capas)","Michel",14,15),
("Sprint 6","Plan de mantenimiento 8.7","Segundo",14,15),
("Sprint 6","Documento final Word + PDF","Walter",15,15),
("Sprint 6","Sustentación final (hito)","Equipo",15,16),
]
w1=dt.date(2026,8,31)
fig,ax=plt.subplots(figsize=(10.5,7.0))
n=len(acts)
sprints=[("Sprint 1",1,3),("Sprint 2",4,6),("Sprint 3",7,9),("Sprint 4",10,12),("Sprint 5",13,14),("Sprint 6",15,16)]
for i,(name,a,b) in enumerate(sprints):
    ax.axvspan(a-0.5,b+0.5,color="#F2F4F8" if i%2==0 else "white",zorder=0)
    ax.text((a+b)/2,-1.05,name,ha="center",va="center",fontsize=9.5,fontweight="bold",color="#2F3B52")
for idx,(f,act,r,a,b) in enumerate(acts):
    y=idx
    hito="(hito)" in act
    if hito:
        ax.scatter([(a+b)/2],[y],marker="D",s=110,color=COL[r],zorder=3,edgecolor="#2F3B52")
    else:
        ax.barh(y,b-a+0.8,left=a-0.4,height=0.6,color=COL[r],edgecolor="#2F3B52",linewidth=0.6,zorder=2)
ax.set_yticks(range(n)); ax.set_yticklabels([f"{a[1]}  [{a[2]}]" for a in acts],fontsize=8.8)
ax.invert_yaxis(); ax.set_ylim(n-0.4,-1.6)
ax.set_xlim(0.5,16.5); ax.set_xticks(range(1,17))
ax.set_xticklabels([f"S{k}\n{(w1+dt.timedelta(weeks=k-1)).strftime('%d/%m')}" for k in range(1,17)],fontsize=8)
ax.xaxis.tick_top()
today=14+ (dt.date(2026,12,3)-dt.date(2026,11,30)).days/7
ax.axvline(today,color="#D62728",ls="--",lw=1.2,zorder=4); ax.text(today+0.05,n-0.6,"hoy 03/12",color="#D62728",fontsize=8)
ax.grid(axis="x",color="#DDDDDD",lw=0.6,zorder=1)
for s in ["right","bottom"]: ax.spines[s].set_visible(False)
ax.legend(handles=[Patch(color=COL[k],label=k) for k in ["Jafet","Walter","Michel","Segundo","Equipo"]],loc="lower left",ncol=5,fontsize=9,frameon=False,bbox_to_anchor=(0,-0.07))
ax.set_title("Diagrama de Gantt — Ciclo 2026-II (semanas 1 a 16, sprints del avance de la Semana 10)",fontsize=12,pad=34)
plt.tight_layout(); plt.savefig("./00_gantt_ciclo.png",dpi=170); plt.close()

# ---------- Gantt 2: detalle sprints 5-6 desde Linear
import json
L=json.load(open("linear.json"))
L.sort(key=lambda t:(t["ms"],t["due"],t["id"]))
d0=dt.date(2026,11,30); d1=dt.date(2026,12,8)
fig,ax=plt.subplots(figsize=(10.5,7.6))
for i,t in enumerate(L):
    s=dt.date.fromisoformat(t["start"]); e=dt.date.fromisoformat(t["due"])
    st=t["status"]
    alpha=1.0 if st=="Done" else (0.85 if st in("In Progress","In Review") else 0.45)
    hatch=None if st in("Done","In Progress","In Review") else "//"
    ax.barh(i,(e-s).days+1,left=(s-d0).days,height=0.62,color=COL[t["who"]],alpha=alpha,hatch=hatch,edgecolor="#2F3B52",linewidth=0.6)
    if t.get("done"):
        x=(dt.date.fromisoformat(t["done"])-d0).days+0.5
        ax.scatter([x],[i],marker="v",color="black",s=28,zorder=3)
    ax.text((e-d0).days+1.08,i,st,va="center",fontsize=7.6,color="#333333")
ax.set_yticks(range(len(L))); ax.set_yticklabels([f'{t["id"]}  {t["title"]}' for t in L],fontsize=8.2)
ax.invert_yaxis()
days=[(d0+dt.timedelta(days=k)) for k in range((d1-d0).days+1)]
ax.set_xticks([k+0.5 for k in range(len(days))]); ax.set_xticklabels([d.strftime("%a\n%d/%m").replace("Mon","Lun").replace("Tue","Mar").replace("Wed","Mié").replace("Thu","Jue").replace("Fri","Vie").replace("Sat","Sáb").replace("Sun","Dom") for d in days],fontsize=8)
ax.set_xlim(0,len(days)+0.9); ax.xaxis.tick_top()
ax.axvline((dt.date(2026,12,3)-d0).days+0.95,color="#D62728",ls="--",lw=1.1); 
ax.axvline((dt.date(2026,12,3)-d0).days+1,color="#2F3B52",lw=0.8,ls=":")
ax.axvline((dt.date(2026,12,7)-d0).days+1,color="#2F3B52",lw=0.8,ls=":")
ax.text((dt.date(2026,12,3)-d0).days+1.05,len(L)-0.3,"Fin Sprint 5 (03/12)",fontsize=8)
ax.text((dt.date(2026,12,7)-d0).days+1.05,len(L)-0.3,"Entrega (07/12)",fontsize=8)
ax.grid(axis="x",color="#E2E2E2",lw=0.6)
for s in ["right","bottom"]: ax.spines[s].set_visible(False)
h=[Patch(color=COL[k],label=k) for k in ["Jafet","Walter","Michel","Segundo"]]
h+= [Patch(facecolor="white",edgecolor="#2F3B52",hatch="//",label="Backlog (pendiente)"),
     plt.Line2D([],[],marker="v",color="black",ls="",label="Fecha de cierre real")]
ax.legend(handles=h,loc="lower left",ncol=6,fontsize=8.5,frameon=False,bbox_to_anchor=(0,-0.06))
ax.set_title("Diagrama de Gantt — Detalle de los Sprints 5 y 6 (tareas OPT de Linear, estado al 03/12/2026)",fontsize=12,pad=34)
plt.tight_layout(); plt.savefig("./00_gantt_sprints_5_6.png",dpi=170); plt.close()
