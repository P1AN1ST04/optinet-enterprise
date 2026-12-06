import re, sys
ddl = open(sys.argv[1], encoding='utf-8').read()
tables = {}
for m in re.finditer(r'CREATE TABLE dbo\.(\w+) \((.*?)\n\);', ddl, re.S):
    name, body = m.group(1), m.group(2)
    cols, pk, fks, uq = [], set(), {}, set()
    for ln in body.split('\n'):
        ln = re.sub(r'--.*', '', ln).strip().rstrip(',')
        if not ln: continue
        c = re.match(r'CONSTRAINT \w+ PRIMARY KEY \(([^)]*)\)', ln)
        if c: pk |= {x.strip() for x in c.group(1).split(',')}; continue
        c = re.match(r'CONSTRAINT \w+ FOREIGN KEY \((\w+)\) REFERENCES dbo\.(\w+) \((\w+)\)', ln)
        if c: fks.setdefault(c.group(1), []).append(c.group(2)); continue
        c = re.match(r'CONSTRAINT \w+ UNIQUE \(([^)]*)\)', ln)
        if c: uq |= {x.strip() for x in c.group(1).split(',')}; continue
        if ln.startswith('CONSTRAINT'): continue
        c = re.match(r'(\w+)\s+(\w+(?:\([^)]*\))?)(\s+IDENTITY\([^)]*\))?\s+(NOT NULL|NULL)', ln)
        if c: cols.append((c.group(1), c.group(2) + (' IDENTITY' if c.group(3) else ''), c.group(4) == 'NOT NULL'))
    tables[name] = (cols, pk, fks, uq)
out = ['digraph ER {', 'graph [rankdir=TB, splines=ortho, nodesep=0.5, ranksep=1.1, fontname="Helvetica", pad=0.3, dpi=200];',
       'node [shape=plain, fontname="Helvetica", fontsize=10];', 'edge [arrowhead=crow, arrowtail=tee, dir=both, color="#555555"];']
for t, (cols, pk, fks, uq) in tables.items():
    rows = [f'<tr><td bgcolor="#1F3A5F" colspan="3"><font color="white"><b>{t}</b></font></td></tr>']
    for c, ty, nn in cols:
        key = ' '.join(k for k, ok in (('PK', c in pk), ('FK', c in fks), ('UQ', c in uq)) if ok)
        cname = f'<b>{c}</b>' if c in pk else c
        rows.append((f'<tr><td align="left" port="{c}"><font color="#1F3A5F">{key}</font></td>' if key else f'<tr><td port="{c}"> </td>') + f'<td align="left">{cname}</td>'
                    f'<td align="left"><font color="#444444">{ty}{"" if nn else " NULL"}</font></td></tr>')
    out.append(f'{t} [label=<<table border="1" cellborder="0" cellspacing="0" cellpadding="3" bgcolor="#F4F8FC">{"".join(rows)}</table>>];')
n = 0
for t, (cols, pk, fks, uq) in tables.items():
    for col, refs in fks.items():
        for r in refs:
            nn = next(x[2] for x in cols if x[0] == col)
            out.append(f'{r} -> {t} [arrowhead=crowodot, arrowtail={"teetee" if nn else "teeodot"}];'); n += 1
out.append('}')
open(sys.argv[2], 'w', encoding='utf-8').write('\n'.join(out))
print(len(tables), 'tablas', n, 'FK', sum(len(v[0]) for v in tables.values()), 'columnas')
