<p align="center">
  <img src="docs/images/banner.jpg" alt="DSH Mobile, le DeepSeek Harness sur votre téléphone" width="100%">
</p>

<h1 align="center">DSH Mobile</h1>

<p align="center">
  Une application Android (désormais avec une bêta iPhone et iPad) pour piloter un <a href="https://github.com/deepseek-ai/deepseek-harness">DeepSeek Harness</a> depuis votre téléphone.
</p>

<p align="center">
  <a href="https://dshm.zyphite.com"><img alt="Website" src="https://img.shields.io/badge/website-dshm.zyphite.com-4176E6?style=flat-square"></a>
  <a href="https://dshm.zyphite.com/fr/beta"><img alt="Bêta fermée Google Play" src="https://img.shields.io/badge/Google%20Play-closed%20beta-01875F?style=flat-square&logo=googleplay&logoColor=white"></a>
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
  <a href="README.es.md">Español</a> ·
  <b>Français</b> ·
  <a href="README.th.md">ไทย</a>
</p>

Le DeepSeek Harness est un agent de programmation IA qui tourne sur votre ordinateur et dispose
d'une interface web. DSH Mobile se connecte à ce harness et vous donne les mêmes contrôles dans
une application Android native. Vous pouvez lancer une tâche depuis votre bureau, puis la suivre,
répondre à ses questions et approuver ses commandes depuis votre téléphone.

Vous n'avez pas besoin d'ordinateur. Sur la plupart des téléphones Android, l'application peut faire
tourner le harness elle-même : touchez **Installer** une fois et le téléphone a son propre harness. Si
vous faites déjà tourner le harness sur un ordinateur, l'application peut aussi s'y connecter, sur votre
Wi-Fi ou de n'importe où grâce à un relais.

Il s'agit d'une application non officielle, développée par la communauté.

Le [site du projet](https://dshm.zyphite.com) présente l'application sur une page ; l'[index de la documentation](docs/README.md) et le [guide utilisateur](docs/USER-GUIDE.md) (en anglais) couvrent chaque écran et la référence développeur (voir aussi le [wiki](https://github.com/sorsama/deepseek-harness-mobile/wiki)).

Une question, un blocage, ou simplement envie de discuter ? Rejoignez le [Discord](https://discord.gg/KNQSuDfhYv).

## Captures d'écran

| Se connecter | Discussion | Trajectoire | Détails |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/home.png" width="200" alt="Écran de connexion avec l'adresse du harness saisie dans le champ"> | <img src="docs/images/chat.png" width="200" alt="Une réponse qui s'affiche au fil de l'eau, la barre du haut indique En cours et le bouton d'arrêt est visible"> | <img src="docs/images/trajectory.png" width="200" alt="Onglet Trajectoire listant chaque appel d'outil du premier tour"> | <img src="docs/images/session-info.png" width="200" alt="Panneau Détails avec la session, son modèle, l'utilisation du contexte et l'activité"> |
| Collez le lien affiché par le harness, et vous voilà connecté et identifié. | Les réponses s'affichent au fil de l'eau. Les appels d'outil se replient en une ligne que vous pouvez ouvrir. | Chaque appel d'outil, tour par tour. | Le modèle, le contexte, l'objectif, le mode plan et les tâches de la session. |

| Sous-agents | Terminal | Sessions | Aperçu |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/subagent.png" width="200" alt="La transcription d'un sous-agent avec ses conclusions et une zone pour un message de suivi"> | <img src="docs/images/terminal.png" width="200" alt="Un terminal sur l'ordinateur du harness, avec une série de tests qui passe"> | <img src="docs/images/sessions.png" width="200" alt="Le panneau des sessions trié par dernière activité, avec une carte pour la session qui a besoin de vous, une session en cours et des titres de date"> | <img src="docs/images/preview.png" width="200" alt="Un README en aperçu complet, affiché comme sur GitHub, avec des badges, un tableau et un bloc de code"> |
| Voyez ce qu'un sous-agent a fait et envoyez-lui un message de suivi. | Un vrai shell sur l'ordinateur du harness. | Voyez d'un coup d'œil ce qui tourne et ce qui a besoin de vous. Triez par dernière activité, regroupez par projet ou choisissez votre propre ordre. | Un README affiché comme sur GitHub, sur son propre écran. |

| Apparence | Sélecteur de couleur | Thème clair | Thème sombre |
|:--:|:--:|:--:|:--:|
| <img src="docs/images/appearance.png" width="200" alt="Réglages d'apparence avec une couleur d'accentuation personnalisée, la taille du texte et les options de retour tactile"> | <img src="docs/images/accent-picker.png" width="200" alt="Le sélecteur de couleur personnalisée avec une bande de teinte, une zone de luminosité et un champ hexadécimal"> | <img src="docs/images/light.png" width="200" alt="La discussion en thème clair"> | <img src="docs/images/dark.png" width="200" alt="La discussion en thème sombre"> |
| Sept couleurs d'accentuation, ou la couleur de votre choix, et un retour tactile à essayer. | Choisissez une couleur avec la bande et la zone, ou saisissez un code hexadécimal. | Clair, avec un fond papier chaleureux. | Sombre, ou selon le système. |

## Ce que vous pouvez faire

- Discutez avec l'agent : réponses en streaming avec raisonnement, blocs de code et appels d'outil,
  pièces jointes photo/fichier, mentions `@`, commandes et compétences `/`. Toucher le champ sans
  session ouverte en crée ou réutilise une et place le focus.
- Dictez un message sur Android via la reconnaissance vocale du téléphone (modèles hors ligne
  privilégiés, 11 langues, `Ctrl+M` au clavier ; l'audio n'est jamais envoyé au harness).
- Choisissez le niveau de détail : quatre niveaux **Work steps** (**Compact**, **Standard**,
  **Detailed**, **Fully expanded**), visionneuse plein écran avec recherche, traduction automatique
  du raisonnement, **Retry** après un tour échoué (`0.2.2-rc.2+`) et **Rewind** (`dsh-rewind-plugin`).
- Appuyez longuement sur un message, un outil ou un fichier (clic droit sur bureau) pour copier,
  corriger et renvoyer, mentionner, voir le JSON brut ou revenir en arrière ; touchez ailleurs pour
  effacer la sélection.
- Répondez aux demandes : approbations, questions (y compris minutées) et relecture de plans.
- Suivez les travaux longs : objectifs, tâches, file d'attente ou guidage (**Default send mode**),
  tâches en arrière-plan, sous-agents et **Agent Teams** (équipe et tâches en lecture seule).
- Gérez sessions et hôtes : épinglage, appui long pour déplacer, regroupement par projet, tirer pour
  actualiser, **Stop and archive**, **Copy session ID**, et panneau **Remote Control**.
- Analysez les performances dans **Trajectory** avec la barre **Where the time went** et
  l'inspecteur (durées, jetons, JSON brut).
- Recherchez partout avec le même champ : sessions, modèles, commandes, plugins, tâches planifiées
  et fichiers de l'espace de travail.
- Recevez des notifications (fin de tour, objectif, attente de réponse) avec connexion persistante.
- Profitez de l'espace de travail complet : aperçu (Markdown, code, diffs, CSV, JSON, notebooks,
  HTML/SVG isolé, PDF, images, vidéo, audio, archives avec recherche et copie), **Terminal** réel et
  onglet **Browser** isolé pour vos serveurs locaux.
- Gérez le harness : **Models and API keys** (fournisseurs personnalisés OpenAI/Anthropic/Gemini,
  découverte et défauts), **DeepSeek Account** (connexion en un geste sur harness intégré/loopback et
  solde estimé en seconde devise), **Harness settings**, plugins (incl. **Discover**), compléments
  bureau (`dsh-ui-sync`), tâches planifiées et sessions archivées.
- Adapté à tout écran : téléphones, tablettes, pliables (livre et chevalet) et Chromebooks /
  fenêtres bureau avec panneau latéral épinglable et redimensionnable, raccourcis clavier, souris et
  glisser-déposer ou `Ctrl+V`. Voir [`docs/ADAPTIVE.md`](docs/ADAPTIVE.md).
- Personnalisez : design Ink clair/sombre, sept accents ou couleur libre, noir pur OLED, taille de
  texte, haptique testable et **thèmes festifs** optionnels (**Winter**, **Halloween**, **Lunar New Year**).
- Disponible en 11 langues (avec support RTL) ; mise à jour intégrée sur les builds GitHub (via
  Google Play sur le build Play).

Voir le [guide utilisateur](docs/USER-GUIDE.md) (en anglais) et le [journal des modifications](CHANGELOG.md).

## Pas besoin d'ordinateur : le harness sur votre téléphone (bêta)

| Connexion | Installation | Page du harness | Projets | Approbation |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/images/on-device/connect.png" width="160" alt="L'écran Connexion en mode Ce téléphone, avec la carte du harness intégré et son bouton Installer"> | <img src="docs/images/on-device/setup.png" width="160" alt="La page d'installation en train de décompresser, avec l'explication du fonctionnement des commandes sur un téléphone"> | <img src="docs/images/on-device/control.png" width="160" alt="La page du harness avec le choix des commandes, les projets et les mises à jour du harness"> | <img src="docs/images/on-device/projects.png" width="160" alt="Les projets sur ce téléphone, avec un dépôt cloné"> | <img src="docs/images/on-device/approval.png" width="160" alt="Une commande affichée en entier, qui attend votre autorisation ou votre refus"> |
| Une nouvelle installation s'ouvre ici. | Télécharger, vérifier, décompresser, démarrer, se connecter. | Démarrer, arrêter, commandes, mises à jour, stockage, journal. | Cloner, importer, partager et ouvrir dans Fichiers. | Avec Me demander d'abord, chaque commande vous attend. |

**Bêta.** Le harness intégré est nouveau dans la 0.22.0 et a été testé sur des émulateurs et un téléphone Samsung, il ne marche donc peut-être pas encore sur tous les téléphones. Un harness sur votre ordinateur (Réseau local, Relais) ou dans Termux fonctionne toujours comme avant.

L'application peut faire tourner le DeepSeek Harness en son sein : un petit système Linux avec Node.js
et le harness, téléchargé une fois, vérifié par une signature et lancé avec `proot`. C'est le même
harness que sur un ordinateur, avec les mêmes sessions et les mêmes outils.

- **Ce que ça coûte.** Environ 155 Mo à télécharger la première fois et environ 1,1 Go sur le
  téléphone (1,4 Go libres pendant l'installation). Le harness utilise environ 300 à 400 Mo de mémoire
  quand il tourne. Il faut un téléphone 64 bits sous Android 8.0 ou plus récent, et soit un compte
  DeepSeek (**Sign in to DeepSeek** en un geste), soit une clé API (**Paramètres → Models**).
- **Ce qu'il sait faire.** Discussions, agents et sous-agents, fichiers et commandes shell (`git`,
  `node`, `npm`, `curl`, et plus avec `apt-get`), cloner des dépôts Git, et tout ce que l'application
  fait avec un harness sur un ordinateur.
- **Ce qu'il ne sait pas faire.** Lancer des commandes dans un bac à sable (Android n'en permet aucun
  dans une application), accéder à vos photos, téléchargements ou autres applications, ni faire
  tourner un modèle sur le téléphone. Il parle à votre fournisseur de modèles par internet.
- **Commandes.** Vous choisissez ce qui se passe quand l'agent veut lancer une commande : **La
  lancer**, ou **Me demander d'abord**, qui montre chaque commande en entier et attend votre accord
  ou votre refus. Dans les deux cas le harness reste dans l'application ; une commande peut utiliser
  internet et modifier les fichiers et projets du harness lui-même.
- **Vos fichiers.** Les projets vivent dans l'application et apparaissent dans l'application
  Fichiers du système sous **DSH Mobile** : vous pouvez les ouvrir, copier des fichiers dans les deux
  sens ou partager un projet en zip.
- **Mises à jour.** Les nouvelles versions du harness arrivent sans mise à jour de l'application :
  elle vous prévient une fois et les installe quand vous touchez Mettre à jour (ou toute seule en
  Wi-Fi, si vous l'activez). Si une nouvelle version ne démarre pas, la précédente revient.
  L'application elle-même se met à jour depuis **Paramètres, À propos**. Ce sont deux choses distinctes.
- **Le garder en marche.** Android arrête le travail en arrière-plan. La page du harness propose une
  liste de vérifications (notifications, batterie, limite de processus en arrière-plan), et certains
  fabricants demandent leur propre réglage.

Le guide complet, avec un dépannage classé selon les messages de l'application, se trouve dans
[`harness/ON-DEVICE.md`](harness/ON-DEVICE.md) (en anglais).

## iPhone et iPad (Bêta)

<p align="center">
  <img src="docs/images/releases/0.25.0/devices/ios-beta-iphone-ipad.png" alt="DSH Mobile sur iPhone et iPad" width="100%">
</p>

**La bêta iOS est ouverte.** Depuis la 0.25.0, l'application tourne aussi sur iPhone et iPad (sur iPad, la liste et le chat s'affichent côte à côte). Testée uniquement sur simulateur iOS pour l'instant : [ouvrez une issue](https://github.com/sorsama/deepseek-harness-mobile/issues/new) avec votre appareil et version d'iOS.

- **Ce qui marche :** réseau local, appairage relais, liste des sessions, chat, arrêt des réponses, approbations, questions et plans.
- **Pas encore :** pièces jointes, Paramètres, sélecteur de modèle/préréglage, commandes `/`, sous-agents, onglets Trajectory et Files, dictée et notifications. Le harness intégré reste exclusif à Android.
- **Installation :** chargez `DSH-Mobile-<version>-unsigned.ipa` (iOS 15+) avec Sideloadly ou AltStore ; détails dans [docs/IOS.md](docs/IOS.md#installing-on-an-iphone) (un identifiant Apple gratuit doit être resigné tous les 7 jours).

## Premiers pas

### 1. Installer l'application

Téléchargez l'APK depuis la [dernière version](https://github.com/sorsama/deepseek-harness-mobile/releases/latest)
et installez-le. Il vous faut Android 8.0 ou plus récent.

Ou rejoignez la **bêta fermée Google Play** pour recevoir les mises à jour automatiquement. Le build Play utilise un ID de paquet distinct (`com.zyphite.dshmobile` contre `com.labteto.dshmobile` sur GitHub) et s'installe donc côte à côte avec son propre stockage (ré-appairez en changeant). Selon les règles de Google Play, il omet le harness intégré et le metteur à jour interne, et propose un pot de pourboires facultatif au lieu du lien GitHub Sponsors :

<p>
  <a href="https://dshm.zyphite.com/fr/beta"><img alt="Rejoindre la bêta fermée Google Play" src="https://img.shields.io/badge/Google%20Play-Join%20Closed%20Beta-01875F?style=for-the-badge&logo=googleplay&logoColor=white"></a>
</p>

### 2. Rendre le harness accessible

Avec le harness intégré (ci-dessus), rien à configurer ici : choisissez **Ce téléphone** et touchez
**Installer**. Pour utiliser un harness sur un ordinateur, lisez la suite.

Par défaut, le harness n'écoute que sur son propre ordinateur. Choisissez la configuration qui
correspond à l'endroit où se trouvera votre téléphone.

#### Sur le même Wi-Fi que l'ordinateur

Lancez le harness sur l'adresse de l'ordinateur dans le réseau local. Avec le
harness 0.2.1-alpha.2 ou plus récent :

```sh
dsh web --host 192.168.1.20
```

Remplacez `192.168.1.20` par l'adresse réelle de votre ordinateur. Le harness affiche une ligne du
type `dsh web: http://192.168.1.20:3080/?token=…`. Dans l'application, choisissez **Réseau local**,
collez ce lien en entier dans le champ d'adresse (ou touchez le bouton Coller), puis touchez
**Se connecter**. Le jeton contenu dans le lien connecte le téléphone, et le harness apparaît
ensuite sous **Récents** pour les fois suivantes. Les versions plus anciennes du harness ont besoin
d'un petit correctif à la place de `--host` ; voir [`harness/README.md`](harness/README.md).

#### Hors de chez vous

Installez [dsh-relay](https://github.com/sorsama/deepseek-harness-relay), un
plugin du harness qui ajoute un mot de passe, le chiffrement et l'appairage des appareils. Choisissez
ensuite **Relais** dans l'application et scannez le QR code d'appairage. La [page du wiki sur le relais](https://github.com/sorsama/deepseek-harness-mobile/wiki/Relay)
explique la marche à suivre.

#### Câble USB ou émulateur

Lancez `dsh web` sur l'ordinateur, puis `adb reverse tcp:3080 tcp:3080`. Dans
l'application, choisissez **Ce téléphone** et connectez-vous avec le lien affiché par `dsh web`.

#### Sur le téléphone lui-même

Choisissez **Ce téléphone** et touchez **Installer** : l'application télécharge et fait tourner le
harness elle-même, puis se connecte. Voir [`harness/ON-DEVICE.md`](harness/ON-DEVICE.md).

Si vous préférez vos propres versions de Node et du harness, le harness peut aussi tourner dans
[Termux](https://f-droid.org/packages/com.termux/) (ouvrez **Utiliser Termux à la place** sur le même
écran), et l'application peut le démarrer, l'arrêter et se connecter pour vous. Installer Node dans
Termux ne fonctionne pas encore sur tous les appareils ; lisez d'abord [`harness/TERMUX.md`](harness/TERMUX.md).

#### Votre propre reverse proxy HTTPS

Collez son adresse `https://` en mode **Réseau local**. Le proxy
chiffre la connexion, mais il ne vérifie pas qui se connecte. Voir
[`harness/README.md`](harness/README.md).

### 3. Se mettre au travail

Choisissez une session dans la liste (balayez depuis le bord gauche) ou démarrez-en une nouvelle.
Si une connexion échoue, l'application en donne la raison, et la
[page de dépannage](https://github.com/sorsama/deepseek-harness-mobile/wiki/Troubleshooting) du wiki
est organisée selon ces messages.

## Communauté et aide

- **Questions, aide et discussion :** le [serveur Discord](https://discord.gg/KNQSuDfhYv).
- **Bugs et demandes de fonctionnalités :** [GitHub Issues](https://github.com/sorsama/deepseek-harness-mobile/issues).
- **Failles de sécurité :** signalez-les en privé via la [politique de sécurité](https://github.com/sorsama/deepseek-harness-mobile/security/policy), pas sur Discord ni dans une issue publique.
- **Soutenir le projet :** [GitHub Sponsors](https://github.com/sponsors/sorsama).

## Sécurité

Lisez [docs/SECURITY.md](docs/SECURITY.md) avant de vous connecter par le réseau. Un téléphone
connecté peut faire tout ce que l'agent peut faire, et l'agent exécute des commandes sur votre
ordinateur. Autoriser une connexion revient à donner un accès shell.

- Le mode Réseau local vérifie le jeton de connexion, mais ne chiffre rien. Ne l'utilisez que sur
  un réseau de confiance.
- Le mode Relais ajoute le chiffrement et un certificat épinglé, et fonctionne depuis l'extérieur
  de votre réseau.
- Gardez le lien `dsh web` pour vous. Toute personne qui l'a peut se connecter jusqu'au redémarrage
  du harness.
- Le harness intégré reste dans l'application et ne voit pas vos photos, contacts ou autres
  applications, mais ses commandes n'ont pas de bac à sable : une commande peut utiliser internet et
  modifier les fichiers, réglages et clés API enregistrées du harness. Choisissez **Me demander
  d'abord** pour lire chaque commande avant qu'elle ne s'exécute.

## Compatibilité

DSH Mobile est testé avec **DeepSeek Harness 0.2.2-rc.5 à 0.3.0-rc.4**. Les versions plus anciennes du harness, jusqu'à la 0.1.6, fonctionnent encore pour l'essentiel, mais les fonctions récentes demandent un harness récent. Le [tableau de compatibilité](docs/COMPATIBILITY.md) indique quelle version va avec quel harness, runtime, `dsh-relay` et `dsh-ui-sync`.

## Compiler depuis les sources

```sh
./gradlew :app:assembleGithubDebug      # debug APK (what GitHub Releases ship: updater and built-in harness)
./gradlew :app:assembleGithubRelease    # release APK, signed when the keystore environment is set
./gradlew :app:assemblePlayDebug        # the Google Play variant: no in-app updater, no built-in harness
./gradlew :core:jvmTest :mock-harness:test :sharedUi:testDebugUnitTest :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

Les builds de débogage s'affichent sous le nom **DSH Mobile Debug**. Pour compiler iOS sur macOS, voir [`docs/IOS.md`](docs/IOS.md#building-and-running-on-a-mac).

Pour vérifier l'application face à un vrai harness, compilez une copie locale du harness et lancez la suite de conformité (la CI vérifie `0.2.2-rc.5` et `0.3.0-rc.4` sur OkHttp et Ktor) :

```sh
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test
DSH_HARNESS_SRC=/path/to/deepseek-harness ./gradlew :conformance:test -Pdsh.transport=ktor
```

Les builds de release prennent leur version dans le tag git. [CONTRIBUTING.md](CONTRIBUTING.md) décrit la boucle de développement, l'organisation des modules et les étapes de publication.

| Chemin | Contenu |
|---|---|
| `app/` | L'application Android : écrans, variantes (`github` / `play`), connexion, notifications, traductions |
| `sharedUi/` | UI Compose Multiplatform partagée Android/iOS : thème, composants, Connexion/Appairage, sessions, chat, modèles, runtime, shell adaptatif |
| `core/` | Code de protocole Kotlin Multiplatform : DTOs, clients RPC/flux, transports Ktor/OkHttp/Darwin, réglages/compte/marché/ui-sync/taux, pliage d'événements |
| `iosApp/` | Shell SwiftUI, config XcodeGen (`project.yml`) et scripts de build/simulateur iOS |
| `conformance/` | Tests qui lancent un vrai harness et vérifient chaque appel de l'application |
| `mock-harness/` | Faux serveur de harness et fixtures CI |
| `tools/` | Scripts : `capture/`, `icons/`, `shared-strings/`, `brand/`, `play/` |
| `harness/` | Guides d'installation pour le harness intégré, le réseau local et Termux |
| `docs/` | [Index](docs/README.md), [guide utilisateur](docs/USER-GUIDE.md), [architecture](docs/ARCHITECTURE.md), [protocole](docs/PROTOCOL.md), [compatibilité](docs/COMPATIBILITY.md), [iOS](docs/IOS.md), [adaptatif](docs/ADAPTIVE.md), [Play](docs/PLAY-RELEASE.md), [sécurité](docs/SECURITY.md) |

Le plugin de relais a son propre dépôt,
[sorsama/deepseek-harness-relay](https://github.com/sorsama/deepseek-harness-relay).

## Licence

[MIT](LICENSE). Les éléments tiers inclus dans l'application sont listés dans
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). DeepSeek Harness et sa marque appartiennent à
leurs propriétaires. Ce projet n'a aucun lien avec eux.
