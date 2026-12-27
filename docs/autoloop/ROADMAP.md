# Autoloop Atril — Roadmap

Definido con David el 28-dic-2026. Este fichero es la fuente de verdad del
**ideador** del bucle de automejora de Atril (repo `atril`, tablero `romm-sync`).

## Prioridades (en orden)

1. **Que la app se entienda de un vistazo y aproveche muy bien la biblioteca
   de RomM**: intuitiva, clara, fácil de usar.
   - Navegar la biblioteca de RomM: búsqueda, filtros, plataformas, estantería.
   - **Descargar juegos fácil y rápido** desde la app.
   - **Controlar qué tienes ya descargado**: estado, cola de descargas, qué
     juegos están en el dispositivo, espacio, cómo liberarlos.
2. **Sincronización de partidas con RomM**: ahora que existe uniSave pasa a
   segundo plano, pero **lo que ya hay debe seguir funcionando sin errores**
   (arreglar bugs, no añadir features nuevas de sync salvo que sea necesario).

## Temas que el ideador puede tocar

- UI/UX: onboarding, claridad de pantallas, estados vacío/carga/error,
  navegación (bottom nav / rail), accesibilidad, Material 3 (`DESIGN.md`),
  textos y ayuda contextual.
- Biblioteca RomM: rendimiento con bibliotecas grandes, imágenes, búsqueda y
  filtros, detalle de juego.
- Descargas: iniciar/progreso/cancelar/reanudar, gestión de lo descargado,
  indicadores de estado, espacio.
- Escritorio (Linux/Steam Deck) cuando aplique a la prioridad 1.
- Robustez: tests que falten, errores, recuperación, integración RomM.
- Documentación de usuario (README) cuando acompañe a una mejora real.

## NO-GO (límites duros de David)

- **«Menos es más»**: nada de superficies nuevas que no aporten (QR, BIOS,
  states, rediseños ya descartados). No inventar features que no se usan.
- **Nada de slop**: ni pantallas de relleno, ni funciones a medias; lo que se
  añade debe funcionar y estar bien probado.
- Una tarjeta = un objetivo. No añadir dependencias sin justificar.
- No romper lo que ya funciona (biblioteca, sync con RomM, configuración,
  platform framing). No tocar datos reales ni credenciales.
- No auto-publicar releases de Atril salvo con gate verde y decisión de David
  (Atril: develop → master con merge commit y release cuando se pida).

## Cómo se acepta una mejora

Juez verde + rúbrica de `LOOP.md` + revisión de código independiente +
revisión visual con capturas del emulador para todo cambio de UI. Si falla, se
rechaza y se revierte.
