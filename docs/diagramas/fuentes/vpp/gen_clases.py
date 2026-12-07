"""Genera XML simple de Visual Paradigm con el diagrama de clases de diseño.
Fuente: docs/diagramas/fuentes/clases_diseno.py (mismos datos)."""
import re, sys
from xml.sax.saxutils import quoteattr as q

mods = [
 ("LoginController", ["- onIngresar()"],
  "AuthService", ["+ COSTO_BCRYPT : int = 12"], ["+ autenticar(usuario : String, clave : String) : ResultadoLogin","+ cerrarSesion()","+ generarHash(clave : String) : String"],
  "UsuarioDAO", ["+ buscarPorNombreUsuario(nombre : String) : Optional<Usuario>","+ registrarIntento(nombre : String, ok : boolean, equipo : String) : EstadoCuenta"], "UsuarioDAOImpl"),
 ("NodosController", ["- onFiltrar()","- onGuardar()","- onDarDeBaja()"],
  "NodoService", [], ["+ buscar(texto : String, idRegion : Integer, tecnologia : String) : List<Nodo>","+ guardar(nodo : Nodo, usuario : Usuario)","+ darDeBaja(nodo : Nodo, usuario : Usuario)","+ puedeEditar(usuario : Usuario) : boolean"],
  "NodoDAO", ["+ listar(texto : String, idRegion : Integer, tecnologia : String) : List<Nodo>","+ insertar(n : Nodo) : int","+ actualizar(n : Nodo)","+ darDeBaja(idNodo : int)","+ existeCodigo(codigo : String, idExcluido : int) : boolean","+ contarOrdenesAbiertas(idNodo : int) : int"], "NodoDAOImpl"),
 ("OrdenesTrabajoController", ["- onCrear()","- onAsignar()","- onIniciar()","- onEspera()","- onCerrar()"],
  "OrdenTrabajoService", [], ["+ crear(codNodo : String, tipo : String, prioridad : String, desc : String, cuadrilla : Cuadrilla, u : Usuario) : int","+ asignarCuadrilla(ot : OrdenTrabajo, cuadrilla : Cuadrilla, u : Usuario)","+ cambiarEstado(ot : OrdenTrabajo, nuevoEstado : String, u : Usuario)","+ cerrar(ot : OrdenTrabajo, diagnostico : String, u : Usuario)","+ estadoSLA(ot : OrdenTrabajo) : EstadoSLA"],
  "OrdenTrabajoDAO", ["+ listar(estado : String, soloAbiertas : boolean, idCuadrilla : Integer) : List<OrdenTrabajo>","+ crear(ot : OrdenTrabajo, idUsuario : int) : int","+ asignarCuadrilla(idOT : int, idCuadrilla : int)","+ cambiarEstado(idOT : int, estado : String)","+ cerrar(idOT : int, idSupervisor : int, diagnostico : String)"], "OrdenTrabajoDAOImpl"),
 ("InventarioController", ["- onFiltrar()","- onRegistrar()"],
  "InventarioService", ["- MAX_POR_MOVIMIENTO : int = 1000"], ["+ buscar(texto : String, familia : String) : List<Repuesto>","+ registrarSalida(rep : Repuesto, cant : int, ot : OrdenTrabajo, serie : String, lote : String, obs : String, u : Usuario) : int","+ registrarEntrada(rep : Repuesto, cant : int, guia : String, lote : String, obs : String, u : Usuario) : int"],
  "RepuestoDAO", ["+ listar(texto : String, familia : String) : List<Repuesto>","+ registrarSalida(mov : MovimientoInventario) : int","+ registrarEntrada(mov : MovimientoInventario) : int","+ listarMovimientos(idRepuesto : int, limite : int) : List<MovimientoInventario>"], "RepuestoDAOImpl"),
 ("TicketsController", ["- onRegistrar()","- onGenerarOT()"],
  "TicketService", [], ["+ registrar(codNodo : String, titulo : String, desc : String, severidad : String, u : Usuario) : int","+ cambiarEstado(t : Ticket, estado : String, u : Usuario)","+ generarOrden(t : Ticket, cuadrilla : Cuadrilla, u : Usuario) : int","+ estadoSLA(t : Ticket) : EstadoSLA"],
  "TicketDAO", ["+ listar(severidad : String, soloAbiertos : boolean) : List<Ticket>","+ registrar(t : Ticket, idUsuario : int) : int","+ cambiarEstado(idTicket : int, estado : String)"], "TicketDAOImpl"),
 ("AuditoriaController", ["- onDesbloquear()"],
  "AuditoriaService", [], ["+ listar(tabla : String, u : Usuario) : List<RegistroAuditoria>","+ mttrPromedioHoras() : BigDecimal","+ desbloquear(bloqueado : Usuario, u : Usuario)"],
  "AuditoriaDAO", ["+ listar(tabla : String, limite : int) : List<RegistroAuditoria>","+ mttrPromedioHoras() : BigDecimal","+ listarBloqueados() : List<Usuario>","+ desbloquear(idUsuario : int)"], "AuditoriaDAOImpl"),
]
extras = {
 "ConexionBD": ("final", ["- pool : HikariDataSource {static}"], ["+ obtener() : Connection {static}","+ setUsuarioApp(nombre : String) {static}","+ cerrar() {static}"]),
 "Sesion": ("final", ["- usuarioActual : Usuario {static}"], ["~ iniciar(u : Usuario)","+ cerrar()","+ usuarioRequerido() : Usuario","+ puedeAcceder(m : Modulo) : boolean"]),
 "ResultadoLogin": ("record", ["- tipo : Tipo","- usuario : Usuario","- mensaje : String"], ["+ esExitoso() : boolean"]),
 "NegocioException": ("exception", [], ["+ desde(e : SQLException) : NegocioException {static}"]),
 "PrincipalController": ("controller", ["- botones : Map<Modulo, Button>"], ["+ initialize()","- abrirModulo(m : Modulo)","- onCerrarSesion()"]),
 "Navegacion": ("utilitaria", [], ["~ cargar(vista : String) : Parent","~ cambiarEscena(vista : String)","~ mostrarError(msg : String, e : Exception)"]),
}
VIS = {"+": "public", "-": "private", "~": "package", "#": "protected"}
_n = [0]
def nid(p):
    _n[0] += 1
    return f"{p}{_n[0]:04d}"

classes = {}   # name -> dict(id, stereo, attrs, ops, impl)
def add(name, stereo, attrs, ops):
    classes[name] = dict(id=nid("c"), stereo=stereo, attrs=attrs, ops=ops)

for c, cops, s, sat, sops, i, iops, m in mods:
    add(c, "controller", [], cops)
    add(s, "service", sat, sops)
    add(i, "interface", [], iops)
    add(m, "dao", [], [])
for k, (st, a, o) in extras.items():
    add(k, st, a, o)

stereos = sorted({c["stereo"] for c in classes.values()})
st_id = {s: nid("st") for s in stereos}

def parse_attr(t):
    vis = VIS.get(t[0], "private") if t[0] in VIS else "private"
    t = t[1:].strip() if t[0] in VIS else t
    static = "{static}" in t
    t = t.replace("{static}", "").strip()
    init = None
    if "=" in t:
        t, init = [x.strip() for x in t.split("=", 1)]
    n, ty = [x.strip() for x in t.split(":", 1)]
    return vis, n, ty, init, static

def parse_op(t):
    vis = VIS[t[0]]; t = t[1:].strip()
    static = "{static}" in t
    t = t.replace("{static}", "").strip()
    m = re.match(r"(\w+)\((.*)\)\s*(?::\s*(.+))?$", t)
    n, ps, ret = m.group(1), m.group(2), m.group(3)
    params = []
    if ps.strip():
        for p in ps.split(","):
            pn, pt = [x.strip() for x in p.split(":", 1)]
            params.append((pn, pt))
    return vis, n, params, (ret or "void").strip(), static

def esc(s): return q(s)

# relaciones
rels = []  # (kind, from, to, name)
for c, cops, s, sat, sops, i, iops, m in mods:
    rels.append(("Usage", c, s, ""))
    rels.append(("Usage", s, i, "usa"))
    rels.append(("Realization", m, i, ""))
    rels.append(("Usage", m, "ConexionBD", ""))
rels += [("Usage", "InventarioService", "OrdenTrabajoDAO", "usa"),
         ("Usage", "TicketService", "OrdenTrabajoDAO", "usa"),
         ("Usage", "AuthService", "Sesion", "iniciar()"),
         ("Dependency", "AuthService", "ResultadoLogin", "«crea»"),
         ("Usage", "Sesion", "ConexionBD", "setUsuarioApp()"),
         ("Usage", "PrincipalController", "Sesion", "puedeAcceder()"),
         ("Usage", "LoginController", "Navegacion", ""),
         ("Usage", "PrincipalController", "Navegacion", ""),
         ("Dependency", "OrdenTrabajoService", "NegocioException", "«lanza»")]

# tamaños y posiciones
CH = 5.9   # ancho aprox. de un carácter (Dialog 11)
LH = 16
def size(name, c):
    lines = [name] + c["attrs"] + c["ops"]
    w = int(max(len(x) for x in lines) * CH) + 24
    w = max(w, 150)
    h = 22 + 14 + max(1, len(c["attrs"])) * LH + max(1, len(c["ops"])) * LH + 14
    return w, h

kinds = {"controller": [], "service": [], "interface": [], "dao": []}
for c, cops, s, sat, sops, i, iops, m in mods:
    for n, kind in ((c, "controller"), (s, "service"), (i, "interface"), (m, "dao")):
        kinds[kind].append(size(n, classes[n])[0])
cols = {}
xx = 40
for kind in ("controller", "service", "interface", "dao"):
    cols[kind] = xx
    xx += max(kinds[kind]) + 80
y = 40
pos = {}
for c, cops, s, sat, sops, i, iops, m in mods:
    hs = [size(n, classes[n])[1] for n in (c, s, i, m)]
    for n, kind in ((c, "controller"), (s, "service"), (i, "interface"), (m, "dao")):
        pos[n] = (cols[kind], y)
    y += max(hs) + 50
# extras abajo
x = 40
row_y = y + 20
for k in ["PrincipalController", "Navegacion", "Sesion", "ResultadoLogin", "NegocioException", "ConexionBD"]:
    pos[k] = (x, row_y)
    x += size(k, classes[k])[0] + 60
# ConexionBD a la derecha de las implementaciones, centrada
pos["ConexionBD"] = (xx + 20, 40 + (y - 40) // 2 - 60)

out = ['<?xml version="1.0" encoding="UTF-8"?>',
       '<Project Name="OptiNet" UmlVersion="2.x" Xml_structure="simple">', '<Models>']
for s, i in st_id.items():
    out.append(f'<Stereotype Id="{i}" Name={esc(s)} BaseType="Class"/>')
out.append(f'<Package Id="{nid("p")}" Name="Diseño OptiNet"><ModelChildren>')
for name, c in classes.items():
    out.append(f'<Class Id="{c["id"]}" Name={esc(name)} Visibility="public"'
               + (' Abstract="true"' if c["stereo"] == "interface" else '') + '>')
    out.append(f'<Stereotypes><Stereotype Idref="{st_id[c["stereo"]]}" Name={esc(c["stereo"])}/></Stereotypes>')
    out.append('<ModelChildren>')
    for a in c["attrs"]:
        vis, n, ty, init, static = parse_attr(a)
        out.append(f'<Attribute Id="{nid("a")}" Name={esc(n)} Type={esc(ty)} Visibility="{vis}"'
                   + (f' InitialValue={esc(init)}' if init else '')
                   + (' Scope="classifier"' if static else '') + '/>')
    for o in c["ops"]:
        vis, n, params, ret, static = parse_op(o)
        out.append(f'<Operation Id="{nid("o")}" Name={esc(n)} ReturnType={esc(ret)} Visibility="{vis}"'
                   + (' Scope="classifier"' if static else '') + '>')
        if params:
            out.append('<ModelChildren>')
            for pn, pt in params:
                out.append(f'<Parameter Id="{nid("pa")}" Name={esc(pn)} Type={esc(pt)} Direction="in"/>')
            out.append('</ModelChildren>')
        out.append('</Operation>')
    out.append('</ModelChildren></Class>')
out.append('</ModelChildren></Package>')
out.append(f'<ModelRelationshipContainer Id="{nid("rc")}" Name="relationships"><ModelChildren>')
rel_ids = []
for kind, a, b, n in rels:
    rid = nid("r")
    rel_ids.append(rid)
    out.append(f'<{kind} Id="{rid}" Name={esc(n)} From="{classes[a]["id"]}" To="{classes[b]["id"]}"/>')
out.append('</ModelChildren></ModelRelationshipContainer>')
out.append('</Models><Diagrams>')
out.append(f'<ClassDiagram Id="{nid("d")}" Name="Diagrama de clases de diseño" ConnectorStyle="3"><Shapes>')
shape_id = {}
for name, c in classes.items():
    w, h = size(name, c)
    x0, y0 = pos[name]
    sid = nid("s"); shape_id[name] = sid
    out.append(f'<Class Id="{sid}" Model="{c["id"]}" MetaModelElement="{c["id"]}" Name={esc(name)} X="{x0}" Y="{y0}" Width="{w}" Height="{h}">'
               f'<Caption Height="34" Side="None" Visible="true" Width="{w}" X="0" Y="0"/></Class>')
out.append('</Shapes><Connectors>')
for (kind, a, b, n), rid in zip(rels, rel_ids):
    out.append(f'<{kind} Id="{nid("sc")}" Model="{rid}" MetaModelElement="{rid}" From="{shape_id[a]}" To="{shape_id[b]}"/>')
out.append('</Connectors></ClassDiagram></Diagrams></Project>')
open(sys.argv[1], "w", encoding="utf-8").write("\n".join(out))
print(len(classes), "clases,", len(rels), "relaciones")
