# Journal d'étude — Comparateur de programmes 2027

> **À quoi sert ce fichier.** C'est la mémoire de la **réflexion** du projet, pour écrire à la fin une série
> de posts LinkedIn : faire connaître le site, et surtout montrer comment on choisit un modèle, quels
> critères et compromis entrent en jeu, et comment on améliore pas à pas la pertinence de l'analyse.
>
> **Règles de mise à jour (pour Claude et Alan).**
> - Consigner le **raisonnement** : la question posée, les options, le critère qui a tranché, le compromis accepté,
>   ce qu'on a appris. Les chiffres seulement quand ils servent un argument.
> - Garder les erreurs et les surprises : elles font les meilleurs posts.
> - Chaque évolution du prompt va dans « Évolution du prompt » : ce qui a changé, et pourquoi.
> - Ne pas réécrire le passé : ajouter une entrée qui corrige ou complète.

---

## Le projet en quelques lignes

- Un site qui récupère les programmes des candidats à la présidentielle 2027 et les compare avec l'IA.
- Projet portfolio d'Alan, développeur Java/Spring qui se forme à l'AI engineering.
- Principe non négociable : **neutralité et sourçage**. Aucune mesure affichée sans sa citation exacte.
- Contrainte de calendrier : fin 2026, la plupart des candidats n'ont pas encore publié de programme complet.

## Fil rouge des posts envisagés

1. **Pourquoi la neutralité est d'abord un problème technique** : ce qu'on interdit à l'IA (noter, juger, estimer un coût) et pourquoi.
2. **Choisir un modèle, c'est choisir des critères** : fidélité aux sources avant intelligence brute, puis coût et stabilité.
3. **Mesurer plutôt que croire les fiches techniques** : construire un banc d'essai, même petit.
4. **Ce que le prompt ne peut pas garantir** : pourquoi chaque sortie du LLM est revérifiée par du code.
5. **Améliorer un prompt par les erreurs** : chaque version corrige une erreur réellement observée.
6. **Les pièges d'un comparatif de modèles** : texte trop facile, unités non comparables, biais du testeur.
7. **Expérimenter avec l'IA sans exploser son budget** : estimer avant de lancer, monter par paliers, plafonner, ne jamais payer deux fois.
8. **« Je développe avec Claude, et c'est GPT qui mène mon banc d'essai »** : l'outil qu'on utilise au quotidien
   n'est pas forcément le meilleur pour la tâche du produit. Laisser les mesures trancher, pas les préférences ;
   et ne pas surinterpréter un écart d'un passage sur un seul essai.

---

## Critères de choix d'un modèle

Par ordre de priorité, et pourquoi :

1. **Fidélité aux sources.** Sur un sujet politique, une citation inventée ou un montant mal attribué discrédite tout le site. C'est le critère éliminatoire.
2. **Exhaustivité.** Oublier des mesures d'un candidat est une forme de biais.
3. **Stabilité.** Si deux passages sur le même texte donnent des résultats différents, la comparaison entre candidats n'est plus équitable.
4. **Neutralité des formulations.** Résumés descriptifs, sans reprendre le vocabulaire de campagne.
5. **Coût**, puis **vitesse** : secondaires pour un traitement fait une fois par programme, mais décisifs pendant le développement, où l'on relance souvent.

Critères écartés volontairement : la « qualité d'analyse » ou la capacité à juger une mesure. On ne demande pas à l'IA d'avoir un avis.

## Compromis identifiés

- **Modèle haut de gamme ou économique ?** Piste retenue : un modèle économique pendant le développement, et le meilleur compromis fidélité/coût pour l'extraction finale. On ne tranche qu'après des mesures sur de vrais programmes.
- **Un seul fournisseur ou plusieurs ?** On compare Anthropic et OpenAI sur deux gammes chacun, pour séparer l'effet du fournisseur de l'effet de la gamme.
- **Changer de modèle en cours de projet** oblige à tout réextraire : sinon les candidats ne sont pas traités de la même façon. Le choix doit donc être fait tôt et documenté.
- **Faire confiance au modèle ou vérifier ?** Toujours vérifier par du code ce qui peut l'être, même quand le modèle semble fiable. Le prompt oriente, le code garantit.
- **Règle simple ou règle parfaite ?** Un garde-fou simple qui rate quelques cas rares vaut mieux qu'aucun garde-fou.

## Évolution du prompt

- **v1** — Extraire chaque mesure avec une citation mot pour mot, un résumé neutre, un thème imposé et le chiffrage annoncé ; ignorer slogans et constats ; ne jamais estimer un montant.
- **v2** — *Erreur observée* : un coût annoncé pour une mesure a été reporté sur la mesure voisine.
  *Changement* : un montant ne s'applique qu'à la mesure à laquelle le texte le rattache explicitement, et la citation doit inclure le passage chiffré.
  *Effet* : l'erreur a disparu sur l'essai suivant.
- **v3** — *Erreur observée* : un modèle a pris un paramètre de la mesure (« 5 % ») pour un coût.
  *Changement* : le chiffrage désigne uniquement le coût ou le financement budgétaire en euros, pas les pourcentages, plafonds ou quantités qui décrivent la mesure.
  Doublé d'un garde-fou dans le code (voir ci-dessous).
  *Effet* : le prompt seul a suffi. Les quatre modèles ne renvoient plus que les deux vrais coûts, et GPT Sol
  ne mélange plus paramètres et montants. Le garde-fou n'a pas eu à intervenir : il reste un filet de sécurité.
  *Leçon* : des contre-exemples concrets dans le prompt (« une hausse de 5 % n'est pas un chiffrage ») corrigent
  mieux qu'une définition abstraite.

- **v4** — *Erreur observée* : deux modèles ont fusionné plusieurs montants en une phrase de synthèse
  (« 5 milliards (…), 2,5 milliards (…) et 1 milliard (…) »), rejetée car plus recopiée mot pour mot.
  *Changement* : un chiffrage est un seul passage continu recopié tel quel, même s'il contient plusieurs
  montants ; ni regroupement, ni résumé, ni étiquettes ajoutées.
  *Effet* : 100 % des chiffrages vérifiés pour les deux modèles retenus, plus aucun montant fusionné ; pas de
  régression de couverture pour le modèle de production (au niveau de ses meilleurs essais), le modèle économique
  reste dans sa marge habituelle. Un seul essai : à surveiller lors des prochains bancs.

## Garde-fous côté code (ce que le prompt ne garantit pas)

- **Vérification des citations** : chaque citation est recherchée dans le texte source, sans IA. Seules les différences typographiques sont tolérées.
- **Vérification des chiffrages** : un montant n'est validé que s'il figure dans la citation de sa propre mesure.
- **Nettoyage des sorties** : un modèle a écrit le texte « null » au lieu de laisser un champ vide. « Sortie structurée » ne veut pas dire « données propres ».
- **Limite découverte** : le code vérifie *d'où vient* une information, pas *ce qu'elle signifie*.
- **Garde-fou sémantique minimal** : un chiffrage doit contenir une somme d'argent (euro, €, million, milliard). Règle simple, assumée imparfaite : elle peut rejeter un financement décrit sans montant, mais elle élimine les paramètres pris pour des coûts.

## Réflexion sur les coûts

- **Deux budgets à ne pas confondre.** L'abonnement de l'outil de développement (l'assistant de code) et la facturation à l'usage des API appelées par le site. Le premier ne paie pas le second.
- **Estimer avant de dépenser.** Chaque banc d'essai peut d'abord tourner en simulation : il calcule un plafond pessimiste sans appeler aucun modèle. On ne lance rien dont on ne connaît pas le coût maximum.
- **Monter par paliers.** Texte fictif d'abord (quelques centimes), puis un vrai programme, puis le banc complet, en décidant à chaque palier si le suivant vaut la dépense.
- **Plafonner ce qui peut déraper.** Nombre maximum de tokens générés par appel, une seule relance en cas d'échec (chaque tentative est facturée), raisonnement étendu réduit au minimum (il est facturé comme de la sortie et n'apporte rien à une extraction).
- **La vraie protection est chez le fournisseur.** Recharge automatique coupée et limites de dépense dans les consoles : le suivi dans le code sert à surveiller, pas à bloquer.
- **Ne pas surconstruire le suivi.** Un tableau de bord de consommation aurait demandé une interface et un accès administrateur : c'est un deuxième produit. Le coût de chaque appel figure simplement dans le rapport du banc d'essai.
- **Comparer en argent, jamais en tokens.** Chaque fournisseur découpe le texte à sa façon, et certains tarifs changent au-delà d'une longueur de texte (le classement des modèles peut s'inverser sur un programme long).
- **Ne jamais payer deux fois.** Chaque extraction est enregistrée dès qu'elle se termine, et les meilleures seront réimportées en base plutôt que relancées.
- **Le vrai coût, c'est l'itération sans méthode.** En production, chaque programme n'est extrait qu'une fois : le coût est marginal. Ce qui coûte, c'est de relancer au hasard pendant le développement, d'où les modèles économiques pour itérer.
- **Pistes non encore exploitées** : cache de prompt pour les répétitions sur un même texte, traitement par lots (moins cher, mais différé).

---

## Décisions

- **Pas de jugement de valeur par l'IA.** « Progrès social » est un critère orienté : on compare sur des axes descriptifs (ce qui change, pour qui), et on n'utilise que les chiffrages annoncés par les candidats.
- **Sécuriser l'IA avant tout le reste.** Le vrai risque du projet est la fiabilité de l'extraction : banc d'essai d'abord, base de données et interface ensuite.
- **Même prompt pour tous les modèles et tous les candidats.** C'est une condition de l'équité.
- **Petit budget, gros garde-fous.** Voir « Réflexion sur les coûts ».
- **Trouver les programmes : un registre validé plutôt qu'une IA qui cherche (30/11/2026).** Laisser un modèle
  chercher « le programme de X » sur internet risque de ramener un faux document, une version périmée ou un résumé
  partisan, et de trouver plus facilement certains candidats que d'autres (biais de couverture). Décision : un
  registre de sources officielles validé par un humain ; tout le reste (téléchargement, conversion, détection des
  changements, extraction) est automatisé. L'IA pourra plus tard *proposer* des sources, jamais les ajouter seule.
- **Relationnel ou base vectorielle ? Les deux, pour des raisons différentes (30/11/2026).** Le site affiche des
  faits sourcés et versionnés : il faut des tables, des liens et un historique. Les vecteurs servent à autre chose :
  rapprocher des mesures qui parlent du même sujet avec d'autres mots, et la recherche en langage naturel (RAG).
  PostgreSQL + pgvector réunit les deux dans une seule base ; une base vectorielle dédiée n'apporte rien à cette
  échelle. Pour le RAG, deux garde-fous prévus : indexer des mesures déjà vérifiées plutôt que du texte brut, et
  chercher les meilleurs résultats *par candidat* pour qu'un programme plus long ne soit pas surreprésenté.
- **La traçabilité devient structurelle.** Chaque mesure en base est reliée à l'extraction qui l'a produite
  (modèle, version du prompt, coût) et à la version exacte du texte (empreinte SHA-256). Une source sans URL
  officielle est refusée : le principe « aucune mesure sans source vérifiable » est appliqué par le code.
- **Quels documents comparer ? Les plus récents et de même nature (07/12/2026).** Fin 2026, aucun candidat n'a
  publié de programme complet : un parti propose sur son site son programme des législatives 2024, un autre un
  document budgétaire d'octobre 2026. Comparer un programme de 2024 à un budget de 2026 serait biaisé (époque,
  contexte et nature différents). Règle éditoriale inscrite dans le registre : pour chaque candidat, seulement les
  programmes et budgets les plus proches de la présidentielle, en pointant vers le document lui-même. La recherche
  des documents a aussi montré qu'un site de parti peut renvoyer vers un site de campagne vide : d'où la validation humaine.
- **Le collecteur : du code, pas de l'IA (07/12/2026).** Télécharger, convertir, nettoyer et détecter les changements
  sont des tâches déterministes : aucun modèle n'intervient avant l'extraction. Le robot s'identifie, respecte le
  robots.txt des sites et espace ses requêtes. Le document original est gardé en base comme preuve. L'extraction
  payante ne se déclenche que sur demande et une seule fois par texte, modèle et prompt.
- **Empreinte sur le texte, pas sur le fichier.** Un PDF peut être régénéré sans qu'un mot change (métadonnées, date) :
  une empreinte du fichier relancerait une extraction payante pour rien. Revers assumé : modifier le nettoyage change
  le texte, donc l'empreinte, de tous les documents. Le nettoyage doit donc être stable et mesuré avant d'être changé.
- **Un programme publié en pages web : suivre le sommaire, garder un chapitre = une source (14/12/2026).** Un
  candidat publie son livre programme sous forme de sommaire et de 30 pages (parties et chapitres), sans PDF.
  Options : inscrire 30 URL à la main (fragile, un nouveau chapitre passerait inaperçu), tout fusionner en un seul
  texte (une mesure ne pointerait plus vers sa page, et la moindre retouche relancerait l'extraction de tout le livre),
  ou suivre le sommaire en gardant chaque page comme source distincte. Choix : la troisième. Le sourçage reste précis
  (lien direct vers le chapitre), seul un chapitre modifié est réextrait, et le texte du sommaire est lui-même versionné
  pour repérer un chapitre ajouté ou renommé. Règle de suivi volontairement étroite : même site, sous l'adresse du
  sommaire, un seul niveau ; ce n'est pas un robot d'exploration. Le livre fait désormais foi pour ce candidat :
  le document budgétaire utilisé pour le banc d'essai est retiré du registre (le livre est plus complet).
- **Embeddings : pas de modèle local, et un mini-banc plutôt qu'un gros (15/12/2026).** Un modèle d'embedding local
  (Ollama) est gratuit en développement, mais en production il faudrait l'héberger à côté du site : serveur plus gros,
  un service de plus à maintenir, pour économiser une fraction de centime par mois d'API. Décision : modèles par API
  uniquement. Et pas de banc lourd : les bons modèles d'embedding diffèrent peu et coûtent presque rien, donc un gros
  banc changerait rarement la décision. En revanche, un petit jeu de paires étiquetées à la main est indispensable pour
  régler ce qui compte davantage : le seuil de distance (en dessous duquel on affiche « ce candidat ne s'est pas
  prononcé », un réglage qui touche directement la neutralité) et le contenu vectorisé (résumé, citation, les deux).
  Leçon de méthode : la taille d'un banc d'essai se proportionne à ce qu'il peut faire changer.
- **Choix des modèles validé (22/11/2026).** GPT Sol pour l'extraction finale (meilleure couverture, très stable,
  environ 8 centimes par document), GPT Luna pendant le développement (bon marché et rapide). Le choix est inscrit
  dans la configuration (modèle par défaut selon l'environnement), pas seulement dans ce journal : changer de modèle
  devient un acte explicite et tracé. À réexaminer si d'autres documents ou candidats contredisent le banc d'essai.

## Enseignements des essais

- **Un texte de test trop simple ne départage personne.** Sur un programme fictif court, les quatre modèles font un sans-faute : les différences apparaîtront sur de vrais programmes, longs et ambigus.
- **Les modèles ne se trompent pas tous de la même façon.** L'un mal attribue un montant, un autre confond paramètre et coût, un autre écrit « null » en texte. Chaque erreur a nourri soit le prompt, soit un garde-fou.
- **On ne compare pas des tokens entre fournisseurs.** Pour un même texte, les compteurs diffèrent du simple au double : seul le coût en euros ou en dollars est comparable.
- **Premier vrai document : la fidélité n'est plus ce qui départage (22/11/2026).** Sur un document thématique
  réel (finances publiques, ~34 000 caractères, des dizaines de montants), tous les modèles qui ont abouti ont
  100 % de citations et de chiffrages vérifiés. Les garde-fous et le prompt font leur travail ; la différence se
  joue ailleurs.
- **L'exhaustivité devient le critère clé.** En regroupant les citations de tous les modèles par passage du texte,
  on obtient 36 propositions distinctes. Le modèle économique d'OpenAI en couvre 35, le haut de gamme d'Anthropic 34,
  l'économique d'Anthropic 29 (dont l'oubli d'une mesure majeure sur les retraites). **Le plus cher n'est pas le plus
  complet**, et le moins cher du lot (quelques dixièmes de centime) fait jeu égal avec le plus cher.
- **Compter les mesures ne suffit pas.** Un modèle découpe plus finement qu'un autre (47 mesures pour 34 passages
  contre 45 pour 35) : le nombre brut de mesures mesure la granularité, pas l'exhaustivité. Il faut mesurer la
  couverture des passages.
- **Aucun modèle ne voit tout.** Chacun manque au moins un passage trouvé par les autres. Piste : combiner plusieurs
  extractions (union vérifiée) plutôt que choisir un seul modèle.
- **Limite de la mesure.** La référence est l'union de ce que les modèles ont trouvé : une proposition manquée par
  tous reste invisible. Il faudra une **référence annotée à la main** sur au moins un document pour mesurer
  l'exhaustivité réelle.
- **La fiabilité technique est aussi un critère.** Le modèle haut de gamme d'OpenAI a échoué sur le vrai document
  (requête interrompue après plusieurs minutes), alors qu'il passait sur le texte court. Un modèle qui ne répond pas
  sur un long texte ne vaut rien, même s'il est bon.
- **Les modèles ne classent pas les mêmes mesures dans les mêmes thèmes.** Une même proposition (équipements
  anti-incendie) est rangée en « Écologie » par un modèle et en « Sécurité » par un autre. Comme le site comparera
  les candidats par thème, la cohérence du classement est un critère à part entière, et la liste des thèmes ou
  leurs définitions dans le prompt devront être précisées.
- **Se méfier de ses propres attentes.** Le modèle économique d'OpenAI devance de peu le haut de gamme d'Anthropic,
  ce qui a surpris (le projet est développé avec Claude). Mais un passage d'écart sur un seul essai n'est pas
  significatif ; restent à mesurer la stabilité, la neutralité des résumés (conditionnel « serait créé » contre
  affirmation « la mesure crée »), la granularité et la cohérence des thèmes avant de désigner un modèle.
- **Trois répétitions renversent le classement (22/11/2026).** Avec 3 passages par modèle, la référence passe de
  36 à 45 propositions distinctes, et le podium change : le haut de gamme d'OpenAI (qui avait échoué au premier
  essai) couvre en moyenne ~92 % des propositions, l'économique d'OpenAI ~83 %, le haut de gamme d'Anthropic ~79 %,
  l'économique d'Anthropic ~68 %. **Les conclusions tirées d'un seul essai étaient fausses** : un essai unique
  donne une référence trop petite et un classement au hasard.
- **La stabilité devient un critère d'équité.** Deux modèles retrouvent ~95 % des mêmes propositions d'un essai
  à l'autre ; le moins stable varie de 7 propositions selon le tirage. Pour un comparateur politique, c'est
  rédhibitoire : un candidat ne doit pas perdre des mesures selon le hasard du modèle.
- **Combiner des modèles rapporte peu.** Réunir les extractions du meilleur modèle et d'un modèle économique ne
  gagne que ~2 points de couverture. En revanche, lancer deux fois le petit modèle (moins d'un centime) monte à
  ~88 % : la répétition d'un modèle bon marché est une alternative sérieuse.
- **Le garde-fou « somme d'argent » a servi pour de vrai** : un modèle a proposé « 700 000 rénovations par an »
  comme chiffrage, et la règle l'a rejeté. Elle a aussi produit deux faux rejets : des modèles ont fusionné
  plusieurs montants en une seule phrase de synthèse, qui n'est plus recopiée mot pour mot. Piste de prompt :
  un chiffrage est un passage recopié, jamais une synthèse.
- **Choix provisoire.** Le haut de gamme d'OpenAI pour l'extraction finale (meilleure couverture, très stable,
  quelques centimes par document), l'économique d'OpenAI pendant le développement. À confirmer sur d'autres
  documents et d'autres candidats, avec une référence annotée à la main, la neutralité des résumés et la
  cohérence des thèmes.
- **Voir pour comprendre.** Les chiffres agrégés (taux de couverture) disent *qui* est meilleur, une vue passage
  par passage dit *pourquoi* : on y repère en quelques secondes les oublis, les découpages différents et les
  thèmes incohérents. L'outil d'analyse fait partie de la méthode.
- **Les relances cachées multiplient les coûts.** Le client OpenAI relançait seul jusqu'à 3 fois une requête en
  échec, en plus de la relance prévue par le framework : une requête longue qui expire peut être facturée plusieurs
  fois sans qu'on le voie. Délais et nombre de relances doivent être fixés explicitement, à chaque niveau.
- **Vérifier qu'on mesure la bonne version.** Un essai a tourné sur l'ancien code sans qu'on s'en rende compte
  (la compilation n'avait pas pris les derniers fichiers). C'est le nombre de tokens d'entrée, plus élevé avec le
  nouveau prompt, qui a servi d'empreinte. Un comparatif doit toujours pouvoir prouver quelle version il évalue.
- **Mesurer la conversion automatique avec les citations déjà vérifiées (07/12/2026).** Pour savoir si la conversion
  automatique d'un PDF vaut la conversion faite à la main, on a rejoué les citations d'une extraction réelle contre le
  texte produit par le collecteur. Premier essai : 52 sur 57 retrouvées. Chaque échec désignait un défaut précis :
  les titres courants de section en haut de page (différents d'une section à l'autre, donc invisibles pour une règle
  « ligne présente sur la moitié des pages ») et un mot coupé juste avant un changement de page. Après correction :
  57 sur 57, sans aucune intervention humaine. Une citation vérifiée sert donc deux fois : contre l'hallucination,
  et comme test de non-régression de toute la chaîne de préparation.
- **Un nettoyage trop zélé détruit les tableaux.** Une règle « ligne répétée sur beaucoup de pages = en-tête » aurait
  supprimé les montants et intitulés de colonnes d'un document budgétaire fait de tableaux. Les en-têtes ne sont donc
  cherchés qu'en haut et en bas des pages, un nombre seul n'est retiré que s'il ressemble au numéro de la page,
  et une ligne contenant une somme d'argent n'est jamais retirée.
- **Le coût n'est pas un frein pour expérimenter.** Les essais sur texte court coûtent quelques centimes. Ce qui coûte, c'est de relancer sans méthode.

---

## Pistes et questions ouvertes

- Les modèles économiques restent-ils fidèles sur un programme long et dense ?
- Quelle stabilité d'une répétition à l'autre, et à partir de quel écart devient-elle un problème d'équité ?
- Comment découper un programme trop long sans perdre la fiabilité des citations ?
- Faut-il faire relire les extractions par un second modèle, ou garder une vérification purement déterministe ?
- **Graphiques et schémas (piste du 22/11/2026).** Ils portent beaucoup d'information, et les modèles savent lire
  des images. Mais un graphique ne se « cite » pas : la vérification mot pour mot ne s'applique plus.
  Dans les documents réels, les graphiques servent surtout le constat, les chiffrages sont dans le texte et les encadrés.
  Trois options, de la plus sûre à la plus ambitieuse : (1) afficher le visuel original à côté des mesures, sans IA ;
  (2) faire lire le graphique par un modèle, et vérifier que chaque nombre existe dans la couche texte de la page,
  avec un niveau de confiance distinct ; (3) faire décrire les schémas comme explication, jamais comme mesure.
  Décision : mesurer d'abord la qualité sur le texte, cœur du site ; puis option 1 (afficher les visuels originaux
  à côté des mesures, sans interprétation par l'IA). L'option 2 reste une éventuelle seconde étude du banc d'essai.
- **Préparer les sources fait partie de la qualité.** La conversion PDF → texte conditionne la vérification :
  mots coupés en fin de ligne, appels de note collés aux nombres, en-têtes au milieu des phrases font rejeter des
  citations correctes. Le nettoyage a même failli supprimer un encadré de chiffrages : toute règle automatique
  se contrôle sur ce qu'elle retire.
