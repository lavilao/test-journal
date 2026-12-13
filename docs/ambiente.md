# El ambiente de la app

## La regla

La app tiene tres primitivas y nada más:

1. **Notas** — todo lo que el usuario produce (texto, voz, fotos, artículos
   guardados). Una tarea es una línea dentro de una nota; una entidad es una
   persona o lugar mencionado en una nota.
2. **El snapshot de ahora** — lo que el sistema observa (clima, próxima cita,
   pasos, racha de escritura) y decide qué vale la pena mostrar.
3. **El ambiente** — el cielo dibujado detrás de la app: hora del día, sol,
   luna, clima. No se navega, no se configura por pantalla, no tiene botón.

Un feature nuevo entra a la app sólo si responde a una de estas dos preguntas:

- ¿Crea, lee o modifica una nota? → es una acción dentro de una vista, no un
  destino propio.
- ¿Solo mira el teléfono para mostrarte cómo estás? → es una tarjeta del
  snapshot o una salida del snapshot (widget, wallpaper del sistema, brief).

Si no responde a ninguna, no entra.

## El cielo es de la app, no de una pestaña

`AmbientSkyHost` dibuja el cielo detrás de *todo*. Cada destino sólo elige un
`AmbientWeight` en `ambientWeightFor(screen, currentTab)` (`AppScreen.kt`):

| Destino | Peso | Por qué |
| --- | --- | --- |
| Inicio (notas) y editor | `QUIET` | Tinta oscura directa sobre el cielo: necesita papel |
| Tareas, Actividad | `FULL` | Son tarjetas de cristal; el cielo es el punto |
| Detalle, Asistente, Rutinas, Noticias, Voz | `SUBTLE` | Lectura cómoda con contexto |
| Ajustes | `SUBTLE` | No compite con la configuración |
| Lens | `NONE` | La cámara manda; cualquier capa detrás es trabajo perdido |

Sólo Lens pone el cielo en `NONE`. Si algún día agregás un destino, el default
no es "sin cielo": es un peso explícito. `AmbientRoutesTest` falla si el cielo
se apaga en cualquier otro lugar.

## Por qué los componentes se ven bien encima

Tres cosas hacen que el cielo se vea detrás sin romper la legibilidad:

- `NowBriefTheme(translucent = true)` da superficies translúcidas, así las
  tarjetas, chips y el dock dejan pasar el cielo en vez de repintarlo opaco.
- `SunGradientBackground(legibilityFloor = ...)` sube una cortina de papel en
  la mitad inferior según el peso, para que los títulos sobre el cielo sigan
  con contraste.
- `AmbientSystemBars` hace transparentes las barras de estado y navegación,
  de modo que el cielo llegue a los bordes físicos.

El fondo es 0 FPS en reposo cuando el clima es claro o nublado; sólo lluvia,
nieve o tormenta animan partículas, y sólo por encima de `SUBTLE`.
