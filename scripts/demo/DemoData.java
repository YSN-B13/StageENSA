import java.util.List;

final class DemoData {
    static final List<String> STUDENTS = List.of(
        "Aya|El Mansouri", "Yassine|Benjelloun", "Salma|Aït Lahcen", "Ilyas|Berrada",
        "Meryem|Ouhammou", "Hamza|Lahlou", "Nour|El Fadili", "Anas|Bennani",
        "Imane|Alaoui", "Zakaria|Bouaziz", "Ghita|El Harrak", "Othmane|Tazi",
        "Kenza|Chraïbi", "Amine|Lakhdar", "Hajar|Belkacem", "Bilal|Rami",
        "Ikram|Azzouzi", "Adam|El Idrissi", "Manal|Bouzid", "Mehdi|Bensalem",
        "Sara|El Amrani", "Ayoub|Skalli", "Yasmine|Oukacha", "Youssef|El Khatib",
        "Hiba|Lamrani", "Soufiane|Aït Omar", "Rania|Benchekroun", "Nabil|Ouazzani",
        "Sofia|Mouline", "Khalid|El Mernissi", "Chaymae|Ziani", "Ismaïl|Rahmani",
        "Nisrine|Sabri", "Marouane|El Gharbi", "Fatima Zahra|Bakkali", "Reda|Naciri",
        "Asmae|El Ouardi", "Walid|Benkirane", "Rim|Sefrioui", "Achraf|El Hadi");
    static final List<String> TEACHERS = List.of(
        "Souad|El Hariri|Ingénierie des données et qualité des référentiels",
        "Rachid|Bennouna|Apprentissage statistique et validation de modèles",
        "Leïla|Aït Taleb|Visualisation et aide à la décision",
        "Hicham|Driouch|Bases distribuées et traitements par lots",
        "Samira|Oubrahim|Traitement du langage et recherche documentaire",
        "Nadia|El Yacoubi|Architecture logicielle et systèmes distribués",
        "Adil|Boussaid|Interopérabilité des systèmes d’information",
        "Houda|Mekouar|Interfaces accessibles et ergonomie",
        "Karim|Belhaj|Intégration continue et observabilité",
        "Widad|Amrani|Qualité logicielle et tests de contrat");
    // Raison sociale, secteur, ville, contact, description, tuteur, fonction.
    static final List<String> COMPANIES = List.of(
        "Atlas Indice Analytics|Données et conseil|Casablanca|Nawal|El Gnaoui|Conçoit des indicateurs pour les réseaux de distribution régionaux.|Omar|Aït Youssef|Responsable data",
        "Oum Er-Rbia Logistique|Transport et logistique|Béni Mellal|Rida|Abouzaid|Organise le dernier kilomètre des coopératives agricoles du Tadla.|Sanae|El Hamdi|Responsable exploitation",
        "Ribat Flux Numérique|Édition logicielle|Rabat|Najat|Mernissi|Édite des outils de workflow pour les exploitants de réseaux urbains.|Nabil|El Bouzidi|Architecte logiciel",
        "Tadla Maintenance Connectée|Industrie|Khouribga|Mounir|Ouardi|Accompagne les ateliers industriels dans la maintenance d'équipements.|Hakima|Bensouda|Ingénieure maintenance",
        "Argan Boucle Énergie|Énergie|Agadir|Siham|Kettani|Suit la performance des installations solaires de bâtiments tertiaires.|Ali|Ouhaddou|Chef de projet énergie",
        "Fès Paramètre Santé|Services de santé|Fès|Wafae|Slaoui|Développe des outils de gestion pour les cabinets paramédicaux.|Imad|El Amrani|Responsable produit",
        "Cap Malabata Mobilité|Mobilité|Tanger|Younes|Bennasser|Traite les données de desserte de services de transport collectifs.|Nadia|Aït El Cadi|Responsable études",
        "Médina Relay Services|Services numériques|Marrakech|Mouna|Raji|Conçoit des portails de suivi pour les petites structures touristiques.|Sami|Tazi|Chef de projet web",
        "Safranis Agro Systèmes|Agroalimentaire|Meknès|Hanane|Berrichi|Suit les lots de denrées et les contrôles qualité en conditionnement.|Meryem|Zerouali|Ingénieure qualité",
        "Souss Interface Paiement|Technologies financières|Agadir|Oussama|Bahri|Développe des outils de rapprochement de paiements pour les commerces.|Hind|Benali|Ingénieure intégration",
        "Chaouia CartoLab|Géomatique|Settat|Naïma|El Haskouri|Produit des inventaires cartographiques à destination des collectivités.|Mourad|Bouhali|Ingénieur SIG",
        "Taza Atelier Cloud|Infrastructure informatique|Taza|Abdelilah|Mansouri|Industrialise le déploiement d'applications pour des PME régionales.|Kawtar|Rochdi|Responsable plateforme",
        "Moulouya Réemploi|Économie circulaire|Oujda|Dounia|El Kari|Structure la collecte et le réemploi des équipements informatiques.|Hicham|Zouhair|Responsable opérations",
        "Bab Ocean Studio|Conception web|Essaouira|Khadija|Benslimane|Développe des vitrines numériques de proximité pour l'artisanat.|Adnane|Taoufik|Responsable technique",
        "Sebou Services Cartographiques|Géomatique|Kénitra|Houssam|Bennis|Prépare des services de relevés territoriaux et d'inventaire de terrain.|Hanane|Aït Messaoud|Ingénieure SIG");
    static final List<String> IID = List.of(
        "Prévision des volumes en entrepôt|Construire une série quotidienne à partir des mouvements de palettes et comparer les erreurs par dépôt.",
        "Contrôle qualité des historiques de livraison|Détecter les doublons, documenter les règles de rapprochement et produire un rapport hebdomadaire.",
        "Analyse des retards de collecte|Cartographier les délais entre enlèvement et dépôt, puis isoler les causes opérationnelles récurrentes.",
        "Indicateurs de disponibilité des équipements|Transformer des journaux d'intervention en mesures de fréquence et de temps d'arrêt.",
        "Détection de dérives sur données énergétiques|Définir les valeurs de référence, mesurer les écarts et simuler des alertes par bâtiment.",
        "Normalisation des référentiels de mesure|Préparer un dictionnaire, mettre en place des contrôles SQL et publier des exemples reproductibles.",
        "Suivi analytique des mouvements de stock|Structurer les entrées et sorties, consolider les écarts et créer une vue des anomalies.",
        "Catalogue de jeux de données territoriaux|Indexer les ressources, qualifier leur couverture et automatiser les contrôles de métadonnées.",
        "Segmentation des usages d'un portail|Construire des cohortes sur des événements fictifs et restituer les évolutions par mois.",
        "Observatoire du reconditionnement|Mesurer les volumes réemployés et documenter le calcul d'indicateurs comparables.");
    static final List<String> GI = List.of(
        "Portail de planification des interventions|Modéliser le calendrier d'équipe, sécuriser les mutations et tester la gestion des conflits.",
        "API de suivi des tournées techniques|Concevoir la gestion des événements, les contrats de réponse et les contrôles d'accès aux tournées.",
        "Interface de suivi des contrôles qualité|Créer un formulaire accessible, tracer les changements et afficher l'historique par lot.",
        "Intégration continue d'un service métier|Ajouter les contrôles statiques, produire des images reproductibles et documenter le retour arrière.",
        "Gestion des incidents d'exploitation|Implémenter les transitions, les notifications internes et les tableaux de suivi des équipes.",
        "Moteur de rapprochement des règlements|Modéliser les opérations importées, résoudre les correspondances et isoler les écarts à traiter.",
        "Bibliothèque de composants accessibles|Créer les composants de formulaire, vérifier les interactions clavier et décrire leur intégration.",
        "Console de gestion des référentiels|Organiser les droits de modification, historiser les versions et vérifier les imports.",
        "Intégration d'un agenda multi-sites|Aligner les calendriers, gérer les conflits et préparer des exemples d'intégration.",
        "Portail de déclaration du matériel réemployé|Concevoir le suivi des articles, la consultation publique agrégée et les scénarios d'erreur.");
    static final List<String> CONTEXTS = List.of(
        "Pilote régional", "Industrialisation", "Extension multi-site", "Suivi des opérations");
    private DemoData() {}
}
