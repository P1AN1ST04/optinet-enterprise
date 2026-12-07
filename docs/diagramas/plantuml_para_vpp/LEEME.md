# Diagramas de Walter en PlantUML para importarlos al `.vpp`

Estos 7 archivos son los mismos diagramas de las secciones 8.3.3 a 8.3.9 del documento final, en PlantUML sin estilos externos, para pasarlos a `docs/OptiNet.vpp`:

| Archivo | Diagrama |
|---|---|
| `OPT-19_paquetes.puml` | Paquetes (MVC + Servicio + DAO) |
| `OPT-19_clases_dominio.puml` | Clases del dominio |
| `OPT-19_clases_diseno.puml` | Clases de diseño por capas |
| `OPT-19_secuencia_login.puml` | Secuencia: iniciar sesión |
| `OPT-19_secuencia_cierre_ot.puml` | Secuencia: cerrar orden de trabajo |
| `OPT-20_componentes.puml` | Componentes |
| `OPT-20_despliegue.puml` | Despliegue |

Cómo pasarlos a Visual Paradigm:
1. Abrir `docs/OptiNet.vpp` en Visual Paradigm Desktop.
2. Importar cada `.puml` con la importación de PlantUML (Tools/Project > Import). Si tu versión no la tiene, pegar el código en VPasCode y enviarlo al Desktop con Import > Visual Paradigm Pipeline.
3. Ordenar el diagrama si hace falta, guardar el `.vpp` y subirlo en una rama `feature/OPT-19-vpp`.
