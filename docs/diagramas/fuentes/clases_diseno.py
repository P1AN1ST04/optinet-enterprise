import html
def box(name, stereo=None, attrs=(), ops=(), fill="#F4F7FB", italic=False):
    e=html.escape
    title = f'<I>{e(name)}</I>' if italic else f'<B>{e(name)}</B>'
    head = (f'<FONT POINT-SIZE="9"><I>«{e(stereo)}»</I></FONT><BR/>' if stereo else '') + title
    rows=[f'<TR><TD BGCOLOR="#DCE6F2" ALIGN="CENTER">{head}</TD></TR>']
    if attrs: rows.append('<TR><TD ALIGN="LEFT" BALIGN="LEFT">'+'<BR/>'.join(e(a) for a in attrs)+'</TD></TR>')
    rows.append('<TR><TD ALIGN="LEFT" BALIGN="LEFT">'+('<BR/>'.join(e(o) for o in ops) if ops else ' ')+'</TD></TR>')
    return f'<<TABLE BORDER="1" CELLBORDER="1" CELLSPACING="0" CELLPADDING="4" COLOR="#2F3B52" BGCOLOR="{fill}">'+''.join(rows)+'</TABLE>>'

mods = [
 ("Login", "LoginController", ["- onIngresar()"],
  "AuthService", ["+ COSTO_BCRYPT : int = 12"], ["+ autenticar(usuario, clave) : ResultadoLogin","+ cerrarSesion()","+ generarHash(clave) : String"],
  "UsuarioDAO", ["+ buscarPorNombreUsuario(n) : Optional<Usuario>","+ registrarIntento(n, ok, equipo) : EstadoCuenta"], "UsuarioDAOImpl"),
 ("Nodos", "NodosController", ["- onFiltrar()","- onGuardar()","- onDarDeBaja()"],
  "NodoService", [], ["+ buscar(texto, idRegion, tecnologia) : List<Nodo>","+ guardar(nodo, usuario)","+ darDeBaja(nodo, usuario)","+ puedeEditar(usuario) : boolean"],
  "NodoDAO", ["+ listar(...) : List<Nodo>","+ insertar(n) / actualizar(n)","+ darDeBaja(idNodo)","+ existeCodigo(codigo, idExcluido) : boolean","+ contarOrdenesAbiertas(idNodo) : int"], "NodoDAOImpl"),
 ("OT", "OrdenesTrabajoController", ["- onCrear()","- onAsignar()","- onIniciar() / onEspera()","- onCerrar()"],
  "OrdenTrabajoService", [], ["+ crear(codNodo, tipo, prioridad, desc, cuadrilla, u) : int","+ asignarCuadrilla(ot, cuadrilla, u)","+ cambiarEstado(ot, nuevoEstado, u)","+ cerrar(ot, diagnostico, u)","+ estadoSLA(ot) : EstadoSLA"],
  "OrdenTrabajoDAO", ["+ listar(estado, soloAbiertas, idCuadrilla)","+ crear(ot, idUsuario) : int","+ asignarCuadrilla(idOT, idCuadrilla)","+ cambiarEstado(idOT, estado)","+ cerrar(idOT, idSupervisor, diagnostico)"], "OrdenTrabajoDAOImpl"),
 ("Inventario", "InventarioController", ["- onFiltrar()","- onRegistrar()"],
  "InventarioService", ["- MAX_POR_MOVIMIENTO : int = 1000"], ["+ buscar(texto, familia) : List<Repuesto>","+ registrarSalida(rep, cant, ot, serie, lote, obs, u) : int","+ registrarEntrada(rep, cant, guia, lote, obs, u) : int"],
  "RepuestoDAO", ["+ listar(texto, familia)","+ registrarSalida(...) : int","+ registrarEntrada(...) : int","+ listarMovimientos(idRepuesto, limite)"], "RepuestoDAOImpl"),
 ("Tickets", "TicketsController", ["- onRegistrar()","- onGenerarOT()"],
  "TicketService", [], ["+ registrar(codNodo, titulo, desc, severidad, u) : int","+ cambiarEstado(t, estado, u)","+ generarOrden(t, cuadrilla, u) : int","+ estadoSLA(t) : EstadoSLA"],
  "TicketDAO", ["+ listar(severidad, soloAbiertos)","+ registrar(...) : int","+ cambiarEstado(idTicket, estado)"], "TicketDAOImpl"),
 ("Auditoria", "AuditoriaController", ["- onDesbloquear()"],
  "AuditoriaService", [], ["+ listar(tabla, u) : List<RegistroAuditoria>","+ mttrPromedioHoras() : BigDecimal","+ desbloquear(bloqueado, u)"],
  "AuditoriaDAO", ["+ listar(tabla, limite)","+ mttrPromedioHoras() : BigDecimal","+ listarBloqueados()","+ desbloquear(idUsuario)"], "AuditoriaDAOImpl"),
]
o=['digraph G {','graph [rankdir=LR, fontname="DejaVu Sans", fontsize=16, labelloc=t, label="Diagrama de clases de diseño — Controlador → Servicio → Interfaz DAO (implementaciones en datos.impl vía ConexionBD)\\n ", nodesep=0.25, ranksep=0.55, dpi=150, newrank=true];',
   'node [shape=plain, fontname="DejaVu Sans", fontsize=10];','edge [color="#2F3B52", fontname="DejaVu Sans", fontsize=9, arrowhead=vee];']
cl={"c":[], "s":[], "i":[], "m":[]}
for key,c,cops,s,sat,sops,i,iops,m in mods:
    o.append(f'{c} [label={box(c,"controller JavaFX",(),cops,"#E6EEF9")}];')
    o.append(f'{s} [label={box(s,"service",sat,sops,"#FFF4E0")}];')
    o.append(f'{i} [label={box(i,"interface",(),iops+["", "realizada por "+m+" (datos.impl)"],"#F3E8F7",italic=True)}];')
    o.append(f'{c} -> {s};'); o.append(f'{s} -> {i} [label=" usa"];')
    o.append(f'{i} -> ConexionBD [style=dashed, arrowhead=empty, label=""];' if False else f'{i} -> ConexionBD [style=dashed];')
    cl["c"].append(c); cl["s"].append(s); cl["i"].append(i); cl["m"].append(m)
o.append('InventarioService -> OrdenTrabajoDAO [label=" usa", constraint=false];')
o.append('TicketService -> OrdenTrabajoDAO [label=" usa", constraint=false];')
o.append(f'ConexionBD [label={box("ConexionBD","final",["- pool : HikariDataSource {static}"],["+ obtener() : Connection {static}","+ setUsuarioApp(nombre) {static}","+ cerrar() {static}"],"#F3E8F7")}];')
o.append(f'Sesion [label={box("Sesion","final",["- usuarioActual : Usuario {static}"],["~ iniciar(u : Usuario)","+ cerrar()","+ usuarioRequerido() : Usuario","+ puedeAcceder(m : Modulo) : boolean"],"#FFF4E0")}];')
o.append(f'ResultadoLogin [label={box("ResultadoLogin","record",["tipo : Tipo","usuario : Usuario","mensaje : String"],["+ esExitoso() : boolean"],"#FFF4E0")}];')
o.append(f'NegocioException [label={box("NegocioException","exception",[],["+ desde(e : SQLException) {static}"],"#FFF4E0")}];')
o.append(f'PrincipalController [label={box("PrincipalController","controller JavaFX",["- botones : Map<Modulo, Button>"],["+ initialize()","- abrirModulo(m : Modulo)","- onCerrarSesion()"],"#E6EEF9")}];')
o.append(f'Navegacion [label={box("Navegacion","utilitaria",[],["~ cargar(vista) : Parent","~ cambiarEscena(...)","~ mostrarError(msg, e)"],"#E6EEF9")}];')
o.append('AuthService -> Sesion [style=dashed, label=" iniciar()"];')
o.append('AuthService -> ResultadoLogin [style=dashed, label=" «crea»"];')
o.append('Sesion -> ConexionBD [style=dashed, label=" setUsuarioApp()", constraint=false];')
o.append('PrincipalController -> Sesion [style=dashed, label=" puedeAcceder()"];')
o.append('LoginController -> Navegacion [style=dashed, constraint=false];')
o.append('PrincipalController -> Navegacion [style=dashed];')
o.append('OrdenTrabajoService -> NegocioException [style=dashed, label=" «lanza»", constraint=false];')
o.append('{rank=same; '+'; '.join(cl["c"]+["PrincipalController","Navegacion"])+'}')
o.append('{rank=same; '+'; '.join(cl["s"]+["Sesion","ResultadoLogin","NegocioException"])+'}')
o.append('{rank=same; '+'; '.join(cl["i"])+'}')

o.append('}')
open('03_clases_diseno.dot','w').write('\n'.join(o))
