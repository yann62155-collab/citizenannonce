# Citizen Annonce (citizenannonce)

Annonces serveur **façon FiveM** : une commande en jeu affiche l'annonce chez tous les joueurs connectés.

- Minecraft 1.21.1 · NeoForge 21.1.215 · Java 21
- **Mod serveur uniquement** : rien à installer chez les joueurs (PC et Xbox/Bedrock via Geyser voient l'annonce).

## Ce que voient les joueurs
1. **Grand titre** au centre de l'écran (ex. « ANNONCE DU ROYAUME ») avec le message en sous-titre
2. **Barre en haut de l'écran** avec le message complet, qui se vide comme un compte à rebours
3. **Message encadré dans le chat** (pour le relire plus tard)
4. **Son** (cloche, cor d'alerte…) selon le type

Un joueur qui se connecte pendant une annonce voit quand même la barre du haut.

## Commandes (OP niveau 2)
| Commande | Effet |
|---|---|
| `/annonce <message>` | Annonce du Royaume (doré, cloche) |
| `/annonce alerte <message>` | Alerte (rouge, cor) |
| `/annonce info <message>` | Information (bleu) |
| `/annonce evenement <message>` | Événement (violet) |
| `/annonce titre "<titre>" <message>` | Titre personnalisé, ex. `/annonce titre "Garde royale" Les portes de la capitale ferment à minuit` |
| `/annonce types` | Liste des types |
| `/annonce recharger` | Recharge la config sans redémarrer |
| `/annonce` ou `/annonce aide` | Aide |

Codes couleur acceptés dans le message : `&c` rouge, `&e` jaune, `&a` vert, `&l` gras…

## Configuration : `config/citizenannonce.json`
| Clé | Défaut | Rôle |
|---|---|---|
| `dureeSecondes` | 10 | Durée d'affichage (3 à 120) |
| `afficherTitre` | true | Grand titre au centre |
| `afficherBarre` | true | Barre en haut de l'écran |
| `afficherChat` | true | Message encadré dans le chat |
| `afficherAuteur` | false | Ajoute « — pseudo » sous l'annonce dans le chat |
| `longueurMaxSousTitre` | 40 | Au-delà, le sous-titre est raccourci (le message complet reste dans la barre et le chat) |
| `autoriserCodesCouleur` | true | Codes `&` dans les messages |
| `typeParDefaut` | annonce | Type utilisé par `/annonce <message>` |
| `types` | annonce, alerte, info, evenement | Pour chaque type : `entete`, `couleur` (GOLD, RED, AQUA…), `couleurBarre` (YELLOW, RED, BLUE, PURPLE…), `son` (ex. `minecraft:block.bell.use`, `""` = aucun) |

Tu peux ajouter tes propres types dans `types` (ex. `"taverne"`), puis `/annonce recharger` : `/annonce taverne Tournée générale ce soir !` marche aussitôt.
