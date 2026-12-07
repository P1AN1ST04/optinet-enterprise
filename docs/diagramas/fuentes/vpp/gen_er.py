"""Genera el XML (formato simple de Visual Paradigm) del diagrama ER físico desde 01_ddl.sql.
Uso: python gen_er.py <01_ddl.sql> <salida.xml>"""
import re, sys
from xml.sax.saxutils import quoteattr as qa

ddl = open(sys.argv[1], encoding='utf-8').read()
tables = {}
for m in re.finditer(r'CREATE TABLE dbo\.(\w+) \((.*?)\n\);', ddl, re.S):
    name, body = m.group(1), m.group(2)
    cols, pk, fks, uq = [], [], [], set()
    for ln in body.split('\n'):
        ln = re.sub(r'--.*', '', ln).strip().rstrip(',')
        if not ln:
            continue
        c = re.match(r'CONSTRAINT \w+ PRIMARY KEY \(([^)]*)\)', ln)
        if c:
            pk += [x.strip() for x in c.group(1).split(',')]; continue
        c = re.match(r'CONSTRAINT (\w+) FOREIGN KEY \((\w+)\) REFERENCES dbo\.(\w+) \((\w+)\)', ln)
        if c:
            fks.append((c.group(1), c.group(2), c.group(3))); continue
        c = re.match(r'CONSTRAINT \w+ UNIQUE \(([^)]*)\)', ln)
        if c:
            cs = [x.strip() for x in c.group(1).split(',')]
            if len(cs) == 1:
                uq.add(cs[0])
            continue
        if ln.startswith('CONSTRAINT'):
            continue
        c = re.match(r'(\w+)\s+(\w+)(?:\(([^)]*)\))?(\s+IDENTITY\([^)]*\))?(.*?)\b(NOT NULL|NULL)', ln)
        if c:
            inline_pk = 'PRIMARY KEY' in ln
            inline_uq = re.search(r'\bUNIQUE\b', ln) is not None
            cols.append(dict(name=c.group(1), type=c.group(2).upper(), args=c.group(3),
                             identity=bool(c.group(4)), notnull=c.group(6) == 'NOT NULL'))
            if inline_pk:
                pk.append(c.group(1))
            if inline_uq:
                uq.add(c.group(1))
    tables[name] = dict(cols=cols, pk=pk, fks=fks, uq=uq)

# Códigos internos de tipo de columna de VP (genéricos), comprobados exportando el proyecto
CODE = {'BIT': 1, 'FLOAT': 4, 'REAL': 5, 'TINYINT': 7, 'SMALLINT': 8, 'INT': 9, 'INTEGER': 9,
        'DECIMAL': 11, 'NUMERIC': 15, 'BIGINT': 16, 'DATE': 17, 'TIME': 19, 'DATETIME2': 20,
        'DATETIME': 20, 'SMALLDATETIME': 20, 'VARCHAR': 27, 'NVARCHAR': 27, 'CHAR': 31, 'NCHAR': 31,
        'VARBINARY': 40, 'BINARY': 39}

def tipo_texto(c):
    t = c['type'] + (f"({c['args']})" if c['args'] else '')
    return t + (' IDENTITY' if c['identity'] else '')

out = ['<?xml version="1.0" encoding="UTF-8"?>',
       '<Project Name="OptiNet" UmlVersion="2.x" Xml_structure="simple">', '<Models>']
for t, d in tables.items():
    out.append(f'<DBTable Id="t_{t}" Name="{t}"><ModelChildren>')
    for c in d['cols']:
        code = CODE.get(c['type'])
        if code is None:
            raise SystemExit(f'tipo sin mapear: {t}.{c["name"]} {c["type"]}')
        length, scale = 0, 0
        if c['args']:
            a = [x.strip() for x in c['args'].split(',')]
            if a[0].upper() == 'MAX':
                code = 34 if c['type'] in ('VARCHAR', 'NVARCHAR') else 23  # clob / blob
            elif c['type'] in ('DATETIME2', 'TIME'):
                pass  # precisión fraccional: no aplica como longitud
            else:
                length = int(a[0])
                if len(a) > 1:
                    scale = int(a[1])
        attrs = [f'Id="c_{t}_{c["name"]}"', f'Name="{c["name"]}"', f'Type_internalValue="{code}"',
                 f'TypeName={qa(tipo_texto(c))}', f'Nullable="{"false" if c["notnull"] else "true"}"']
        if length:
            attrs.append(f'Length="{length}"')
        if scale:
            attrs.append(f'Scale="{scale}"')
        if c['name'] in d['pk']:
            attrs.append('PrimaryKey="true"')
        if c['name'] in d['uq']:
            attrs.append('Unique="true"')
        if c['identity']:
            attrs.append('IdGenerator="identity"')
        out.append(f'<DBColumn {" ".join(attrs)}/>')
    out.append('</ModelChildren></DBTable>')
out.append('<ModelRelationshipContainer Id="rcER" Name="relationships"><ModelChildren>')
fk_list = []
for t, d in tables.items():
    for fkname, col, ref in d['fks']:
        fid = f'fk_{fkname}'
        fk_list.append((fid, ref, t))
        out.append(f'<DBForeignKey Id="{fid}" Name="{fkname}" From="t_{ref}" To="t_{t}"/>')
out.append('</ModelChildren></ModelRelationshipContainer>')
out.append('</Models>')

# Distribución en cuadrícula, en el orden del DDL (las tablas padre primero)
CH, ROW, HEAD = 6.9, 19, 30
names = list(tables)
PER_ROW = 5
widths = {}
for t, d in tables.items():
    w = max(len(t) * 7.5, max(len(c['name']) + len(tipo_texto(c)) + 4 for c in d['cols']) * CH + 40)
    widths[t] = int(w)
heights = {t: HEAD + ROW * len(d['cols']) + 8 for t, d in tables.items()}
out.append('<Diagrams><ERDiagram Id="dER" Name="Diagrama ER físico - OptiNetDB"><Shapes>')
GRID = [['Rol', 'Usuario', 'Cuadrilla', 'Region'],
        ['LogAcceso', 'Ticket', 'OrdenTrabajo', 'Nodo'],
        ['Auditoria', 'ParametroSLA', 'MovimientoInventario', 'Repuesto']]
assert sorted(sum(GRID, [])) == sorted(names), set(names) ^ set(sum(GRID, []))
colw = [max(widths[f[i]] for f in GRID) for i in range(4)]
y = 40
for fila in GRID:
    x = 40
    for i, t in enumerate(fila):
        w, h = widths[t], heights[t]
        xx = x + (colw[i] - w) // 2
        out.append(f'<DBTable Id="s_{t}" Model="t_{t}" MetaModelElement="t_{t}" Name="{t}" X="{xx}" Y="{y}" '
                   f'Width="{w}" Height="{h}"><Caption Height="20" Side="None" Visible="true" Width="{w}" X="0" Y="0"/></DBTable>')
        x += colw[i] + 140
    y += max(heights[t] for t in fila) + 110
out.append('</Shapes><Connectors>')
for fid, ref, t in fk_list:
    out.append(f'<DBForeignKey Id="s{fid}" Model="{fid}" MetaModelElement="{fid}" From="s_{ref}" To="s_{t}"/>')
out.append('</Connectors></ERDiagram></Diagrams></Project>')
open(sys.argv[2], 'w', encoding='utf-8').write('\n'.join(out))
print(len(tables), 'tablas', len(fk_list), 'FK', sum(len(d['cols']) for d in tables.values()), 'columnas')
