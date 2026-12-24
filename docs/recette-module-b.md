# Recette du module B : contenus religieux

Matériel : l'application lancée sur la machine cible (TV ou mini-PC), avec un compte admin.

## Une journée complète
- [ ] Le bandeau alterne versets et hadiths toute la journée, sans répétition immédiate.
- [ ] À l'adhan, une dua « après l'adhan » s'affiche, puis une dua « avant l'iqama ».
- [ ] À l'iqama, le bandeau revient aux versets et hadiths.
- [ ] Après la fin de la prière, les adhkar défilent seuls, le compteur va jusqu'à 33, puis l'écran se ferme.
- [ ] Après Fajr : adhkar du matin ensuite. Après Asr : adhkar du soir ensuite.
- [ ] Un verset de plus de 200 caractères reste lisible, sans dépasser la zone.
- [ ] Le texte arabe s'affiche de droite à gauche, avec les lettres liées.

## Vendredi
- [ ] Les duas et les adhkar fonctionnent aussi pour la prière du vendredi.

## Réglages (fenêtre admin, F10, onglet « Contenus »)
- [ ] Ajouter, modifier, supprimer, désactiver, réordonner un contenu, puis « Enregistrer » : effet immédiat, sans redémarrage.
- [ ] « Annuler » ne change rien.
- [ ] Changer la durée d'un verset, d'un hadith, des adhkar : pris en compte.
- [ ] Désactiver les adhkar du matin (ou du soir) : ils ne s'affichent plus.
- [ ] Changer la police du texte arabe : le bandeau change sans redémarrage.
- [ ] Exporter les contenus, modifier, réimporter : tout revient.
- [ ] Importer un fichier invalide : message d'erreur, rien n'est modifié.
- [ ] « Vérifier les textes » : aucune erreur affichée.
- [ ] Redémarrer l'application : tous les réglages et contenus sont conservés.
- [ ] Ajouter une annonce (type ANNOUNCEMENT) : une bande défile sous le bandeau, sans saccade. Désactiver toutes les annonces : la bande disparaît.
- [ ] Une annonce en arabe défile de la gauche vers la droite, une annonce en français de la droite vers la gauche.
- [ ] Changer la vitesse des messages défilants (onglet Contenus) : appliquée au message suivant. Laisser tourner une heure : aucun à-coup.
## Robustesse
- [ ] Couper le courant (ou fermer brutalement) pendant un enregistrement : au redémarrage, `contents.json` est intact (ou revient à la sauvegarde `.bak`).
- [ ] Remplacer `contents.json` par un fichier cassé : l'application démarre quand même avec la dernière sauvegarde.
- [ ] Sans Internet : tout le module B fonctionne.
- [ ] Texte arabe identique sous Windows et sous Linux (police Amiri intégrée).

## Textes (avant livraison)
- [ ] Au moins 20 versets, 10 duas, 20 hadiths, relus par une personne compétente (signes diacritiques, sources).
- [ ] « Fiche de relecture » imprimée, relue et signée.
- [ ] Plus aucun contenu « provisoire » (retirer `@Disabled` du test `lesContenusLivresNeContiennentPlusDeTextesProvisoires`).
- [ ] Police Amiri : fichier `OFL.txt` livré avec l'application.