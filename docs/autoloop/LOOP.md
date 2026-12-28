# Autoloop Atril — cómo funciona el bucle

Sistema de mejora continua en bucle cerrado: **ideador → tarjeta → ejecutor →
juez → revisión → merge → registro → repetir**, sin intervención de David
salvo el digest y el NO-GO del roadmap.

## Componentes

| Pieza | Dónde | Qué hace |
|---|---|---|
| Ideador | cron Hermes `Autoloop ideador Atril` (cada 2 h) | Lee este repo + tablero, crea 1–3 tarjetas nuevas en cadena |
| Cola | `hermes kanban --board romm-sync` | Fuente de verdad; la cadena serializa el repo |
| Ejecutor | worker `dedalo` | Implementa en worktree, tests, commit en rama, evidencia |
| Revisor | worker `argos` / revisión visual | Revisión de código + capturas del emulador con rúbrica binaria |
| Gobernador | cron `~/.hermes/scripts/autoloop_governor.py` (cada 30 min) | Cap diario, pausa tras 3 rechazos, estado en `~/.hermes/autoloop/atril/` |
| Digest | cron diario | Resumen a push/Telegram |

Estado y registro: `~/.hermes/autoloop/atril/{state.json,iterations.tsv,paused}`.
Para pausar: crear el fichero `paused` (con motivo). Para reanudar: borrarlo.

## Contrato de tarjeta (obligatorio)

`OBJETIVO` · `CONTEXTO` · `REQUISITOS` · `JUEZ` (comando único pass/fail) ·
`METRICA` · `EVIDENCIA` · `PRESUPUESTO` (~30–45 min) · `NO ENTRA`.
Sin JUEZ automatizable no se crea. `--assignee dedalo`, `--idempotency-key auto-atril-…`.

## Jueces (comandos reales)

- Gradle (JVM + APK debug): `cd ~/projects/atril && ./gradlew --console=plain -q :core:test :app:testDebugUnitTest :desktop:test assembleDebug`
- Lint Android / Compose cuando aplique: `./gradlew --console=plain -q lintDebug`
- Emulador Android: AVD `romm_test` o `atril_shot`; instalar APK debug con adb;
  smoke de mando `scripts/gamepad-smoke.sh` (capturas por pestaña) y capturas
  de pantalla para la revisión visual.
- Escritorio: `./gradlew :desktop:run` bajo display/wayland y captura.
- Revisión visual (si toca UI): capturas antes/después revisadas con visión
  contra la rúbrica de abajo.

## Rúbrica de aceptación (binaria)

1. Tests existentes verdes y test nuevo que cubre el cambio.
2. Lint/compilación sin errores ni warnings nuevos.
3. Sin dependencias nuevas sin justificar; diff pequeño (≤ ~300 líneas de código salvo justificación).
4. Sin degradar accesibilidad ni textos (sin truncados, contraste, contentDescription).
5. Revisión de código independiente sin cambios abiertos.
6. Cambio visible para el usuario **o** deuda técnica con test que la blinde.
7. Sin tocar datos reales ni credenciales; sin romper compatibilidad.
8. Atril: cumple «menos es más» (no se añaden superficies que no aporten).

## Gobernanza

- Autonomía: hasta `develop`; `master` + release de Atril cuando David lo pida
  o con gate verde y decisión registrada.
- Techo: ~12 tarjetas cerradas por día; pausa automática si 3 tarjetas
  seguidas fallan/bloquean; pausa manual con el fichero `paused`.
- El ideador no valida sus propias tarjetas; el ejecutor no se autojuzga.
- Regla de release: cuando la cola queda vacía y `develop` va por delante de
  `master`, el ideador crea una tarjeta de release (atlas): bump **minor** de
  `versionName`, merge a master, release APK + AppImage.
- Si un trabajo se revierte o falla, queda anotado en `iterations.tsv`.
