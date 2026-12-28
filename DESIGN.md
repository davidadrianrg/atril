---
version: alpha
name: Atril — Midnight Arcade
description: Interfaz Material 3 oscura por defecto con azul eléctrico, verde de éxito y ámbar cálido para sincronizar ROMs y partidas con tu servidor RomM.
colors:
  # ── Esquema claro ─────────────────────────────────────────────────────
  primary: "#0B5FA5"
  on-primary: "#FFFFFF"
  primary-container: "#D2E4FF"
  on-primary-container: "#001D36"
  secondary: "#1E6B2E"
  on-secondary: "#FFFFFF"
  secondary-container: "#9BF6A6"
  on-secondary-container: "#00210A"
  tertiary: "#8B5000"
  on-tertiary: "#FFFFFF"
  tertiary-container: "#FFDCC1"
  on-tertiary-container: "#2C1600"
  error: "#BA1A1A"
  on-error: "#FFFFFF"
  error-container: "#FFDAD6"
  on-error-container: "#410002"
  background: "#F7F9FC"
  on-background: "#181C20"
  surface: "#F7F9FC"
  on-surface: "#181C20"
  surface-variant: "#DDE3EA"
  on-surface-variant: "#41484D"
  outline: "#71787E"
  outline-variant: "#C1C7CE"
  scrim: "#000000"
  inverse-surface: "#2C3137"
  inverse-on-surface: "#EEF1F6"
  inverse-primary: "#9FCAFF"
  surface-dim: "#D7DADF"
  surface-bright: "#F7F9FC"
  surface-container-lowest: "#FFFFFF"
  surface-container-low: "#F1F4F9"
  surface-container: "#EBEEF3"
  surface-container-high: "#E5E8ED"
  surface-container-highest: "#DFE3E8"
  # ── Esquema oscuro ────────────────────────────────────────────────────
  dark-primary: "#9FCAFF"
  dark-on-primary: "#003258"
  dark-primary-container: "#00497D"
  dark-on-primary-container: "#D2E4FF"
  dark-secondary: "#7FD98C"
  dark-on-secondary: "#00390F"
  dark-secondary-container: "#005319"
  dark-on-secondary-container: "#9BF6A6"
  dark-tertiary: "#FFB877"
  dark-on-tertiary: "#4D2700"
  dark-tertiary-container: "#6E3900"
  dark-on-tertiary-container: "#FFDCC1"
  dark-error: "#FFB4AB"
  dark-on-error: "#690005"
  dark-error-container: "#93000A"
  dark-on-error-container: "#FFDAD6"
  dark-background: "#0B0F14"
  dark-on-background: "#DFE3E8"
  dark-surface: "#0B0F14"
  dark-on-surface: "#DFE3E8"
  dark-surface-variant: "#40484F"
  dark-on-surface-variant: "#BFC8D2"
  dark-outline: "#89929C"
  dark-outline-variant: "#3E464F"
  dark-scrim: "#000000"
  dark-inverse-surface: "#DFE3E8"
  dark-inverse-on-surface: "#2C3137"
  dark-inverse-primary: "#0B5FA5"
  dark-surface-dim: "#0B0F14"
  dark-surface-bright: "#31363D"
  dark-surface-container-lowest: "#060A0E"
  dark-surface-container-low: "#12171D"
  dark-surface-container: "#161C23"
  dark-surface-container-high: "#20262E"
  dark-surface-container-highest: "#2B313A"
typography:
  headline-large:
    fontFamily: Roboto
    fontSize: 1.875rem
    fontWeight: 700
    lineHeight: 2.375rem
    letterSpacing: "-0.017em"
  headline-medium:
    fontFamily: Roboto
    fontSize: 1.5rem
    fontWeight: 600
    lineHeight: 1.875rem
    letterSpacing: "-0.010em"
  headline-small:
    fontFamily: Roboto
    fontSize: 1.25rem
    fontWeight: 600
    lineHeight: 1.625rem
    letterSpacing: "0em"
  title-large:
    fontFamily: Roboto
    fontSize: 1.25rem
    fontWeight: 700
    lineHeight: 1.625rem
    letterSpacing: "-0.010em"
  title-medium:
    fontFamily: Roboto
    fontSize: 1rem
    fontWeight: 600
    lineHeight: 1.375rem
    letterSpacing: "0.006em"
  title-small:
    fontFamily: Roboto
    fontSize: 0.875rem
    fontWeight: 500
    lineHeight: 1.25rem
    letterSpacing: "0.007em"
  body-large:
    fontFamily: Roboto
    fontSize: 1rem
    fontWeight: 400
    lineHeight: 1.5rem
    letterSpacing: "0.031em"
  body-medium:
    fontFamily: Roboto
    fontSize: 0.875rem
    fontWeight: 400
    lineHeight: 1.25rem
    letterSpacing: "0.018em"
  body-small:
    fontFamily: Roboto
    fontSize: 0.75rem
    fontWeight: 400
    lineHeight: 1rem
    letterSpacing: "0.025em"
  label-large:
    fontFamily: Roboto
    fontSize: 0.875rem
    fontWeight: 600
    lineHeight: 1.25rem
    letterSpacing: "0.007em"
  label-medium:
    fontFamily: Roboto
    fontSize: 0.75rem
    fontWeight: 500
    lineHeight: 1rem
    letterSpacing: "0.042em"
  label-small:
    fontFamily: Roboto
    fontSize: 0.6875rem
    fontWeight: 500
    lineHeight: 1rem
    letterSpacing: "0.045em"
rounded:
  xs: 4px
  sm: 8px
  input: 10px
  md: 12px
  nav: 14px
  lg: 16px
  xl: 20px
  xxl: 28px
  full: 999px
spacing:
  xxs: 2px
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  xxl: 32px
components:
  screen:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.on-surface}"
    typography: "{typography.body-medium}"
  app-background:
    backgroundColor: "{colors.background}"
    textColor: "{colors.on-background}"
    typography: "{typography.body-medium}"
  app-background-dark:
    backgroundColor: "{colors.dark-background}"
    textColor: "{colors.dark-on-background}"
    typography: "{typography.body-medium}"
  screen-dark:
    backgroundColor: "{colors.dark-surface}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.body-medium}"
  nav-bar:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    rounded: 0px
  nav-bar-dark:
    backgroundColor: "{colors.dark-surface-container}"
    textColor: "{colors.dark-on-surface}"
    rounded: 0px
  nav-item-selected:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.nav}"
    padding: 12px
  nav-item-selected-dark:
    backgroundColor: "{colors.dark-primary-container}"
    textColor: "{colors.dark-on-primary-container}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.nav}"
    padding: 12px
  nav-item-unselected:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.nav}"
    padding: 12px
  nav-item-unselected-dark:
    backgroundColor: "{colors.dark-surface-container}"
    textColor: "{colors.dark-on-surface-variant}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.nav}"
    padding: 12px
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-primary-dark:
    backgroundColor: "{colors.dark-primary}"
    textColor: "{colors.dark-on-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-tonal:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-tonal-dark:
    backgroundColor: "{colors.dark-secondary-container}"
    textColor: "{colors.dark-on-secondary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-accent:
    backgroundColor: "{colors.tertiary-container}"
    textColor: "{colors.on-tertiary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-accent-dark:
    backgroundColor: "{colors.dark-tertiary-container}"
    textColor: "{colors.dark-on-tertiary-container}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-outlined:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-outlined-dark:
    backgroundColor: "{colors.dark-surface}"
    textColor: "{colors.dark-primary}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-destructive:
    backgroundColor: "{colors.error}"
    textColor: "{colors.on-error}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  button-destructive-dark:
    backgroundColor: "{colors.dark-error}"
    textColor: "{colors.dark-on-error}"
    typography: "{typography.label-large}"
    rounded: "{rounded.full}"
    padding: 12px
  icon-button-tonal:
    backgroundColor: "{colors.primary-container}"
    textColor: "{colors.on-primary-container}"
    rounded: "{rounded.full}"
    size: 44px
  icon-button-tonal-dark:
    backgroundColor: "{colors.dark-primary-container}"
    textColor: "{colors.dark-on-primary-container}"
    rounded: "{rounded.full}"
    size: 44px
  chip-platform:
    backgroundColor: "{colors.secondary-container}"
    textColor: "{colors.on-secondary-container}"
    typography: "{typography.label-small}"
    rounded: "{rounded.xs}"
    padding: 4px
  chip-platform-dark:
    backgroundColor: "{colors.dark-secondary-container}"
    textColor: "{colors.dark-on-secondary-container}"
    typography: "{typography.label-small}"
    rounded: "{rounded.xs}"
    padding: 4px
  chip-multidisc:
    backgroundColor: "{colors.tertiary-container}"
    textColor: "{colors.on-tertiary-container}"
    typography: "{typography.label-small}"
    rounded: "{rounded.xs}"
    padding: 4px
  chip-multidisc-dark:
    backgroundColor: "{colors.dark-tertiary-container}"
    textColor: "{colors.dark-on-tertiary-container}"
    typography: "{typography.label-small}"
    rounded: "{rounded.xs}"
    padding: 4px
  chip-neutral:
    backgroundColor: "{colors.surface-container-high}"
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.label-small}"
    rounded: "{rounded.full}"
    padding: 8px
  chip-neutral-dark:
    backgroundColor: "{colors.dark-surface-container-high}"
    textColor: "{colors.dark-on-surface-variant}"
    typography: "{typography.label-small}"
    rounded: "{rounded.full}"
    padding: 8px
  shelf-card:
    backgroundColor: "{colors.surface-container-low}"
    textColor: "{colors.on-surface}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.md}"
    padding: 8px
  shelf-card-dark:
    backgroundColor: "{colors.dark-surface-container-low}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.label-medium}"
    rounded: "{rounded.md}"
    padding: 8px
  shelf-cover-placeholder:
    backgroundColor: "{colors.surface-container-highest}"
    textColor: "{colors.on-surface-variant}"
    typography: "{typography.body-small}"
    rounded: "{rounded.sm}"
    padding: 8px
  shelf-cover-placeholder-dark:
    backgroundColor: "{colors.dark-surface-container-highest}"
    textColor: "{colors.dark-on-surface-variant}"
    typography: "{typography.body-small}"
    rounded: "{rounded.sm}"
    padding: 8px
  game-detail-header:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-large}"
    rounded: "{rounded.lg}"
    padding: 16px
  game-detail-header-dark:
    backgroundColor: "{colors.dark-surface-container}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.title-large}"
    rounded: "{rounded.lg}"
    padding: 16px
  game-detail-section:
    backgroundColor: "{colors.surface-container-low}"
    textColor: "{colors.on-surface}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.lg}"
    padding: 16px
  game-detail-section-dark:
    backgroundColor: "{colors.dark-surface-container-low}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.lg}"
    padding: 16px
  settings-hub-card:
    backgroundColor: "{colors.surface-container-low}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.xl}"
    padding: 16px
  settings-hub-card-dark:
    backgroundColor: "{colors.dark-surface-container-low}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.xl}"
    padding: 16px
  settings-section:
    backgroundColor: "{colors.surface-container}"
    textColor: "{colors.on-surface}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.lg}"
    padding: 16px
  settings-section-dark:
    backgroundColor: "{colors.dark-surface-container}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.title-medium}"
    rounded: "{rounded.lg}"
    padding: 16px
  dialog:
    backgroundColor: "{colors.surface-container-high}"
    textColor: "{colors.on-surface}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.xxl}"
    padding: 24px
  dialog-dark:
    backgroundColor: "{colors.dark-surface-container-high}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.xxl}"
    padding: 24px
  text-field:
    backgroundColor: "{colors.surface-container-lowest}"
    textColor: "{colors.on-surface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.input}"
    padding: 12px
  text-field-dark:
    backgroundColor: "{colors.dark-surface-container-lowest}"
    textColor: "{colors.dark-on-surface}"
    typography: "{typography.body-large}"
    rounded: "{rounded.input}"
    padding: 12px
  error-banner:
    backgroundColor: "{colors.error-container}"
    textColor: "{colors.on-error-container}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.md}"
    padding: 12px
  error-banner-dark:
    backgroundColor: "{colors.dark-error-container}"
    textColor: "{colors.dark-on-error-container}"
    typography: "{typography.body-medium}"
    rounded: "{rounded.md}"
    padding: 12px
  inverse-tooltip:
    backgroundColor: "{colors.inverse-surface}"
    textColor: "{colors.inverse-on-surface}"
    typography: "{typography.body-small}"
    rounded: "{rounded.sm}"
    padding: 8px
  inverse-tooltip-dark:
    backgroundColor: "{colors.dark-inverse-surface}"
    textColor: "{colors.dark-inverse-on-surface}"
    typography: "{typography.body-small}"
    rounded: "{rounded.sm}"
    padding: 8px
  focus-ring:
    backgroundColor: "{colors.primary}"
    rounded: "{rounded.lg}"
    size: 4px
  focus-ring-dark:
    backgroundColor: "{colors.dark-primary}"
    rounded: "{rounded.lg}"
    size: 4px
  inverse-focus-ring-dark:
    backgroundColor: "{colors.dark-inverse-primary}"
    rounded: "{rounded.lg}"
    size: 4px
  divider:
    backgroundColor: "{colors.outline-variant}"
    height: 1px
  divider-dark:
    backgroundColor: "{colors.dark-outline-variant}"
    height: 1px
  modal-scrim:
    backgroundColor: "{colors.scrim}"
    rounded: 0px
  modal-scrim-dark:
    backgroundColor: "{colors.dark-scrim}"
    rounded: 0px
---

## Overview

Atril sincroniza ROMs y partidas con tu servidor RomM. La identidad visual
"Midnight Arcade" nace de las consolas portátiles con pantalla OLED: un fondo
casi negro azulado, un azul eléctrico como acción primaria, un verde de éxito
para estados completados y un ámbar cálido para acentos secundarios.

El tema oscuro es el modo de referencia y el modo claro ofrece la misma
jerarquía en un entorno luminoso. La app Android y el escritorio Compose
comparten estos tokens a través de `es.davidadrianrg.atril.theme.ThemeTokens`
en el módulo `:core`, de modo que un cambio de paleta se hace una sola vez.
Ambas plataformas siguen el tema claro/oscuro del sistema.

El objetivo emocional es "biblioteca ordenada de noche": tranquila, legible y
con acciones primarias escasas que se distinguen de un vistazo.

## Colors

La paleta se organiza por roles semánticos de Material 3, nunca por colores
sueltos en pantalla. Cada rol tiene variante clara y oscura (`dark-*`).

- **Primary (#0B5FA5 / #9FCAFF):** acción principal, foco, iconos activos.
  En oscuro es un azul claro legible sobre superficies casi negras; en claro
  es un azul profundo. Se usa con moderación para no perder su señal.
- **Primary container (#D2E4FF / #00497D):** indicador de navegación
  seleccionada, iconos de ajustes y botones tonales. Texto siempre con
  `on-primary-container`.
- **Secondary (#1E6B2E / #7FD98C) y secondary container (#9BF6A6 / #005319):**
  éxito y estado sincronizado; chips de plataforma y botones tonales.
- **Tertiary (#8B5000 / #FFB877) y tertiary container (#FFDCC1 / #6E3900):**
  acento cálido para acciones secundarias destacadas, badges de multidisco y
  marcadores de descarga manual.
- **Error (#BA1A1A / #FFB4AB):** solo errores reales y acciones destructivas,
  con `error-container` para banners y avisos.
- **Surface y surface-container\*:** la jerarquía de contenedores se construye
  con los distintos niveles (`surface-container-lowest` → `highest`), no con
  sombras fuertes. `surface-container` es la barra de navegación y tarjetas de
  sección; `surface-container-low` es la tarjeta de estantería y de ajustes.
- **On-surface / on-surface-variant:** texto principal y secundario.
- **Outline / outline-variant:** bordes de tarjeta, separadores y foco sutil.
- **Inverse surface / inverse-on-surface:** tooltips y avisos flotantes.

Verificación de contraste: los pares texto/fondo usados (on-surface sobre
surface o surface-container*, on-primary-container sobre primary-container,
etc.) cumplen WCAG AA (≥ 4.5:1) en claro y oscuro, comprobado en
`ThemeTokensTest`. El estado nunca se comunica solo con color: el elemento
seleccionado añade indicador y escala de foco, y los errores llevan texto.

## Typography

Roboto (la fuente del sistema Android; en escritorio cae al sans-serif del
sistema) con la escala tipográfica completa de Material 3 definida en
`ThemeTokens.typography` y traducida a `Typography` en ambas plataformas.
Ningún tamaño se escribe a mano en pantallas.

- **headlineLarge (30sp, bold, -0.5sp):** título de portada y cabeceras de
  sección principales.
- **headlineMedium / headlineSmall (24sp / 20sp, semibold):** títulos de
  pantalla y cabeceras colapsables.
- **titleLarge (20sp, bold):** nombre del juego en la ficha de detalle.
- **titleMedium (16sp, semibold):** títulos de tarjetas y secciones de ajustes.
- **titleSmall / bodyLarge / bodyMedium:** contenido de formularios, sinopsis y
  ajustes; el cuerpo usa 16sp/24sp en lectura larga.
- **bodySmall / labelMedium / labelSmall:** metadatos, subtítulos de tarjetas
  y badges; `labelMedium` es el título de tarjeta de estantería (2 líneas
  reservadas) y `labelSmall` el slug de plataforma.

Las etiquetas y botones usan pesos 500–600 para mantener jerarquía sin
depender del color.

## Layout

- Unidades en `dp`; rejilla base de 4dp con escala `2 / 4 / 8 / 12 / 16 / 24 /
  32` (`ThemeTokens.Spacing`).
- **Android:** `NavigationBar` en ventanas compactas y `NavigationRail` a
  partir de anchos medios, con edge-to-edge y respeto de insets del sistema.
  Las pantallas de biblioteca usan una cabecera compacta con chip de
  plataforma desplegable, buscador y acción principal.
- **Escritorio:** ventana mínima 980×640dp, `NavigationRail` fija con el logo
  de Atril, secciones de ajustes con ancho máximo de lectura de 560dp
  (`SettingsMaxWidth`) para evitar líneas demasiado largas.
- **Estantería:** la lógica compartida `ShelfLayout` (en `:core`) normaliza
  proporciones de carátula (clamp 0.5–1.6, respaldo 0.70), calcula columnas y
  alturas de fila; cada fila alinea las tarjetas por la base sobre la balda y
  todas miden igual reservando 2 líneas de título + 1 de slug.
- En ventanas anchas el contenido no se estira sin límite: las tarjetas crecen
  en columnas y los ajustes limitan su ancho de lectura.

## Elevation & Depth

La profundidad se comunica principalmente con niveles de `surface-container`
y solo de forma puntual con elevación tonal/1dp:

- Nivel 0: `surface` (fondo de pantalla).
- Nivel 1: `surface-container-low` (tarjetas de estantería y ajustes, con
  elevación 1dp y borde `outline-variant`), `surface-container` (rail/barra
  de navegación, cabeceras, secciones de ajustes).
- Nivel 2: `surface-container-high` (chips neutros, diálogos), `highest`
  (placeholder de carátula y estados vacíos).
- Sin sombras duras ni degradados decorativos; los diálogos usan scrim.

## Shapes

Escala de esquinas compartida (`ThemeTokens.Radii`):

- `xs` 4px: badges de plataforma/multidisco.
- `sm` 8px: carátulas y tooltips.
- `input` 10px: campos de texto y selectores.
- `md` 12px (`shapes.medium`): tarjetas de estantería y cabeceras de detalle.
- `nav` 14px: indicador de elemento de navegación y anillo de foco.
- `lg` 16px: secciones y tarjetas de ajustes en Android.
- `xl` 20px: tarjetas del hub de ajustes en escritorio.
- `xxl` 28px (`shapes.extraLarge`): diálogos y tarjetas contenedoras.
- `full` 999px: botones, chips de filtro y botones de icono.

No todo es una píldora: los contenedores de contenido usan `md`/`lg` y las
píldoras se reservan a acciones y filtros.

## Components

Componentes Material 3 usados (y sus variantes claras/oscuras):

- **Navegación:** `NavigationBar` / `NavigationRail` con
  `NavigationBarItem` / `NavigationRailItem`. Seleccionado: indicador
  `primary-container` con icono `on-primary-container` y texto `on-surface`;
  no seleccionado: `on-surface-variant` sobre `surface-container`. El foco de
  mando/teclado (`atrilFocusVisual`) añade un contorno primario y escala
  (1.03–1.05) además del color.
- **Botones:** `Button` (filled, `primary`/`on-primary`) para la acción
  principal única; `FilledTonalButton` (`secondary-container`) para acciones
  de apoyo; `OutlinedButton` para alternativas; `TextButton` para acciones
  terciarias; `IconButton` tonal para iconos de cabecera. Las acciones
  destructivas usan `error`/`on-error` y confirmación.
- **Chips:** `FilterChip` y `AssistChip` para filtrar por plataforma o
  mostrar estado; nunca como navegación principal.
- **Tarjetas:** tarjeta de estantería (`shelf-card`): superficie
  `surface-container-low`, borde `outline-variant`, radio `md`, elevación
  1dp; carátula a proporción real con placeholder `surface-container-highest`;
  título en `labelMedium` y plataforma en `chip-platform`.
- **Ficha de detalle (`game-detail-*`):** cabecera con portada, título
  (`titleLarge`), chips de plataforma/estado y acciones destacadas; secciones
  en tarjetas `surface-container-low`/`surface-container` con `titleMedium`;
  sinopsis y metadatos en `bodyMedium`/`bodySmall`.
- **Ajustes:** `settings-hub-card` (radio 20px en escritorio) y
  `settings-section` con icono `primary` y contenido en `titleMedium`;
  interruptores M3 para opciones inmediatas, sin botón Guardar redundante.
- **Entradas:** `OutlinedTextField`/campos con radio `input`, texto
  `on-surface`, label y error con `errorContainer`/`error` y mensaje de
  recuperación.
- **Estados vacíos y errores:** `EmptyState` centrado con icono `primary`,
  título `titleMedium`, descripción `bodyMedium` y acción de recuperación;
  `error-banner` con `error-container`/`on-error-container`.
- **Superposiciones:** diálogos M3 sobre `modal-scrim`; tooltips
  `inverse-surface`/`inverse-on-surface`; snackbars para confirmaciones
  breves.

## Do's and Don'ts

- **Do** construir `ColorScheme` y `Typography` desde `ThemeTokens` en `:core`;
  nunca escribir hex ni `fontSize` en pantallas.
- **Do** usar roles semánticos (`onSurfaceVariant`, `surfaceContainerLow`,
  `outlineVariant`) en lugar de grises literales.
- **Do** mantener una única acción principal (filled) por grupo de acciones y
  distinguirla de secundaria y destructiva.
- **Do** comunicar selección, foco, error y éxito sin depender solo del color
  (indicador, borde/contorno, texto).
- **Do** respetar el tema claro/oscuro del sistema en Android y escritorio.
- **Don't** envolver cada fila o sección en una tarjeta ni anidar tarjetas.
- **Don't** redondear todos los componentes a píldora ni añadir sombras a
  todo.
- **Don't** usar el color de error para llamar la atención sin ser un error.
- **Don't** usar `FAB` para acciones menores, destructivas o ambiguas.
- **Don't** cambiar el orden de las secciones de navegación entre tamaños de
  ventana.
