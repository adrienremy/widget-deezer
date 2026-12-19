# Widget Deezer

Widget d'écran d'accueil Android qui remplace celui de Deezer. Il lit la session
média de Deezer (comme le panneau de notifications), donc il continue de marcher
quand l'appli Deezer est fermée.

## Fonctions

- Titre, artiste et pochette du morceau en cours, mis à jour en direct.
- Boutons précédent, lecture/pause et suivant.
- Quand Deezer est fermé, le dernier morceau reste affiché. Lecture tente de
  reprendre la musique en arrière-plan, puis ouvre Deezer si ça ne marche pas.
- Un appui sur la pochette ou le titre ouvre Deezer.
- Option : suivre aussi les autres lecteurs quand Deezer ne joue pas.
- Trois dispositions : petit carré (pochette + boutons), large (pochette, titre, boutons)
  ou bande sur une seule ligne d'icônes (toute la largeur de l'écran).

## Installer

1. Sur le téléphone, ouvre la page **Releases** du dépôt et télécharge
   `widget-deezer.apk` (dernière version). Installe-le (autorise l'installation
   depuis le navigateur si Android le demande).
2. Ouvre l'appli **Widget Deezer** et touche **Accès aux notifications**, puis
   active Widget Deezer.
   - Si c'est grisé (« paramètre restreint ») : **Infos sur l'appli** → ⋮ →
     **Autoriser les paramètres restreints**, puis réessaie.
3. Appui long sur l'écran d'accueil → **Widgets** → **Widget Deezer**.

Sur ColorOS, pour plus de fiabilité : Infos sur l'appli Widget Deezer →
Utilisation de la batterie → autoriser l'activité en arrière-plan et le démarrage auto.

## Compilation

Chaque push sur `main` compile l'APK avec GitHub Actions et le publie dans la
release `latest`. Une clé de signature fixe (`signing/`) permet d'installer
chaque nouvelle version par-dessus l'ancienne.
