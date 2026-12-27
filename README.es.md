<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile, el DeepSeek Harness en tu teléfono" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  Una aplicación de Android (ahora también en beta para iPhone y iPad) para manejar un <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a> desde tu teléfono.
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/es/beta"><img alt="Beta cerrada en Google Play" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
  <a href="https://discord.gg/KNQSuDfhYv"><img alt="Discord" src="https://img.shields.io/badge/Discord-join%20the%20chat-5865F2?style=flat-square&logo=discord&logoColor=white"></a>
  <a href="https://github.com/sponsors/sorsama"><img alt="Sponsor" src="https://img.shields.io/badge/Sponsor-GitHub%20Sponsors-EA4AAA?style=flat-square&logo=githubsponsors&logoColor=white"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/sorsama/deepseek-harness-mobile?style=flat-square"></a>
  <a href="https://github.com/sorsama/deepseek-harness-mobile/actions/workflows/ci.yml"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/sorsama/deepseek-harness-mobile/ci.yml?branch=main&style=flat-square"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square">
  <img alt="iOS 15+ beta" src="https://img.shields.io/badge/iOS-15%2B%20beta-0A84FF?style=flat-square">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-blue?style=flat-square"></a>
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <a href="README.zh-CN.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a> ·
  <b>Español</b> ·
  <a href="README.fr.md">Français</a> ·
  <a href="README.th.md">ไทย</a>
</p>

El DeepSeek Harness es un agente de programación con IA que se ejecuta en tu ordenador y tiene una
interfaz web. DSH Mobile se conecta a ese harness y te da los mismos controles en una aplicación
nativa de Android. Puedes empezar una tarea sentado frente al ordenador y luego, desde el teléfono,
seguirla, responder a sus preguntas y aprobar sus comandos.

No necesitas un ordenador. En la mayoría de los teléfonos Android la aplicación puede ejecutar el
harness ella misma: toca **Configurar** una vez y el teléfono tendrá su propio harness. Si ya ejecutas
el harness en un ordenador, la aplicación también puede conectarse a él, por tu Wi-Fi o desde
cualquier lugar a través de un relay.

Es una aplicación no oficial, hecha por la comunidad.

El [sitio del proyecto](https://dshm.zyphite.com) ofrece una presentación en una sola página; el
[índice de documentación](docs/README.md) y la [guía de usuario](docs/USER-GUIDE.md) (en inglés)
cubren todas las pantallas y referencias técnicas (consulta también la
[wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki)).

¿Tienes preguntas, te has atascado o solo quieres charlar? Únete al [Discord](https://discord.gg/KNQSuDfhYv).

## Capturas de pantalla

| Conectar | Chat | Trayectoria | Detalles |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="Pantalla de conexión con la dirección del harness escrita en el campo"> | <img src="docs/images/chat.png" width="200" alt="Una respuesta llegando en streaming mientras la barra superior dice Trabajando y se ve el botón Detener"> | <img src="docs/images/trajectory.png" width="200" alt="Pestaña Trayectoria con todas las llamadas a herramientas del primer turno"> | <img src="docs/images/session-info.png" width="200" alt="Panel Detalles con la sesión, su modelo, el uso del contexto y la actividad"> |
| Pega el enlace que imprime el harness y quedas conectado y con la sesión iniciada. | Las respuestas llegan en streaming. Las llamadas a herramientas se agrupan en una fila que puedes abrir. | Cada llamada a herramienta, turno a turno. | El modelo, el contexto, el objetivo, el modo plan y los trabajos de la sesión. |

| Subagentes | Terminal | Sesiones | Vista previa |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="La transcripción de un subagente con sus hallazgos y un cuadro para escribir un mensaje de seguimiento"> | <img src="docs/images/terminal.png" width="200" alt="Una terminal en el ordenador del harness con una ejecución de pruebas superada"> | <img src="docs/images/sessions.png" width="200" alt="El panel de sesiones ordenado por última actividad, con una tarjeta para la sesión que te necesita, una sesión en curso y encabezados de fecha"> | <img src="docs/images/preview.png" width="200" alt="Un README en vista completa, dibujado como lo hace GitHub, con insignias, una tabla y un bloque de código"> |
| Lee lo que hizo un subagente y envíale un mensaje de seguimiento. | Un shell real en el ordenador del harness. | Mira de un vistazo qué está en marcha y qué te necesita. Ordena por última actividad, agrupa por proyecto o elige tu propio orden. | Un README dibujado como lo hace GitHub, en su propia pantalla. |

| Apariencia | Selector de color | Tema claro | Tema oscuro |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="Ajustes de apariencia con un color de acento personalizado, el tamaño del texto y las opciones de respuesta táctil"> | <img src="docs/images/accent-picker.png" width="200" alt="El selector de color personalizado con una franja de tono, un área de brillo y un campo hexadecimal"> | <img src="docs/images/light.png" width="200" alt="El chat con el tema claro"> | <img src="docs/images/dark.png" width="200" alt="El chat con el tema oscuro"> |
| Siete colores de acento o el que quieras, y una respuesta táctil que puedes probar. | Elige un color con la franja y el área, o escribe un código hexadecimal. | Claro, con un aspecto de papel cálido. | Oscuro, o el del sistema. |

## Qué puedes hacer

- Chatear con el agente: respuestas en streaming con razonamiento, código y herramientas, fotos y
  archivos adjuntos, menciones con `@`, comandos/habilidades con `/`. Tocar el cuadro sin sesión
  abierta crea o reutiliza una y enfoca el teclado.
- Dictar mensajes en Android usando el reconocimiento de voz del teléfono (prefiere modelos sin
  conexión, 11 idiomas, `Ctrl+M` con teclado; el audio nunca sale hacia el harness).
- Controlar el nivel de detalle: cuatro niveles de **Work steps** (**Compact**, **Standard**,
  **Detailed**, **Fully expanded**), visor de salida a pantalla completa con búsqueda,
  **Auto-translate thought process**, **Retry** en turnos fallidos (`0.2.2-rc.2+`) y **Rewind**
  (con `dsh-rewind-plugin`).
- Mantener pulsado un mensaje, llamada o archivo (o clic derecho en escritorio) para copiar, editar
  y reenviar, mencionar, inspeccionar JSON o rebobinar; tocar fuera limpia la selección.
- Responder aprobaciones, preguntas (incl. temporales) y revisiones de planes.
- Seguir trabajos largos: objetivos, tareas pendientes, cola o desvío (**Default send mode**),
  trabajos en segundo plano, subagentes y **Agent Teams** (equipo y tablero de tareas de solo lectura).
- Organizar sesiones y hosts: fijar, mantener para mover, agrupar por proyecto, deslizar para
  actualizar, **Stop and archive**, **Copy session ID** y panel **Remote Control** en la barra lateral.
- Inspeccionar el rendimiento en **Trajectory** con la barra **Where the time went** y el inspector
  de registros (tiempos, tokens y JSON).
- Buscar con un mismo campo en sesiones, modelos, comandos, plugins, tareas programadas y archivos.
- Recibir notificaciones al terminar turnos, objetivos o cuando el agente te espera, con conexión en
  segundo plano.
- Usar el **Workspace** completo: vista previa (Markdown, código, diffs, CSV, JSON, notebooks,
  HTML/SVG aislado, PDF, imágenes, vídeo, audio y archivos comprimidos con búsqueda y guardar copia),
  **Terminal** real y pestaña **Browser** aislada para servidores locales.
- Gestionar el harness: **Models and API keys** (incl. proveedores personalizados
  OpenAI/Anthropic/Gemini, descubrimiento y predeterminados), **DeepSeek Account** (inicio de sesión
  en un toque en harness integrado/loopback y saldo estimado en segunda moneda), **Harness settings**,
  plugins (incl. **Discover**), complementos web de escritorio (`dsh-ui-sync`), tareas programadas y
  sesiones archivadas.
- Adaptarse a cualquier pantalla: teléfonos, tabletas, plegables (libro y sobremesa) y Chromebooks /
  ventanas de escritorio con barra lateral fijable y redimensionable, atajos de teclado, ratón y
  arrastrar y soltar o pegar con `Ctrl+V`. Ver [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md).
- Personalizar con Ink (claro/oscuro), siete acentos o color propio, negro puro OLED, tamaño de texto,
  háptica comprobable y **temas festivos** opcionales (**Winter**, **Halloween**, **Lunar New Year**).
- Usar la app en 11 idiomas (con soporte RTL) y actualizar desde la app en las compilaciones de
  GitHub (en Google Play se actualiza desde Google Play).

Consulta la [guía de usuario](docs/USER-GUIDE.md) (en inglés) y el [registro de cambios](CHANGELOG.md).

## Sin ordenador: el harness en tu teléfono (Beta)

| Conectar | Configuración | Página del harness | Proyectos | Aprobación |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="La pantalla Conectar en Este teléfono, con la tarjeta del harness integrado y su botón Configurar"> | <img src="docs/images/on-device/setup.png" width="160" alt="La página de configuración desempaquetando, con la explicación de cómo funcionan los comandos en un teléfono"> | <img src="docs/images/on-device/control.png" width="160" alt="La página del harness con la elección de comandos, los proyectos y las actualizaciones del harness"> | <img src="docs/images/on-device/projects.png" width="160" alt="Proyectos en este teléfono, con un repositorio clonado"> | <img src="docs/images/on-device/approval.png" width="160" alt="Un comando completo esperando a que lo permitas o lo rechaces"> |
| Una instalación nueva se abre aquí. | Descargar, comprobar, desempaquetar, iniciar, iniciar sesión. | Iniciar, detener, comandos, actualizaciones, almacenamiento, registro. | Clonar, importar, compartir y abrir en Archivos. | Con Preguntarme antes, cada comando te espera. |

**Beta.** El harness integrado es nuevo en 0.22.0 y se probó en emuladores y en un teléfono Samsung, así que puede que todavía no funcione en todos los teléfonos. Un harness en tu ordenador (Red local, Relay) o en Termux sigue funcionando como antes.

La aplicación puede ejecutar el DeepSeek Harness dentro de sí misma: un pequeño sistema Linux con
Node.js y el harness, que se descarga una vez, se comprueba con una firma y se ejecuta con `proot`. Es
el mismo harness que ejecutarías en un ordenador, con las mismas sesiones y herramientas.

- **Lo que cuesta.** Unos 155 MB de descarga la primera vez y alrededor de 1,1 GB en el teléfono
  (1,4 GB libres mientras se configura). El harness usa unos 300 a 400 MB de memoria mientras
  funciona. Necesita un teléfono de 64 bits con Android 8.0 o posterior, y una cuenta de DeepSeek
  (**Sign in to DeepSeek** en un toque) o una clave de API (**Ajustes → Models**).
- **Lo que puede hacer.** Chats, agentes y subagentes, archivos y comandos de shell (`git`, `node`,
  `npm`, `curl`, y más con `apt-get`), clonar repositorios Git y todo lo que la aplicación hace con
  un harness en un ordenador.
- **Lo que no puede hacer.** Ejecutar comandos en un sandbox (Android no permite ninguno dentro de
  una aplicación), acceder a tus fotos, descargas u otras aplicaciones, ni ejecutar un modelo en el
  teléfono. Habla con tu proveedor de modelos por internet.
- **Comandos.** Tú eliges qué pasa cuando el agente quiere ejecutar un comando: **Ejecutarlo**, o
  **Preguntarme antes**, que muestra cada comando completo y espera a que lo permitas o lo rechaces.
  En los dos casos el harness se queda dentro de la aplicación; un comando puede usar internet y
  cambiar los archivos y proyectos del propio harness.
- **Tus archivos.** Los proyectos viven en la aplicación y aparecen en la app Archivos del sistema
  como **DSH Mobile**, para abrirlos, copiar archivos dentro y fuera o compartir un proyecto como zip.
- **Actualizaciones.** Las versiones nuevas del harness llegan sin actualizar la aplicación: te lo
  dice una vez y las instala cuando tocas Actualizar (o sola por Wi-Fi, si lo activas). Si una versión
  nueva no arranca, vuelve la anterior. La aplicación se actualiza desde **Ajustes, Acerca de**. Son
  dos cosas distintas.
- **Mantenerlo en marcha.** Android detiene el trabajo en segundo plano. La página del harness tiene
  una lista de comprobación (notificaciones, batería, el límite de procesos en segundo plano), y
  algunos fabricantes necesitan su propio ajuste.

La guía completa, con soluciones ordenadas por los mensajes que muestra la aplicación, está en
[`harness/ON-DEVICE.md`](harness/ON-DEVICE.md) (en inglés).

## iPhone y iPad (Beta)

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="DSH Mobile en iPhone y iPad" width="100%">
</p>

**Estamos probando la beta de iOS.** Desde 0.25.0 la app también funciona en iPhone y iPad (en iPad la lista y el chat se muestran lado a lado). Por ahora solo se ha probado en el simulador de iOS; [abre un issue](https://github.com/sorsama/deepseek-harness-mobile/issues/new) con tu dispositivo y versión de iOS si encuentras problemas.

- **Qué funciona:** red local, emparejamiento con relé, lista de sesiones, chat, detener respuestas y responder aprobaciones, preguntas y planes.
- **Aún no:** adjuntos, Ajustes, selector de modelo/preajuste, comandos `/`, subagentes, pestañas Trajectory y Files, dictado y notificaciones. El harness integrado es solo para Android.
- **Instalación:** instala `DSH-Mobile-<version>-unsigned.ipa` (iOS 15+) con Sideloadly o AltStore; pasos en [docs/IOS.md](docs/IOS.md#installing-on-an-iphone) (una cuenta gratuita de Apple requiere volver a firmar cada 7 días).

## Primeros pasos

### 1. Instala la aplicación

Descarga el APK desde la [última versión](https://github.com/sorsama/deepseek-harness-mobile/releases/latest)
e instálalo. Necesitas Android 8.0 o posterior.

O únete a la **beta cerrada de Google Play** para recibir actualizaciones automáticas. Usa un ID de paquete independiente (`com.zyphite.dshmobile` frente a `com.labteto.dshmobile` de GitHub), así que se instala en paralelo con almacenamiento separado (vuelve a emparejar si cambias). Por las políticas de Google Play no incluye harness integrado ni actualizador interno, y ofrece un bote de propinas opcional en lugar del enlace de GitHub Sponsors:

<p>
  <a href="https://dshm.zyphite.com/es/beta"><img alt="Unirse a la beta cerrada de Google Play" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. Haz que el harness sea accesible

Con el harness integrado (arriba) no hay nada que configurar aquí: elige **Este teléfono** y toca
**Configurar**. Para usar un harness en un ordenador, sigue leyendo.

De forma predeterminada, el harness solo escucha en su propio ordenador. Elige la configuración
que corresponda al lugar donde vaya a estar tu teléfono.

#### En la misma Wi-Fi que el ordenador

Inicia el harness en la dirección de red local del ordenador. En el harness 0.2.1-alpha.2 y
posteriores:

```sh
dsh web --host 192.168.1.20
```

Usa la dirección real de tu ordenador en lugar de `192.168.1.20`. El harness imprime una línea
como `dsh web: http://192.168.1.20:3080/?token=…`. En la aplicación, elige **Red local**, pega
ese enlace completo en el campo de dirección (o toca el botón Pegar) y toca **Conectar**. El token
del enlace inicia la sesión en el teléfono, y a partir de ahí el harness aparece en **Recientes**
para la próxima vez. Las versiones anteriores del harness necesitan un pequeño parche en lugar de
`--host`; consulta [`harness/README.md`](harness/README.md).

#### Fuera de casa

Instala [dsh-relay](https://github.com/sorsama/deepseek-harness-relay), un plugin del harness que
añade contraseña, cifrado y emparejamiento de dispositivos. Después elige **Relé** en la
aplicación y escanea el código QR de emparejamiento. La [página Relay de la wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)
explica el proceso paso a paso.

#### Cable USB o emulador

Ejecuta `dsh web` en el ordenador y `adb reverse tcp:3080 tcp:3080`. En la aplicación, elige
**Este teléfono** e inicia sesión con el enlace que imprimió `dsh web`.

#### En el propio teléfono

Elige **Este teléfono** y toca **Configurar**: la aplicación descarga y ejecuta el harness ella misma
y luego inicia sesión. Consulta [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md).

Si prefieres tus propias versiones de Node y del harness, el harness también puede ejecutarse en
[Termux](https://f-droid.org/packages/com.termux/) (abre **Usar Termux en su lugar** en la misma
pantalla), y la aplicación puede iniciarlo, detenerlo e iniciar sesión por ti. Configurar Node en
Termux todavía no funciona en todos los dispositivos; lee primero [`harness/TERMUX.md`](harness/TERMUX.md).

#### Tu propio proxy inverso HTTPS

Pega su dirección `https://` en el modo **Red local**. El proxy cifra la conexión, pero no
comprueba quién se conecta. Consulta [`harness/README.md`](harness/README.md).

### 3. Empieza a trabajar

Elige una sesión de la lista (desliza desde el borde izquierdo) o empieza una nueva. Si una
conexión falla, la aplicación te dice por qué, y la
[página de solución de problemas](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting)
de la wiki está organizada según esos mensajes.

## Comunidad y ayuda

- **Preguntas, ayuda y charla:** el [servidor de Discord](https://discord.gg/KNQSuDfhYv).
- **Errores y peticiones de funciones:** [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues).
- **Problemas de seguridad:** repórtalos en privado a través de la [política de seguridad](https://github.com/sorsama/deepseek-harness-mobile/security/policy), no en Discord ni en un issue público.
- **Apoya el proyecto:** si la app te ahorra tiempo, puedes patrocinarlo en [GitHub Sponsors](https://github.com/sponsors/sorsama).

## Seguridad

Lee [docs/SECURITY.md](docs/SECURITY.md) antes de conectarte a través de una red. Un teléfono con
la sesión iniciada puede hacer todo lo que puede hacer el agente, y el agente ejecuta comandos en
tu ordenador. Iniciar sesión equivale a dar acceso a un shell.

- El modo Red local comprueba el token de inicio de sesión, pero no cifra nada. Úsalo solo en una
  red de confianza.
- El modo Relé añade cifrado y un certificado fijado, y funciona desde fuera de tu red.
- Mantén en privado el enlace de `dsh web`. Cualquiera que lo tenga puede iniciar sesión hasta que el
  harness se reinicie.
- El harness integrado se queda dentro de la aplicación y no puede ver tus fotos, contactos ni otras
  aplicaciones, pero sus comandos no tienen sandbox: un comando puede usar internet y cambiar los
  archivos, ajustes y claves de API guardadas del propio harness. Elige **Preguntarme antes** para leer
  cada comando antes de que se ejecute.

## Compatibilidad

DSH Mobile se prueba con **DeepSeek Harness 0.2.2-rc.5 a 0.3.0-rc.4**. Las versiones anteriores del harness, hasta la 0.1.6, siguen funcionando en su mayor parte, pero las funciones nuevas necesitan un harness más reciente. La [tabla de compatibilidad](docs/COMPATIBILITY.md) indica qué versión corresponde a cada harness, runtime, `dsh-relay` y `dsh-ui-sync`.

## Compilar desde el código fuente

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

Las compilaciones de depuración aparecen como **DSH Mobile Debug**. Para compilar iOS en macOS, consulta [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac).

Para comprobar la aplicación con un harness real, compila una copia local del repositorio del harness y ejecuta la suite de conformidad (CI prueba `0.2.2-rc.5` y `0.3.0-rc.4` con OkHttp y Ktor):

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

Las compilaciones de publicación toman la versión de la etiqueta de git. [CONTRIBUTING.md](CONTRIBUTING.md) explica el ciclo de desarrollo, la organización de los módulos y los pasos para publicar una versión.

| Ruta | Contenido |
|---|---|
| `app/` | La aplicación de Android: pantallas, variantes (`github` / `play`), conexión, notificaciones, traducciones |
| `sharedUi/` | Interfaz Compose Multiplatform compartida entre Android e iOS: tema, componentes, Conectar/Emparejar, sesiones, chat, modelos, runtime, diseño adaptativo |
| `core/` | Código del protocolo en Kotlin Multiplatform: DTOs, clientes RPC/streams, transportes Ktor/OkHttp/Darwin, ajustes/cuenta/mercado/ui-sync/tasas, plegado de eventos |
| `iosApp/` | Shell SwiftUI, configuración XcodeGen (`project.yml`) y scripts de compilación/simulador iOS |
| `conformance/` | Pruebas que arrancan un harness real y comprueban cada llamada que hace la aplicación |
| `mock-harness/` | Servidor de harness simulado y fixtures de CI |
| `tools/` | Scripts: `capture/`, `icons/`, `shared-strings/`, `brand/`, `play/` |
| `harness/` | Guías de configuración para el harness integrado, la red local y Termux |
| `docs/` | [Índice](docs/README.md), [guía de usuario](docs/USER-GUIDE.md), [arquitectura](docs/ARCHITECTURE.md), [protocolo](docs/PROTOCOL.md), [compatibilidad](docs/COMPATIBILITY.md), [iOS](docs/IOS.md), [adaptativo](docs/ADAPTIVE.md), [Play](docs/PLAY-RELEASE.md), [seguridad](docs/SECURITY.md) |

El plugin del relé está en su propio repositorio,
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay).

## Licencia

[MIT](LICENSE). El material de terceros incluido en la aplicación se enumera en
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). DeepSeek Harness y su marca pertenecen a sus
propietarios. Este proyecto no está afiliado a ellos.
