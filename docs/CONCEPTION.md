# Notepro — Conception

## 1. Analyse des références
- **Barre supérieure verte** (≈ `#1F8A4A`), petite icône ronde + titre de la page à gauche, **menu ☰ à droite**.
- Fond blanc / gris clair, listes en **cartes à bordure fine**, peu d'ombres, texte sombre lisible.
- Chaque élément lié à une matière porte une **barre de couleur verticale** (couleur de la matière).
- Organisation par rubriques : Accueil, Emploi du temps (vue jour + navigation ◀ ▶), Cahier de textes
  (contenu des cours / travail à faire), Notes (détail, moyennes), Vie scolaire, Informations.
- Aucun logo ni ressource graphique de PRONOTE n'est repris : icône, papillon et couleurs de Notepro sont originaux.

## 2. Architecture technique
| Couche | Choix |
|---|---|
| Langage / UI | Kotlin, **Jetpack Compose** (Material 3 restylé « classique ») — natif, pas de WebView |
| Navigation | Navigation Compose, tiroir latéral (ouvert depuis ☰ à droite), sous‑menus dépliables |
| Données | **Room (SQLite)** hors ligne — tables : professeurs, matières, cours, devoirs/évaluations, notes, contenu des cours, vie scolaire, informations, paramètres |
| État | `AppViewModel` unique exposant des `StateFlow` Room → toute modification est visible immédiatement partout |
| Sauvegarde | Export / import **JSON** via le sélecteur de fichiers Android (aucune permission requise) |
| Build | Gradle (AGP 9), APK signé `app/release` |

Packages : `data/` (entités, DAO, base, sauvegarde, données d'exemple), `ui/theme`, `ui/components`, `ui/screens` (consultation), `ui/admin` (personnalisation), `util/`.

## 3. Pages
- **Page d'accueil** : en‑tête élève (nom, classe, établissement, date) + cartes : Prochains cours, Travail à faire, Dernières notes, Évaluations à venir, Informations. Chaque carte ouvre sa rubrique.
- **Emploi du temps** : vue jour, flèches ◀ ▶, balayage horizontal, puces L‑M‑M‑J‑V‑S, indication Semaine A/B, cours en cartes (horaires, matière, professeur, salle, statut « Prof. absent », « Cours annulé »…).
- **Cahier de textes** : onglets *Contenu des cours* / *Travail à faire*.
- **Travail à faire** : devoirs groupés par date de rendu, case « Fait », difficulté, filtre « restant / tout ».
- **Notes** : sélecteur de période (T1/T2/T3/Année), onglets *Par matière*, *Par date*, *Moyennes* (moyenne par matière + générale).
- **Matières** : liste avec couleur, professeur, moyenne ; détail matière (cours, devoirs, notes).
- **Absences** : absences et retards (justifiés ou non) + compteurs.
- **Vie scolaire** : récapitulatif, punitions, observations, encouragements.
- **Informations** : liste (non lues en gras, importantes signalées) + lecture.
- **Paramètres** : profil élève, semaines A/B, période en cours, sauvegarde / restauration / réinitialisation, à propos.
- **Personnalisation** : hub d'administration (voir §4).

## 4. Personnalisation
Rubrique **Personnalisation** du menu → une liste par type de donnée, avec bouton **＋**, appui = modifier, menu ⋮ = dupliquer / déplacer / supprimer (avec confirmation).
- **Emploi du temps** : matière, professeur (par défaut celui de la matière), salle, heure début/fin, un ou plusieurs jours (création multiple), semaine : *toutes / A / B / une semaine précise* (→ un EDT différent par semaine), statut, mémo. Action **Déplacer** (jour + heure, durée conservée) et **Dupliquer**.
- **Matières** : nom, couleur (palette + code hex), professeur associé.
- **Professeurs** : nom, matières associées.
- **Devoirs / évaluations** : type, matière, description, donné le, pour le, difficulté, durée, fait/non fait.
- **Notes** : matière, intitulé, date, période, note / barème, coefficient, moyenne de classe, commentaire, statut (Abs., Disp., N.Not.).
- Aussi : contenu des cours, vie scolaire, informations, profil.

Toutes les écritures passent par Room ; les écrans observent des `Flow` → mise à jour instantanée.
