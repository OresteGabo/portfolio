package dev.orestegabo.portfolio.investments

// English source phrases are stable presentation keys; never use translated values as API identifiers.
// Encounter order breaks ties between sentence templates with the same source length.
internal val frenchStrings: Map<String, String> =
    mapOf(
        "Only saved purchases are shown." to "Seuls les achats enregistrés sur cet appareil sont affichés.",
        "Checking connection…" to "Vérification de la connexion…",
        "Portfolio value" to "Valeur du portefeuille",
        "Saved portfolio" to "Portefeuille enregistré",
        "Read-only · May be out of date" to "Lecture seule · Peut ne pas être à jour",
        "Saved {0}" to "Enregistré le {0}",
        "Retry connection" to "Réessayer la connexion",
        "Connect to the internet once to save your portfolio for offline access." to
            "Connectez-vous une fois à Internet pour enregistrer votre portefeuille et le consulter hors ligne.",
        "Reconnect to refresh or change account data." to
            "Reconnectez-vous pour actualiser ou modifier les données du compte.",
        "Close search" to "Fermer la recherche",
        "Search settings" to "Rechercher un réglage",
        "No settings found" to "Aucun réglage trouvé",
        "Try a different word, such as privacy or goal." to "Essayez un autre mot, comme confidentialité ou objectif.",
        "Preferences" to "Préférences",
        "Number visibility, screenshots & documents" to "Visibilité des montants, captures et documents",
        "Device unlock & sign-in activity" to "Déverrouillage et activité de connexion",
        "Language, theme & charts" to "Langue, thème et graphiques",
        "Goals, cash & transactions" to "Objectifs, trésorerie et opérations",
        "Reminders & home screen widgets" to "Rappels et widgets d’accueil",
        "Reports, outlook & learning" to "Rapports, prévisions et apprentissage",
        "Help, about Inzira & legal documents" to "Aide, à propos d’Inzira et documents juridiques",
        "Accounts & invitations" to "Comptes et invitations",
        "Guest data & sign out" to "Données invité et déconnexion",
        "Goal saved on this device. Reminder sync failed. Try saving again." to
            "Objectif enregistré sur cet appareil. Synchronisation des rappels impossible. Réessayez l’enregistrement.",
        "Goal reached, including pending" to "Objectif atteint, demandes en attente comprises",
        "This year’s goal reached" to "Objectif de cette année atteint",
        "Monthly contributions" to "Versements mensuels",
        "Saved for this account." to "Enregistré pour ce compte.",
        "Confirmed and pending purchases, including fees." to "Achats confirmés et en attente, frais compris.",
        "Each calendar month" to "Chaque mois civil",
        "January–December" to "Janvier–décembre",
        "Yearly goal reached" to "Objectif annuel atteint",
        "Yearly goal" to "Objectif annuel",
        "Yearly" to "Annuel",
        "Monthly" to "Mensuel",
        "Edit investment goal" to "Modifier l’objectif d’investissement",
        "Investment goal" to "Objectif d’investissement",
        "Includes pending investments." to "Comprend les investissements en attente.",
        "Unpriced shares use recorded cost." to
            "Les actions sans cours disponible sont valorisées à leur coût enregistré.",
        "Shares value" to "Valeur des actions",
        "Collapse account" to "Réduire le compte",
        "Expand account" to "Développer le compte",
        "Numbers are hidden" to "Les montants sont masqués",
        "To show numbers, turn off Hide numbers in Settings." to
            "Pour afficher les montants, désactivez Masquer les montants dans les paramètres.",
        "Why are numbers hidden?" to "Pourquoi les montants sont-ils masqués ?",
        "Estimated market value" to "Valeur de marché estimée",
        "Illustrative projection, not a guaranteed return. Review your assumptions." to
            "Projection indicative, sans rendement garanti. Vérifiez vos hypothèses.",
        "Projection chart unavailable: some values are missing." to
            "Graphique de projection indisponible : certaines valeurs sont manquantes.",
        "Saving stores the PDF and extracted details on the server for your account." to
            "L’enregistrement conserve le PDF et les données extraites sur le serveur pour votre compte.",
        "Discard changes?" to "Abandonner les modifications ?",
        "Your unsaved changes will be lost. Saved investments will not change." to
            "Vos modifications non enregistrées seront perdues. Les investissements enregistrés ne changeront pas.",
        "Discard changes" to "Abandonner les modifications",
        "Keep editing" to "Continuer la modification",
        "Latest closing price" to "Dernier cours de clôture",
        "Updating closing prices…" to "Mise à jour des cours de clôture…",
        "Loading closing prices…" to "Chargement des cours de clôture…",
        "Closing prices unavailable." to "Cours de clôture indisponibles.",
        "Using previously loaded closing prices." to "Les cours de clôture précédemment chargés sont utilisés.",
        "Pending orders unavailable." to "Ordres en attente indisponibles.",
        "Backup not saved. You can try again." to "Sauvegarde non enregistrée. Vous pouvez réessayer.",
        "12–256 characters." to "12 à 256 caractères.",
        "Working…" to "Traitement…",
        "Previous observation" to "Observation précédente",
        "Next observation" to "Observation suivante",
        "Latest observation" to "Dernière observation",
        "No chart observations" to "Aucune observation sur le graphique",
        "Rising" to "En hausse",
        "Falling" to "En baisse",
        "Unchanged" to "Inchangé",
        "Observation {0} of {1}: {2}, {3}." to "Observation {0} sur {1} : {2}, {3}.",
        "{0} chart, {1} observations. First: {2}, {3}. Latest: {4}, {5}. Lowest: {6}. Highest: {7}. Trend: {8}." to
            "Graphique {0}, {1} observations. Première : {2}, {3}. Dernière : {4}, {5}. Minimum : {6}. Maximum : {7}. Tendance : {8}.",
        "About share values" to "À propos des valeurs affichées",
        "Returns are since purchase, not annualized. Dividends, realized gains and future selling fees are excluded." to
            "Les rendements sont calculés depuis l’achat et ne sont pas annualisés. Les dividendes, les gains réalisés et les frais de vente futurs sont exclus.",
        "Totals include pending shares. Their acquisition costs are estimates until confirmed." to
            "Les totaux incluent les actions en attente. Leurs coûts d’acquisition sont estimés jusqu’à confirmation.",
        "Values use the latest available closing price, not a live trading price." to
            "Les valeurs utilisent le dernier cours de clôture disponible, pas un cours en temps réel.",
        "Share purchase" to "Achat d’actions",
        "Each purchase, its return and original evidence." to
            "Chaque achat, son rendement et son justificatif d’origine.",
        "No shares remaining" to "Aucune action restante",
        "Return unavailable" to "Rendement indisponible",
        "Overall return is based on the combined acquisition cost, including purchase fees." to
            "Le rendement global est calculé sur le coût d’acquisition total, frais d’achat inclus.",
        "Return uses this purchase’s acquisition cost, including fees, for the shares still held." to
            "Le rendement utilise le coût d’acquisition de cet achat, frais inclus, pour les actions encore détenues.",
        "Please sign in again to reconnect your account." to "Veuillez vous reconnecter pour accéder à votre compte.",
        "Select a company" to "Choisir une société",
        "Decrease shares" to "Diminuer le nombre d’actions",
        "Increase shares" to "Augmenter le nombre d’actions",
        "Investment actions" to "Actions d’investissement",
        "Edit" to "Modifier",
        "Save changes" to "Enregistrer les modifications",
        "Confirmed annual net coupon" to "Coupon net annuel confirmé",
        "Pending annual net coupon" to "Coupon net annuel en attente",
        "Missing pending rates use public treasury coupons by tenor. Between known tenors, rates are interpolated. Your saved withholding tax applies. Estimates do not change contracts or payment dates." to
            "Les taux manquants sont estimés à partir des coupons obligataires publics selon la durée, avec interpolation entre durées connues. Votre retenue fiscale enregistrée s’applique. Les estimations ne modifient ni les contrats ni les dates de paiement.",
        "Some pending coupons could not be estimated and are excluded." to
            "Certains coupons en attente n’ont pas pu être estimés et sont exclus.",
        "Order price" to "Prix de l’ordre",
        "Use closing price" to "Utiliser le cours de clôture",
        "Edit price" to "Modifier le prix",
        "Enter a valid price with up to two decimal places." to
            "Saisissez un prix valide avec au maximum deux décimales.",
        "Add pending investment" to "Ajouter un investissement en attente",
        "Confirm later with your broker’s PDF." to "À confirmer avec le PDF de votre courtier.",
        "Pending shares" to "Actions en attente",
        "Upload contract" to "Importer le contrat",
        "Matches your pending share order." to "Correspond à votre ordre d’actions en attente.",
        "The contract replaces the pending estimate with the completed purchase." to
            "Le contrat remplace l’estimation en attente par l’achat réalisé.",
        "Choose the share purchase contract for this order." to
            "Choisissez le contrat d’achat d’actions correspondant à cet ordre.",
        "This order is no longer pending. Refresh your portfolio." to
            "Cet ordre n’est plus en attente. Actualisez votre portefeuille.",
        "This contract does not match the pending security or number of shares. Edit the order first if the quantity changed." to
            "Ce contrat ne correspond pas au titre ou au nombre d’actions en attente. Modifiez d’abord l’ordre si la quantité a changé.",
        "Remove this pending record? Your broker’s order stays unchanged." to
            "Retirer cet enregistrement ? L’ordre chez votre courtier reste inchangé.",
        "Record completed purchase?" to "Enregistrer l’achat exécuté ?",
        "Review the actual price and fees before saving." to "Vérifiez le prix réel et les frais avant d’enregistrer.",
        "Market prices unavailable." to "Cours du marché indisponibles.",
        "Pending orders unavailable. Pull down on Home to retry." to
            "Ordres en attente indisponibles. Actualisez l’accueil pour réessayer.",
        "Pending share order" to "Ordre d’achat d’actions en attente",
        "Add pending share order" to "Ajouter un ordre d’actions en attente",
        "Track your broker request. These shares are not owned until execution is recorded." to
            "Suivez la demande transmise à votre courtier. Ces actions ne sont pas détenues tant que l’exécution n’est pas enregistrée.",
        "Pending orders are unavailable. Refresh your portfolio or update the server before saving." to
            "Les ordres en attente sont indisponibles. Actualisez le portefeuille ou mettez à jour le serveur avant d’enregistrer.",
        "Awaiting execution" to "En attente d’exécution",
        "Excluded from holdings, portfolio value and gains." to
            "Exclu des positions, de la valeur du portefeuille et des gains.",
        "Use market price" to "Utiliser le cours du marché",
        "Latest available closing price. The execution price may differ." to
            "Dernier cours de clôture disponible. Le prix d’exécution peut être différent.",
        "No market quote available for this ticker. Enter the agreed price." to
            "Aucun cours disponible pour ce symbole. Saisissez le prix convenu.",
        "Expected price per share (RWF)" to "Prix prévu par action (RWF)",
        "Market commission · 1.71%" to "Commission de marché · 1,71 %",
        "Estimated amount payable" to "Montant estimé à payer",
        "Estimate only. Review your broker’s executed price and charges before recording ownership." to
            "Estimation uniquement. Vérifiez le prix d’exécution et les frais du courtier avant d’enregistrer la détention.",
        "Request date · YYYY-MM-DD" to "Date de demande · AAAA-MM-JJ",
        "Expected execution · YYYY-MM-DD (optional)" to "Exécution prévue · AAAA-MM-JJ (facultatif)",
        "Broker confirmed availability" to "Disponibilité confirmée par le courtier",
        "Save pending order" to "Enregistrer l’ordre en attente",
        "Record executed purchase" to "Enregistrer l’achat exécuté",
        "Cancel pending order" to "Annuler l’ordre en attente",
        "Cancel pending order?" to "Annuler l’ordre en attente ?",
        "This only removes the pending record in Inzira. Contact your broker to cancel the actual order." to
            "Cela retire uniquement l’enregistrement en attente dans Inzira. Contactez votre courtier pour annuler l’ordre réel.",
        "Keep order" to "Conserver l’ordre",
        "Has your broker executed the full order?" to "Votre courtier a-t-il exécuté la totalité de l’ordre ?",
        "Continue only after execution. Review the actual trade date, price and contract-note charges before recording the purchase. This does not place an order." to
            "Continuez uniquement après l’exécution. Vérifiez la date réelle, le prix et les frais du bordereau avant d’enregistrer l’achat. Aucune opération de marché n’est envoyée.",
        "Review executed purchase" to "Vérifier l’achat exécuté",
        "Save changes before recording execution." to "Enregistrez les modifications avant d’enregistrer l’exécution.",
        "Pending share orders" to "Ordres d’actions en attente",
        "Broker confirmed · Awaiting execution" to "Courtier confirmé · Exécution en attente",
        "Order requested · Awaiting execution" to "Ordre demandé · Exécution en attente",
        "Expected execution" to "Exécution prévue",
        "Review order" to "Vérifier l’ordre",
        "Order not executed yet? Save a pending order" to "Ordre non exécuté ? Enregistrez un ordre en attente",
        "Record the actual executed trade date, price and contract-note charges. The order estimate is not proof of execution." to
            "Saisissez la date réelle d’exécution, le prix et les frais du bordereau. L’estimation de l’ordre ne prouve pas son exécution.",
        "Recording this purchase will close the pending order." to
            "L’enregistrement de cet achat clôturera l’ordre en attente.",
        "Pending share order saved." to "Ordre d’actions en attente enregistré.",
        "Pending share order cancelled." to "Ordre d’actions en attente annulé.",
        "Check the order dates." to "Vérifiez les dates de l’ordre.",
        "Check the order details." to "Vérifiez les détails de l’ordre.",
        "Enter a valid ticker." to "Saisissez un symbole boursier valide.",
        "Enter a positive whole number of shares and a valid price." to
            "Saisissez un nombre entier positif d’actions et un prix valide.",
        "The order amount is too large." to "Le montant de l’ordre est trop élevé.",
        "This order changed on another device. Refresh before editing." to
            "Cet ordre a été modifié sur un autre appareil. Actualisez avant de le modifier.",
        "This order changed. Refresh before continuing." to "Cet ordre a été modifié. Actualisez avant de continuer.",
        "This order is already closed." to "Cet ordre est déjà clôturé.",
        "Finish an existing pending order first." to "Terminez d’abord un ordre en attente existant.",
        "Order not found." to "Ordre introuvable.",
        "Record the full requested quantity for this security. Edit the pending order first if the quantity changed." to
            "Enregistrez toute la quantité demandée pour ce titre. Modifiez d’abord l’ordre en attente si la quantité a changé.",
        "The recorded purchase is no longer available." to "L’achat enregistré n’est plus disponible.",
        "Sign in to save a pending share order." to "Connectez-vous pour enregistrer un ordre d’actions en attente.",
        "DOCUMENT IMPORT" to "IMPORT DE DOCUMENT",
        "Your PDF.\nA clearer portfolio." to "Votre PDF.\nUn portefeuille plus clair.",
        "Ready for your review" to "Prêt pour votre vérification",
        "Prepare your document, then review its details in Inzira." to
            "Préparez votre document, puis vérifiez ses données dans Inzira.",
        "Open Inzira to review your document and choose what to save." to
            "Ouvrez Inzira pour vérifier votre document et choisir les données à enregistrer.",
        "Prepare" to "Préparer",
        "Keep a local copy ready for import." to "Préparer une copie locale pour l’import.",
        "Review in the app" to "Vérifier dans l’app",
        "Check the extracted investment details." to "Vérifier les données d’investissement extraites.",
        "Save when ready" to "Enregistrer après vérification",
        "You decide what enters your portfolio." to "Vous décidez des données à ajouter au portefeuille.",
        "Preparing an import does not upload your PDF or save any investment records." to
            "La préparation n’envoie pas votre PDF et n’enregistre aucun investissement.",
        "Your PDF is ready on this device. Nothing has been uploaded or saved to your portfolio." to
            "Votre PDF est prêt sur cet appareil. Aucun envoi ni ajout au portefeuille n’a été effectué.",
        "Open Inzira" to "Ouvrir Inzira",
        "Prepare import" to "Préparer l’import",
        "Existing purchase found. Recorded costs and tax settings are kept when the PDF does not state them." to
            "Achat existant trouvé. Les frais et paramètres fiscaux enregistrés sont conservés lorsque le PDF ne les précise pas.",
        "Attach PDF to existing purchase" to "Associer le PDF à l’achat existant",
        "Add to phone calendar" to "Ajouter au calendrier du téléphone",
        "Review the event and choose alerts in your calendar app. Dates will not update automatically." to
            "Vérifiez l’événement et choisissez les alertes dans votre calendrier. Les dates ne seront pas actualisées automatiquement.",
        "Expected coupon payment" to "Paiement du coupon prévu",
        "Expected principal repayment" to "Remboursement du capital prévu",
        "Dates are indicative. Confirm subscription deadlines and payments with your broker." to
            "Dates indicatives. Confirmez les échéances de souscription et les paiements avec votre courtier.",
        "Application form" to "Formulaire de souscription",
        "Bond application" to "Souscription obligataire",
        "Application form detected" to "Formulaire de souscription détecté",
        "This is an application form, not a purchase confirmation. Saving it does not add an investment." to
            "Il s’agit d’un formulaire, pas d’une confirmation d’achat. L’enregistrer n’ajoute aucun investissement.",
        "Auction date" to "Date d’adjudication",
        "Confirm this is a blank form with no personal details." to
            "Je confirme que ce formulaire est vierge et ne contient aucune donnée personnelle.",
        "One shared copy will be available to all users." to
            "Un exemplaire partagé sera accessible à tous les utilisateurs.",
        "This form does not match a published calendar issuance." to
            "Ce formulaire ne correspond à aucune émission publiée au calendrier.",
        "Application form uploads are unavailable for this issuance." to
            "L’ajout de formulaires est indisponible pour cette émission.",
        "Could not read this investment PDF. Use a BNR application form or result, share purchase contract or BK Capital statement, up to 10 MB and 10 pages." to
            "Impossible de lire ce PDF. Utilisez un formulaire ou résultat BNR, un contrat d’achat d’actions ou un relevé BK Capital, de 10 Mo et 10 pages maximum.",
        "Bond confirmations · Share contracts\nApplications · Issuance reports · BK Capital statements" to
            "Confirmations d’obligations · Contrats d’actions\nFormulaires · Rapports d’émission · Relevés BK Capital",
        "Bond application form" to "Formulaire de souscription obligataire",
        "You can prepare your application from the start of the issuance month, before bidding opens. Confirm submission arrangements with your broker." to
            "Vous pouvez préparer votre souscription dès le début du mois d’émission, avant l’ouverture des offres. Confirmez les modalités de dépôt avec votre courtier.",
        "Download application form" to "Télécharger le formulaire",
        "Open application form" to "Ouvrir le formulaire",
        "Upload application form" to "Ajouter le formulaire",
        "Available from the issuance month" to "Disponible à partir du mois d’émission",
        "Application form not published yet" to "Formulaire pas encore publié",
        "Publish application form?" to "Publier le formulaire ?",
        "Confirm this is the blank form for this issuance, with no personal details. One shared copy will be available to all users." to
            "Confirmez qu’il s’agit du formulaire vierge de cette émission, sans données personnelles. Un seul exemplaire partagé sera accessible à tous les utilisateurs.",
        "Publish shared form" to "Publier le formulaire partagé",
        "Only the owner can upload bond application forms." to
            "Seul le responsable peut ajouter des formulaires de souscription obligataire.",
        "Application forms could not be loaded. Try again." to "Impossible de charger les formulaires. Réessayez.",
        "The form was saved. Reload application forms to see it." to
            "Le formulaire a été enregistré. Rechargez les formulaires pour le voir.",
        "Shared application form saved." to "Formulaire partagé enregistré.",
        "Application form ready to share." to "Formulaire prêt à être partagé.",
        "The application form could not be saved. Try again." to "Impossible d’enregistrer le formulaire. Réessayez.",
        "Choose a published calendar issuance for this application form." to
            "Choisissez une émission publiée dans le calendrier pour ce formulaire.",
        "A different application form is already saved for this issuance, or this PDF belongs to another issuance." to
            "Un autre formulaire est déjà enregistré pour cette émission, ou ce PDF appartient à une autre émission.",
        "Only the owner or authorized Inzira staff can publish shared data." to
            "Seuls le responsable ou le personnel autorisé d’Inzira peuvent publier des données partagées.",
        "Your PDF and its extracted terms stay private. Shared reference data is published by authorized Inzira staff." to
            "Votre PDF et ses données extraites restent privés. Les données de référence partagées sont publiées par le personnel autorisé d’Inzira.",
        "Allow shared-data publication?" to "Autoriser la publication de données partagées ?",
        "Remove publication permission?" to "Retirer l’autorisation de publication ?",
        "This permission allows publishing reference data that affects all users. It does not grant owner administration access." to
            "Cette autorisation permet de publier des données de référence qui affectent tous les utilisateurs. Elle ne donne pas accès à l’administration du responsable.",
        "Allow publication" to "Autoriser la publication",
        "Remove permission" to "Retirer l’autorisation",
        "Can publish shared data" to "Peut publier des données partagées",
        "Personal account only" to "Compte personnel uniquement",
        "Remove publication permission" to "Retirer l’autorisation de publication",
        "Allow shared-data publication" to "Autoriser la publication de données partagées",
        "Describe the problem you noticed." to "Décrivez le problème rencontré.",
        "Keep passwords and private financial details out of your report." to
            "Ne partagez pas de mots de passe ni de données financières privées.",
        "Report a problem" to "Signaler un problème",
        "Review report" to "Vérifier le signalement",
        "Bug or broken feature" to "Bug ou panne",
        "Incorrect or missing data" to "Données incorrectes ou manquantes",
        "Slow or unresponsive app" to "Application lente ou bloquée",
        "Something else" to "Autre problème",
        "Issue type" to "Type de problème",
        "What happened?" to "Que s’est-il passé ?",
        "Steps to reproduce" to "Étapes pour reproduire le problème",
        "What should have happened?" to "Quel était le résultat attendu ?",
        "App details" to "Informations sur l’application",
        "Screen" to "Écran",
        "App version" to "Version de l’application",
        "Platform" to "Plateforme",
        "PDF viewer" to "Lecteur PDF",
        "App" to "Application",
        "Discard this report?" to "Abandonner ce signalement ?",
        "Your unsent report will be removed from this screen." to
            "Votre signalement non envoyé sera supprimé de cet écran.",
        "Discard report" to "Abandonner le signalement",
        "What happened? (required)" to "Que s’est-il passé ? (obligatoire)",
        "Describe the issue in 10–2,000 characters." to "Décrivez le problème en 10 à 2 000 caractères.",
        "Steps to reproduce (optional)" to "Étapes pour reproduire le problème (facultatif)",
        "What were you doing just before it happened?" to "Que faisiez-vous juste avant le problème ?",
        "Expected result (optional)" to "Résultat attendu (facultatif)",
        "For incorrect data, describe what you expected and your source." to
            "Pour des données incorrectes, précisez le résultat attendu et votre source.",
        "Include app details" to "Inclure les informations sur l’application",
        "App version, platform, language and screen name only. You can review them before sharing." to
            "Uniquement la version, la plateforme, la langue et le nom de l’écran. Vous pourrez les vérifier avant le partage.",
        "This is the exact text that will be added to your email draft." to
            "Voici le texte exact qui sera ajouté à votre brouillon d’e-mail.",
        "If helpful, attach a screenshot in your email app. Hide private information first." to
            "Si nécessaire, joignez une capture dans votre application de messagerie. Masquez d’abord les informations privées.",
        "Email draft opened. Send it from your email app; opening the draft does not send the report." to
            "Le brouillon d’e-mail est ouvert. Envoyez-le depuis votre messagerie ; son ouverture n’envoie pas le signalement.",
        "No email app could be opened. Copy the report and email it to support@structcapital.net." to
            "Aucune messagerie n’a pu être ouverte. Copiez le signalement et envoyez-le à support@structcapital.net.",
        "Opening email…" to "Ouverture de la messagerie…",
        "Open email draft" to "Ouvrir le brouillon d’e-mail",
        "Report copied. Paste it into an email to support@structcapital.net." to
            "Signalement copié. Collez-le dans un e-mail à support@structcapital.net.",
        "Copy report" to "Copier le signalement",
        "Edit report" to "Modifier le signalement",
        "Help & support" to "Aide et assistance",
        "Bugs, incorrect data or anything that is not working" to
            "Bugs, données incorrectes ou tout autre dysfonctionnement",
        "More options" to "Plus d’options",
        "Fictional sample · Read only" to "Exemple fictif · Lecture seule",
        "Fictional sample · Not your investments" to "Exemple fictif · Pas vos investissements",
        "These are not your investments." to "Ces investissements ne vous appartiennent pas.",
        "Guest · On this device" to "Invité · Sur cet appareil",
        "Local storage" to "Stockage local",
        "Delete Guest Data?" to "Supprimer les données invité ?",
        "Delete Guest Data" to "Supprimer les données invité",
        "Delete all personal guest investments, coupon receipts and saved PDFs from this device? There is no cloud backup. Account data and files you exported are not deleted. This cannot be undone." to
            "Supprimer les investissements personnels invités, les reçus de coupons et les PDF enregistrés sur cet appareil ? Il n’existe aucune sauvegarde cloud. Les données de compte et les fichiers exportés restent intacts. Cette action est irréversible.",
        "Keep my data" to "Conserver mes données",
        "Fictional examples are separate from your personal workspace. Resetting the sample never changes personal investments." to
            "Les exemples fictifs sont séparés de votre espace personnel. Leur réinitialisation ne modifie jamais vos investissements personnels.",
        "Your guest investments and original PDFs stay in protected app storage on this device. They are not synced or backed up." to
            "Vos investissements invités et vos PDF originaux restent dans le stockage protégé de l’application sur cet appareil, sans synchronisation ni sauvegarde.",
        "Losing this device or uninstalling the app can permanently lose guest data. Signing in does not automatically upload it." to
            "La perte de cet appareil ou la désinstallation peut entraîner la perte définitive des données invité. La connexion ne les transfère pas automatiquement.",
        "Reset sample" to "Réinitialiser l’exemple",
        "Cloud sync is not enabled for guest data." to
            "La synchronisation cloud est désactivée pour les données invité.",
        "Delete local PDF" to "Supprimer le PDF local",
        "This removes the local investment and its receipt states. Saved PDFs stay in Documents." to
            "L’investissement local et ses reçus seront supprimés. Les PDF restent dans Documents.",
        "Delete share purchase?" to "Supprimer l’achat d’actions ?",
        "This removes the local purchase. Saved PDFs stay in Documents." to
            "L’achat local sera supprimé. Les PDF restent dans Documents.",
        "Private on-device imports" to "Imports privés sur cet appareil",
        "PDFs are parsed and saved locally. They are not sent to Inzira or an AI service. Selecting a file from a cloud provider may download it through that provider. Sharing a PDF sends it only to the destination you choose." to
            "Les PDF sont analysés et enregistrés localement, sans envoi à Inzira ni à une IA. Un fournisseur cloud peut télécharger le fichier sélectionné. Le partage envoie le PDF uniquement à la destination choisie.",
        "Guest data deletion was interrupted. Retry local storage to finish removing it." to
            "La suppression des données invité a été interrompue. Réessayez depuis le stockage local pour la terminer.",
        "Investments and supported PDFs are saved privately on this device. Public closing quotes are optional and may be unavailable." to
            "Les investissements et PDF pris en charge restent privés sur cet appareil. Les cours de clôture publics sont facultatifs et peuvent être indisponibles.",
        "Your investments and PDFs stay on this device. They are not synced or backed up. Market quotes are delayed public information." to
            "Vos investissements et PDF restent sur cet appareil, sans synchronisation ni sauvegarde. Les cours publics sont différés.",
        "Acquisition amounts only. Bond principal is not a market quotation." to
            "Montants d’acquisition uniquement. Le capital obligataire n’est pas une cotation de marché.",
        "Published closing price" to "Cours de clôture publié",
        "Value at published close" to "Valeur au cours de clôture publié",
        "Unrealized gain / loss" to "Gain / perte latent(e)",
        "Market value unavailable. Acquisition cost is shown separately." to
            "Valeur de marché indisponible. Le coût d’acquisition est indiqué séparément.",
        "Fictional sample records never use real market quotations." to
            "Les exemples fictifs n’utilisent jamais de cotations réelles.",
        "Public closing quotes" to "Cours de clôture publics",
        "Market quotes are currently unavailable. Your local portfolio works offline." to
            "Les cotations sont actuellement indisponibles. Votre portefeuille local fonctionne hors ligne.",
        "No saved quotes. Market values are unavailable; your investments remain accessible offline." to
            "Aucune cotation enregistrée. Les valeurs de marché sont indisponibles ; vos investissements restent accessibles hors ligne.",
        "Saved on device" to "Enregistré sur l’appareil",
        "Stale closing quotes · not live prices" to "Cours de clôture anciens · pas de cours en direct",
        "Published closing quotes · not live prices" to "Cours de clôture publiés · pas de cours en direct",
        "Refreshing public quotes…" to "Actualisation des cours publics…",
        "Quote refresh unavailable. Previously saved quotes are retained." to
            "Actualisation indisponible. Les cours précédemment enregistrés sont conservés.",
        "Refresh quotes" to "Actualiser les cours",
        "This PDF and its purchase details are already saved. No further action is needed." to
            "Ce PDF et les détails de l’achat sont déjà enregistrés. Aucune autre action n’est nécessaire.",
        "This PDF and its bond terms are already saved. No further action is needed." to
            "Ce PDF et les conditions de l’obligation sont déjà enregistrés. Aucune autre action n’est nécessaire.",
        "This PDF is already saved, and its statement records have been checked. No further action is needed." to
            "Ce PDF est déjà enregistré et les opérations du relevé ont été vérifiées. Aucune autre action n’est nécessaire.",
        "This PDF is already in Library. No additional copy is needed." to
            "Ce PDF est déjà dans la Bibliothèque. Aucune copie supplémentaire n’est nécessaire.",
        "First saved on this device" to "Premier enregistrement sur cet appareil",
        "First added" to "Premier ajout",
        "Add document" to "Ajouter un document",
        "Saved to Library" to "Enregistré dans la Bibliothèque",
        "Issuance report" to "Rapport d’émission",
        "Account statement" to "Relevé de compte",
        "PDF document" to "Document PDF",
        "Your purchase is confirmed." to "Votre achat est confirmé.",
        "Bond terms saved. No personal allocation was assumed." to
            "Conditions de l’obligation enregistrées. Aucune allocation personnelle n’a été présumée.",
        "Statement records checked." to "Opérations du relevé vérifiées.",
        "Your PDF is available in Library." to "Votre PDF est disponible dans la Bibliothèque.",
        "Start with a PDF" to "Commencez par un PDF",
        "Attach a PDF below. Review its details, save it and follow its progress here." to
            "Joignez un PDF ci-dessous. Vérifiez ses détails, enregistrez-le et suivez son importation ici.",
        "Bond confirmations · Share contracts\nIssuance reports · BK Capital statements" to
            "Confirmations d’obligations · Contrats d’actions\nRapports d’émission · Relevés BK Capital",
        "Already in Library" to "Déjà dans la Bibliothèque",
        "This PDF is already saved. No extra copy was created." to
            "Ce PDF est déjà enregistré. Aucune copie supplémentaire n’a été créée.",
        "This PDF is already in Library. The existing file will be reused." to
            "Ce PDF est déjà dans la Bibliothèque. Le fichier existant sera réutilisé.",
        "Confirm using saved PDF" to "Confirmer avec le PDF enregistré",
        "Check records using saved PDF" to "Vérifier les opérations avec le PDF enregistré",
        "Use saved issuance report" to "Utiliser le rapport d’émission enregistré",
        "Chat" to "Discussion",
        "Open PDF" to "Ouvrir le PDF",
        "Hide details" to "Masquer les détails",
        "Could not open PDF" to "Impossible d’ouvrir le PDF",
        "This PDF could not be displayed. It may be damaged or password-protected." to
            "Ce PDF ne peut pas être affiché. Il est peut-être endommagé ou protégé par un mot de passe.",
        "Try opening this document again." to "Essayez d’ouvrir à nouveau ce document.",
        "Opening PDF" to "Ouverture du PDF",
        "PDF hidden for privacy" to "PDF masqué pour la confidentialité",
        "The PDF will appear when the privacy shield is ready." to
            "Le PDF s’affichera lorsque la protection de confidentialité sera prête.",
        "Previous page" to "Page précédente",
        "Next page" to "Page suivante",
        "Zoom out" to "Réduire",
        "Zoom in" to "Agrandir",
        "Reset zoom" to "Réinitialiser",
        "PDF page" to "Page PDF",
        "Retry" to "Réessayer",
        "Purchase status unavailable" to "Statut de l’achat indisponible",
        "Application recorded" to "Demande enregistrée",
        "Purchase confirmed" to "Achat confirmé",
        "Purchase confirmed · PDF saved" to "Achat confirmé · PDF enregistré",
        "Confirmed purchase · Pending application" to "Achat confirmé · Demande en attente",
        "Purchase recorded" to "Achat enregistré",
        "Your purchase is confirmed and its confirmation PDF is saved. No new bid is needed for this purchase." to
            "Votre achat est confirmé et son PDF de confirmation est enregistré. Aucune nouvelle offre n’est nécessaire pour cet achat.",
        "Your purchase is already confirmed. No new bid is needed for this purchase." to
            "Votre achat est déjà confirmé. Aucune nouvelle offre n’est nécessaire pour cet achat.",
        "Your application is already recorded and is awaiting allocation confirmation. Do not submit the same application again." to
            "Votre demande est déjà enregistrée et attend la confirmation de l’allocation. Ne soumettez pas à nouveau la même demande.",
        "You have a confirmed purchase and another application awaiting confirmation for this bond. Review the pending application; do not submit the confirmed purchase again." to
            "Vous avez un achat confirmé et une autre demande en attente de confirmation pour cette obligation. Vérifiez la demande en attente ; ne soumettez pas à nouveau l’achat confirmé.",
        "A purchase for this bond is already recorded. Check its status in your portfolio before making another application." to
            "Un achat de cette obligation est déjà enregistré. Vérifiez son statut dans votre portefeuille avant de faire une autre demande.",
        "Your purchase history has not been checked yet. Refresh it before deciding whether another application is needed." to
            "Votre historique d’achats n’a pas encore été vérifié. Actualisez-le avant de décider si une autre demande est nécessaire.",
        "The subscription period has ended. Review the published results and any application you submitted." to
            "La période de souscription est terminée. Consultez les résultats publiés et les demandes que vous avez soumises.",
        "If you are applying, confirm your bid with your broker before today’s closing deadline." to
            "Si vous souhaitez souscrire, confirmez votre offre auprès de votre courtier avant l’heure de clôture d’aujourd’hui.",
        "If you want to apply, review the terms and submit your bid to your broker before the book closes." to
            "Si vous souhaitez souscrire, vérifiez les conditions et transmettez votre offre à votre courtier avant la clôture.",
        "Review the published subscription dates and bond terms." to
            "Consultez les dates de souscription publiées et les conditions de l’obligation.",
        "Retry loading purchases" to "Recharger les achats",
        "Recorded purchases" to "Achats enregistrés",
        "Fit to width" to "Adapter à la largeur",
        "Import" to "Importer",
        "Library" to "Bibliothèque",
        "PDF imports" to "Importation de PDF",
        "Attach a PDF to identify its type and review the details before saving." to
            "Joignez un PDF pour identifier son type et vérifier les détails avant de l’enregistrer.",
        "Dismiss import information" to "Masquer les informations d’importation",
        "Private import activity" to "Activité d’importation privée",
        "A clearer home for your PDFs." to "Un espace plus clair pour vos PDF.",
        "Attach a bond confirmation, share contract, issuance report or BK Capital statement. I’ll identify it and show you the next step." to
            "Ajoutez une confirmation d’obligation, un contrat d’actions, un rapport d’émission ou un relevé BK Capital. Je l’identifierai et vous indiquerai la suite.",
        "Import activity is kept on this device. Saved files remain in Library." to
            "L’activité d’importation reste sur cet appareil. Les fichiers enregistrés restent dans la Bibliothèque.",
        "PDF attachment" to "Pièce jointe PDF",
        "Investment PDF" to "PDF d’investissement",
        "Shared PDF" to "PDF partagé",
        "Reading your PDF" to "Lecture de votre PDF",
        "Saving your import" to "Enregistrement de votre importation",
        "Bond confirmation detected" to "Confirmation d’obligation détectée",
        "Share contract detected" to "Contrat d’actions détecté",
        "Statement detected" to "Relevé détecté",
        "Issuance report detected" to "Rapport d’émission détecté",
        "PDF needs review" to "PDF à vérifier",
        "Import complete" to "Importation terminée",
        "Import needs attention" to "Importation à vérifier",
        "Import cancelled" to "Importation annulée",
        "Import interrupted" to "Importation interrompue",
        "PDF saved. Your purchase is confirmed." to "PDF enregistré. Votre achat est confirmé.",
        "Issuance PDF and bond terms saved. No personal allocation was assumed." to
            "PDF d’émission et conditions enregistrés. Aucune allocation personnelle n’a été supposée.",
        "Statement PDF saved. Its records have been checked." to
            "PDF du relevé enregistré. Ses opérations ont été vérifiées.",
        "PDF saved." to "PDF enregistré.",
        "recorded" to "enregistrés",
        "missing PDFs" to "PDF manquants",
        "The PDF is stored. The remaining step is not confirmed yet." to
            "Le PDF est enregistré. L’étape restante n’est pas encore confirmée.",
        "This import was interrupted. Attach the same PDF again to continue." to
            "Cette importation a été interrompue. Ajoutez de nouveau le même PDF pour continuer.",
        "Retry import" to "Réessayer l’importation",
        "Retry save" to "Réessayer l’enregistrement",
        "Cancel import" to "Annuler l’importation",
        "Open document" to "Ouvrir le document",
        "View purchase" to "Voir l’achat",
        "Purchase is recorded at settlement; the statement posting date remains attached as evidence." to
            "L’achat est enregistré à la date de règlement ; la date de comptabilisation du relevé reste liée comme justificatif.",
        "View source statement" to "Voir le relevé justificatif",
        "Add bond from saved terms" to "Ajouter une obligation avec les conditions enregistrées",
        "Choose the bond you purchased. Its coupon and payment dates come from saved public terms. Verify your own principal and execution figures against the statement." to
            "Choisissez l’obligation achetée. Son coupon et ses échéances proviennent des conditions publiques enregistrées. Vérifiez votre capital et les montants exécutés dans le relevé.",
        "Statement bond cost" to "Coût de l’obligation dans le relevé",
        "Principal purchased (RWF)" to "Capital acheté (RWF)",
        "Executed price (%)" to "Prix exécuté (%)",
        "Separately charged fees (RWF)" to "Frais facturés séparément (RWF)",
        "Accrued interest paid (RWF)" to "Intérêts courus payés (RWF)",
        "Fees are additional to the statement bond cost. Enter 0 only when no fees were charged." to
            "Les frais s’ajoutent au coût de l’obligation dans le relevé. Saisissez 0 uniquement si aucun frais n’a été facturé.",
        "I verified the bond and my purchase figures." to "J’ai vérifié l’obligation et les montants de mon achat.",
        "Statement purchase saved using existing bond terms." to
            "Achat du relevé enregistré avec les conditions existantes de l’obligation.",
        "Inbox" to "Boîte",
        "Review sign-in activity" to "Voir l’activité de connexion",
        "Sign-in activity" to "Activité de connexion",
        "Review recorded devices" to "Consulter les appareils enregistrés",
        "View report options" to "Voir les options de rapport",
        "Review missing document" to "Vérifier le document manquant",
        "This document reminder has already been resolved." to "Ce rappel de document a déjà été résolu.",
        "These are devices recorded when signing in, not a list of active sessions. Reinstalling the app can register a device again." to
            "Ces appareils ont été enregistrés lors d’une connexion. Ce n’est pas une liste de sessions actives. Réinstaller l’application peut enregistrer à nouveau un appareil.",
        "Sign-in activity could not be loaded. Try again." to
            "Impossible de charger l’activité de connexion. Réessayez.",
        "No recorded devices" to "Aucun appareil enregistré",
        "This alert’s device is no longer in the recent device list." to
            "L’appareil de cette alerte ne figure plus dans la liste récente.",
        "Device from this alert" to "Appareil concerné par cette alerte",
        "This device" to "Cet appareil",
        "First recorded" to "Premier enregistrement",
        "Attach PDF" to "Joindre un PDF",
        "Please upload this PDF." to "Veuillez importer ce PDF.",
        "Finish or cancel this review before attaching another PDF." to
            "Terminez ou annulez cette vérification avant de joindre un autre PDF.",
        "Import activity could not be saved on this device. Saved documents remain in Library." to
            "L’activité n’a pas pu être enregistrée sur cet appareil. Les documents enregistrés restent dans la Bibliothèque.",
        "Showing the latest 1,000 imports on this device." to
            "Les 1 000 dernières importations sur cet appareil sont affichées.",
        "Attempts" to "Tentatives",
        "Previous attempts" to "Tentatives précédentes",
        "Checking statement records" to "Vérification des opérations du relevé",
        "Saving bond terms" to "Enregistrement des conditions",
        "Statement entries are checked against your investments. Missing contracts become reminders; they do not add unconfirmed amounts to your portfolio." to
            "Les opérations du relevé sont comparées à vos investissements. Les contrats manquants deviennent des rappels ; ils n’ajoutent aucun montant non confirmé au portefeuille.",
        "Save PDF and check records" to "Enregistrer le PDF et vérifier les opérations",
        "Records" to "Opérations",
        "Matches your existing purchase." to "Correspond à votre achat existant.",
        "Save purchase and PDF" to "Enregistrer l’achat et le PDF",
        "This saves the public terms. It does not confirm a personal allocation." to
            "Cette action enregistre les conditions publiques. Elle ne confirme aucune allocation personnelle.",
        "This document is not available in Library. Refresh to check whether it was removed." to
            "Ce document n’est pas disponible dans la Bibliothèque. Actualisez pour vérifier s’il a été supprimé.",
        "This import is already complete." to "Cette importation est déjà terminée.",
        "This is a different PDF. Start a new import for this file." to
            "Il s’agit d’un autre PDF. Commencez une nouvelle importation pour ce fichier.",
        "This import may already be saved. Check your portfolio before trying again." to
            "Cette importation est peut-être déjà enregistrée. Vérifiez votre portefeuille avant de réessayer.",
        "Statement results could not be verified. Try again." to
            "Les résultats du relevé n’ont pas pu être vérifiés. Réessayez.",
        "Finish or cancel the current import first." to "Terminez ou annulez d’abord l’importation en cours.",
        "The saved purchase differs from this PDF. Review your portfolio before importing again." to
            "L’achat enregistré diffère de ce PDF. Vérifiez votre portefeuille avant de réimporter.",
        "Statement PDF saved and records checked." to "PDF du relevé enregistré et opérations vérifiées.",
        "Statement PDF saved and records checked. Could not refresh the portfolio. Pull down on Home to update; do not submit it again." to
            "PDF du relevé enregistré et opérations vérifiées. Impossible d’actualiser le portefeuille. Actualisez la page Accueil ; ne le soumettez pas à nouveau.",
        "Share PDF" to "Partager le PDF",
        "PDF ready to share." to "PDF prêt à être partagé.",
        "Portfolio report ready to share." to "Rapport du portefeuille prêt à être partagé.",
        "Annual report ready to share." to "Rapport annuel prêt à être partagé.",
        "Choose where to share the PDF" to "Choisissez où partager le PDF",
        "PDF received. Sign in or unlock to review and import it." to
            "PDF reçu. Connectez-vous ou déverrouillez l’application pour le vérifier et l’importer.",
        "PDF received. Finish your current action to review and import it." to
            "PDF reçu. Terminez votre action en cours pour le vérifier et l’importer.",
        "Finish the waiting PDF before sharing another one." to
            "Terminez le PDF en attente avant d’en partager un autre.",
        "The selected file is not a PDF." to "Le fichier sélectionné n’est pas un PDF.",
        "A share sheet is already open." to "Une fenêtre de partage est déjà ouverte.",
        "Costs & fees" to "Frais d’achat",
        "Bonds · Shares · Costs" to "Obligations · Actions · Frais",
        "Turn a broker PDF into clear bond and share records. Review the details before they reach your portfolio." to
            "Transformez un PDF de courtier en données claires sur vos obligations et actions. Vérifiez les détails avant de les ajouter au portefeuille.",
        "Broker PDF" to "PDF du courtier",
        "Extract & review" to "Extraire et vérifier",
        "Review before saving" to "Vérifier avant d’enregistrer",
        "Bond records" to "Obligations",
        "Share records" to "Actions",
        "Purchase costs" to "Coûts d’achat",
        "Portfolio mix" to "Répartition",
        "Estimated value" to "Valeur estimée",
        "Coupon dates" to "Dates des coupons",
        "A broker PDF is extracted and reviewed. Bond records, share records and purchase costs feed your portfolio mix, estimated value and coupon dates. Review the details before saving." to
            "Les données d’un PDF de courtier sont extraites et vérifiées. Obligations, actions et coûts d’achat alimentent la répartition du portefeuille, sa valeur estimée et les dates des coupons. Vérifiez les détails avant l’enregistrement.",
        "A LITTLE STRUCTURE" to "UN PEU DE STRUCTURE",
        "Your portfolio.\nA clearer picture." to "Votre portefeuille.\nUne vision plus claire.",
        "Bring your Rwanda bond and share records together, so the details make more sense." to
            "Regroupez vos obligations et vos actions au Rwanda pour mieux comprendre vos investissements.",
        "FROM PAPER TO PERSPECTIVE" to "DU DOCUMENT À LA VUE D’ENSEMBLE",
        "Less typing.\nMore understanding." to "Moins de saisie.\nPlus de clarté.",
        "Import a supported broker PDF, review the extracted details and save the records you want to keep." to
            "Importez un PDF de courtier compatible, vérifiez les données extraites et enregistrez les informations à conserver.",
        "MAKE ROOM FOR WHAT’S NEXT" to "ANTICIPEZ LES PROCHAINES ÉTAPES",
        "Important dates.\nIn plain sight." to "Les dates importantes.\nBien en vue.",
        "See subscription windows, expected coupons and maturities. Choose the reminders that matter to you in Settings." to
            "Retrouvez les souscriptions, les coupons attendus et les échéances. Choisissez vos rappels dans les paramètres.",
        "YOUR RECORD, WHEN YOU NEED IT" to "VOS DONNÉES, À VOTRE DISPOSITION",
        "A year of investing.\nClearly documented." to "Une année d’investissement.\nClairement documentée.",
        "Keep your documents together and generate an annual report whenever you need one. You choose what to export." to
            "Regroupez vos documents et générez un rapport annuel quand vous en avez besoin. Vous choisissez ce que vous exportez.",
        "Replay introduction" to "Revoir la présentation",
        "A quick tour of Inzira" to "Une visite rapide d’Inzira",
        "Skip" to "Passer",
        "Previous step" to "Étape précédente",
        "Step" to "Étape",
        "of" to "sur",
        "Annual report" to "Rapport annuel",
        "Annual reports" to "Rapports annuels",
        "Year to date · Generated on download" to "Année en cours · Généré au téléchargement",
        "Full calendar year · Generated on download" to "Année civile complète · Généré au téléchargement",
        "Loading annual investment records…" to "Chargement des investissements annuels…",
        "Annual report saved." to "Rapport annuel enregistré.",
        "Generate a calendar-year PDF with your financial figures, even when Hide numbers is on. The current year is limited to today. Original documents are not included." to
            "Générez un PDF pour l’année civile contenant vos données financières, même si les montants sont masqués. L’année en cours est limitée à aujourd’hui. Les documents originaux ne sont pas inclus.",
        "Version" to "Version",
        "About" to "À propos",
        "About Inzira" to "À propos d’Inzira",
        "The app, the brand and how to reach us" to "L’application, la marque et nos coordonnées",
        "BY GABO" to "PAR GABO",
        "Your investments, clearly structured." to "Vos investissements, clairement structurés.",
        "An investment journal for Rwanda’s bonds and shares. Keep your records together, follow important dates and see the bigger picture." to
            "Un journal d’investissement pour les obligations et les actions au Rwanda. Regroupez vos documents, suivez les dates importantes et gardez une vue d’ensemble.",
        "A little structure. A clearer view." to "Plus de structure. Une vision plus claire.",
        "Your portfolio, in one place" to "Votre portefeuille au même endroit",
        "Keep bond and share records, supporting documents and portfolio reports together." to
            "Regroupez vos opérations sur obligations et actions, vos justificatifs et vos rapports de portefeuille.",
        "Stay ahead of important dates" to "Anticipez les dates importantes",
        "Follow subscription windows, expected coupons and maturity dates in your calendar." to
            "Suivez les périodes de souscription, les coupons attendus et les échéances dans votre calendrier.",
        "Plan with perspective" to "Planifiez avec une vue d’ensemble",
        "Explore investment scenarios and understand how your recorded holdings fit together." to
            "Explorez des scénarios d’investissement et comprenez comment vos placements enregistrés s’articulent.",
        "Inzira helps you track and understand your records. It does not place trades or hold your money. Figures and projections are estimates; confirm important details with your broker." to
            "Inzira vous aide à suivre et à comprendre vos données. L’application ne passe pas d’ordres et ne conserve pas votre argent. Les chiffres et projections sont des estimations ; confirmez les détails importants avec votre intermédiaire.",
        "Keep in touch" to "Restons en contact",
        "Official website" to "Site officiel",
        "Credits & open-source software" to "Crédits et logiciels libres",
        "Built by GABO" to "Créé par GABO",
        "Opens in another app" to "Ouvre une autre application",
        "Closing today" to "Clôture aujourd’hui",
        "Subscriptions closed" to "Souscriptions closes",
        "No subscription dates available" to "Aucune date de souscription disponible",
        "No subscriptions scheduled today" to "Aucune souscription prévue aujourd’hui",
        "Confirm the closing deadline with your broker." to
            "Confirmez l’heure limite de clôture avec votre intermédiaire.",
        "Based on published dates · Rwanda time" to "Selon les dates publiées · Heure du Rwanda",
        "Subscription status follows published dates in Rwanda time and updates automatically. On the closing date, confirm the exact deadline with your broker. It does not confirm that bids are currently being accepted." to
            "L’état des souscriptions suit les dates publiées à l’heure du Rwanda et se met à jour automatiquement. Le jour de clôture, confirmez l’heure limite avec votre intermédiaire. Il ne confirme pas que des offres sont actuellement acceptées.",
        "Contact" to "Contact",
        "Share email address" to "Partager l’adresse e-mail",
        "Contact support" to "Contacter l’assistance",
        "General enquiries" to "Questions générales",
        "App support" to "Assistance pour l’application",
        "Privacy and data requests" to "Confidentialité et demandes relatives aux données",
        "Security and phishing reports" to "Signalements de sécurité et d’hameçonnage",
        "Business enquiries" to "Demandes commerciales",
        "This public report and its bond details will be available to all invited users." to
            "Ce rapport public et les caractéristiques de l’obligation seront accessibles à tous les utilisateurs invités.",
        "Import investment PDF" to "Importer un PDF d’investissement",
        "Choose PDF" to "Choisir un PDF",
        "Upload PDF" to "Importer un PDF",
        "BNR issuance reports • Bond confirmations • Share purchase contracts • BK Capital statements" to
            "Rapports d’émission BNR • Confirmations d’obligations • Contrats d’achat d’actions • Relevés BK Capital",
        "Review issuance" to "Vérifier l’émission",
        "Review bond issuance" to "Vérifier l’émission obligataire",
        "Bond issuance" to "Émission obligataire",
        "Bond issuance results" to "Résultats de l’émission obligataire",
        "Save public bond terms before your purchase confirmation arrives. Your allocation stays unconfirmed." to
            "Enregistrez les conditions publiques de l’obligation avant de recevoir votre confirmation d’achat. Votre allocation reste à confirmer.",
        "Tenor (years)" to "Durée (années)",
        "Issuance date" to "Date d’émission",
        "Yield" to "Rendement",
        "Amount offered" to "Montant offert",
        "Applied amount" to "Montant demandé",
        "Amount sold" to "Montant vendu",
        "Bids" to "Offres",
        "Coupon payment dates" to "Dates de paiement des coupons",
        "Repeated uploads reuse the saved issuance. Different figures require review." to
            "Les importations répétées réutilisent l’émission enregistrée. Des chiffres différents nécessitent une vérification.",
        "Save bond issuance" to "Enregistrer l’émission obligataire",
        "Bond issuance and PDF saved." to "Émission obligataire et PDF enregistrés.",
        "This issuance is already saved. No extra copy was stored." to
            "Cette émission est déjà enregistrée. Aucune copie supplémentaire n’a été conservée.",
        "This bond issuance is already saved with different figures. Review the existing report." to
            "Cette émission est déjà enregistrée avec des chiffres différents. Vérifiez le rapport existant.",
        "Some issuance details could not be read. Choose a clearer BNR market results PDF." to
            "Certaines données de l’émission n’ont pas pu être lues. Choisissez un PDF BNR plus lisible.",
        "Some issuance details could not be verified. Choose a clearer BNR market results PDF." to
            "Certaines données de l’émission n’ont pas pu être vérifiées. Choisissez un PDF BNR plus lisible.",
        "Use a BNR market results PDF." to "Utilisez un PDF des résultats du marché de la BNR.",
        "Check the issuance dates." to "Vérifiez les dates de l’émission.",
        "Check the issuance figures." to "Vérifiez les chiffres de l’émission.",
        "Check the coupon schedule." to "Vérifiez l’échéancier des coupons.",
        "Logo: {0}" to "Logo : {0}",
        "File name" to "Nom du fichier",
        "Downloading document" to "Téléchargement du document",
        "Other files" to "Autres fichiers",
        "Saved files" to "Fichiers enregistrés",
        "Sign in" to "Se connecter",
        "Signing in…" to "Connexion…",
        "Show password" to "Afficher le mot de passe",
        "Hide password" to "Masquer le mot de passe",
        "Invitation code" to "Code d’invitation",
        "At least 15 characters" to "Au moins 15 caractères",
        "Back to sign in" to "Retour à la connexion",
        "Open-source notices" to "Licences des logiciels libres",
        "Software acknowledgements and licences" to "Remerciements et licences des logiciels",
        "Original licence text" to "Texte original des licences",
        "These acknowledgements cover the software used to read your documents. Original licence wording is kept in its original language." to
            "Ces mentions concernent les logiciels utilisés pour lire vos documents. Les textes des licences sont conservés dans leur langue d’origine.",
        "Legal & privacy" to "Mentions légales et confidentialité",
        "Legal documents" to "Documents juridiques",
        "Terms, privacy, data rights & credits" to "Conditions, confidentialité, droits et crédits",
        "Privacy Policy" to "Politique de confidentialité",
        "Updated" to "À jour",
        "Data Protection & Privacy Office" to "Bureau de protection des données et de la vie privée",
        "This notice could not be opened. Please try again." to "Impossible d’ouvrir cette mention. Réessayez.",
        "Confirmed share trade dates and unit prices may contribute to charts for other invited users. Names, PDFs and quantities are excluded." to
            "Les dates et prix unitaires des achats confirmés d’actions peuvent enrichir les graphiques des autres utilisateurs invités. Noms, PDF et quantités sont exclus.",
        "Edit monthly target" to "Modifier l’objectif mensuel",
        "Portfolio report" to "Rapport de portefeuille",
        "All years · PDF export" to "Toutes les années · Export PDF",
        "Export all bonds, shares, estimated gains and losses, and target progress. The PDF includes your financial figures even when Hide numbers is on. Original PDFs must be downloaded separately." to
            "Exportez toutes les obligations, les actions, les gains et pertes estimés et la progression des objectifs. Le PDF inclut vos montants même si Masquer les montants est activé. Les PDF originaux doivent être téléchargés séparément.",
        "Generate PDF" to "Générer le PDF",
        "Loading all investment years…" to "Chargement de toutes les années d’investissement…",
        "Building your report…" to "Création de votre rapport…",
        "Choose where to save the PDF" to "Choisissez où enregistrer le PDF",
        "Portfolio report saved." to "Rapport de portefeuille enregistré.",
        "Save a report before deleting. It includes financial figures; download original PDFs separately from Documents." to
            "Enregistrez un rapport avant la suppression. Il inclut vos montants ; téléchargez les PDF originaux séparément depuis Documents.",
        "Save portfolio report" to "Enregistrer le rapport",
        "Shake to hide numbers" to "Secouer pour masquer les montants",
        "Shake again to show them" to "Secouez à nouveau pour les afficher",
        "Progress unavailable" to "Progression indisponible",
        "The server response could not be read. Refresh before trying again." to
            "La réponse du serveur est illisible. Actualisez avant de réessayer.",
        "The request timed out. Refresh before trying again." to
            "Le délai de la requête a expiré. Actualisez avant de réessayer.",
        "Something went wrong. Please try again." to "Une erreur s’est produite. Veuillez réessayer.",
        "Could not connect. Check your connection and try again." to
            "Connexion impossible. Vérifiez votre connexion et réessayez.",
        "Email or password is incorrect." to "L’adresse e-mail ou le mot de passe est incorrect.",
        "You do not have permission to do that." to "Vous n’avez pas l’autorisation d’effectuer cette action.",
        "Check the details and try again." to "Vérifiez les informations et réessayez.",
        "This item already exists. Refresh and try again." to "Cet élément existe déjà. Actualisez et réessayez.",
        "Too many attempts. Please wait and try again." to "Trop de tentatives. Veuillez patienter et réessayer.",
        "The service is temporarily unavailable. Please try again later." to
            "Le service est temporairement indisponible. Veuillez réessayer plus tard.",
        "Could not read this purchase PDF. Use a BNR result, share purchase contract or BK Capital statement, up to 10 MB and 10 pages." to
            "Impossible de lire ce PDF d’achat. Utilisez un résultat BNR, un contrat d’achat d’actions ou un relevé BK Capital, de 10 Mo et 10 pages maximum.",
        "Numbers protected by capture protection. Change in Settings" to
            "Chiffres protégés contre la capture. Modifier dans Réglages",
        "Show financial numbers" to "Afficher les montants",
        "Hide financial numbers" to "Masquer les montants",
        "Financial numbers hidden" to "Montants masqués",
        "Financial chart hidden" to "Graphique financier masqué",
        "Issuances" to "Émissions",
        "Coupons" to "Coupons",
        "Maturities" to "Échéances",
        "All events" to "Tous les événements",
        "My payments" to "Mes paiements",
        "Announcement" to "Annonce",
        "Book opens" to "Ouverture des souscriptions",
        "Book closes" to "Clôture des souscriptions",
        "Settlement" to "Règlement",
        "Book open" to "Souscriptions ouvertes",
        "Expected coupon" to "Coupon prévu",
        "Principal due" to "Capital à rembourser",
        "Saving PDF" to "Enregistrement du PDF",
        "Saving purchase" to "Enregistrement de l’achat",
        "Reading PDF" to "Lecture du PDF",
        "Cancel" to "Annuler",
        "Numbers are protected right now. Check Settings → Privacy." to
            "Les montants sont actuellement protégés. Voir Réglages → Confidentialité.",
        "Device unlock" to "Déverrouillage de l’appareil",
        "Enter a positive whole RWF amount." to "Saisissez un montant entier positif en RWF.",
        "Could not connect. Please try again." to "Connexion impossible. Réessayez.",
        "Saved sign-in removed from this device." to "Connexion enregistrée supprimée de cet appareil.",
        "Device authentication is unavailable." to "L’authentification de l’appareil est indisponible.",
        "Set up device authentication first." to "Configurez d’abord l’authentification de l’appareil.",
        "Password did not match. Try again." to "Mot de passe incorrect. Réessayez.",
        "Sign-in account did not match." to "Le compte ne correspond pas.",
        "Secure sign-in enabled on this device." to "Connexion sécurisée activée sur cet appareil.",
        "Saved sign-in is invalid." to "La connexion enregistrée est invalide.",
        "Saved sign-in is invalid. Use your password to sign in again." to
            "La connexion enregistrée est invalide. Reconnectez-vous avec votre mot de passe.",
        "Saved sign-in belongs to another server." to "La connexion enregistrée appartient à un autre serveur.",
        "Your saved sign-in no longer works. Sign in with your password." to
            "Votre connexion enregistrée ne fonctionne plus. Connectez-vous avec votre mot de passe.",
        "Signed in. Your password could not be saved to the password manager." to
            "Connexion réussie. Le mot de passe n’a pas pu être enregistré dans le gestionnaire.",
        "Portfolio updated from your server." to "Portefeuille mis à jour.",
        "No purchases were found in this statement." to "Aucun achat trouvé dans ce relevé.",
        "Choose the PDF again before confirming." to "Sélectionnez à nouveau le PDF avant de confirmer.",
        "Bond confirmation" to "Confirmation d’obligation",
        "Share purchase contract" to "Contrat d’achat d’actions",
        "Share contract" to "Contrat d’actions",
        "The PDF could not be saved. Try again." to "Le PDF n’a pas pu être enregistré. Réessayez.",
        "Purchase and PDF saved." to "Achat et PDF enregistrés.",
        "Purchase saved to your portfolio." to "Achat enregistré dans votre portefeuille.",
        "Purchase deleted." to "Achat supprimé.",
        "Share purchase saved." to "Achat d’actions enregistré.",
        "{0} Could not refresh the portfolio. Pull down on Home to update; do not submit it again." to
            "{0} Impossible d’actualiser le portefeuille. Faites glisser vers le bas pour actualiser ; ne soumettez pas l’achat à nouveau.",
        "Only invited accounts can be deleted here." to "Seuls les comptes invités peuvent être supprimés ici.",
        "Account deletion was not confirmed. Please try again." to
            "La suppression du compte n’a pas été confirmée. Réessayez.",
        "Your account and its data have been deleted." to "Votre compte et ses données ont été supprimés.",
        "Your account has been deleted. Saved sign-in could not be cleared from this device." to
            "Votre compte a été supprimé. La connexion enregistrée n’a pas pu être effacée de cet appareil.",
        "Pending bond" to "Obligation en attente",
        "No file needed. Confirm later with your BNR PDF." to
            "Aucun fichier nécessaire. Confirmez plus tard avec votre PDF BNR.",
        "No published bonds" to "Aucune obligation publiée",
        "Choose a bond" to "Choisissez une obligation",
        "Choose bond" to "Choisir une obligation",
        "Amount applied (RWF)" to "Montant demandé (RWF)",
        "In RWF 100,000 increments" to "Par tranches de 100 000 RWF",
        "Commission" to "Commission",
        "Total paid" to "Total payé",
        "Save pending purchase" to "Enregistrer l’achat en attente",
        "Review purchase" to "Vérifier l’achat",
        "Could not read this PDF" to "Impossible de lire ce PDF",
        "This PDF does not match the pending bond or applied amount." to
            "Ce PDF ne correspond pas à l’obligation en attente ou au montant demandé.",
        "Retry loading pending purchases" to "Recharger les achats en attente",
        "Confirm a pending purchase" to "Confirmer un achat en attente",
        "Applied · {0}" to "Demandé · {0}",
        "Updates your pending purchase" to "Met à jour votre achat en attente",
        "Allocated" to "Attribué",
        "Maturity" to "Échéance",
        "Coupon" to "Coupon",
        "Price" to "Cours",
        "Shares" to "Actions",
        "Cost" to "Coût",
        "Trade date" to "Date de transaction",
        "Text recognition used. Check the figures against your PDF." to
            "Reconnaissance de texte utilisée. Vérifiez les chiffres avec votre PDF.",
        "Save PDF and confirm purchase" to "Enregistrer le PDF et confirmer l’achat",
        "PDF saved and purchase confirmed. Could not refresh the portfolio. Pull down on Home to update; do not submit it again." to
            "PDF enregistré et achat confirmé. Impossible d’actualiser le portefeuille. Faites glisser la page Accueil vers le bas pour l’actualiser ; ne soumettez pas l’achat à nouveau.",
        "PDF saved and purchase confirmed." to "PDF enregistré et achat confirmé.",
        "The public report supplies the bond terms. Your recorded amount is used for this purchase." to
            "Le rapport public fournit les conditions de l’obligation. Le montant déjà enregistré est utilisé pour cet achat.",
        "This pending purchase is no longer available. Refresh your portfolio." to
            "Cet achat en attente n’est plus disponible. Actualisez votre portefeuille.",
        "The purchase changed. Review its latest details before confirming." to
            "L’achat a changé. Vérifiez ses dernières informations avant de confirmer.",
        "Confirm purchase" to "Confirmer l’achat",
        "Save purchase" to "Enregistrer l’achat",
        "Previous month" to "Mois précédent",
        "Today" to "Aujourd’hui",
        "Mark all as read" to "Tout marquer comme lu",
        "Marking as read…" to "Marquage en cours…",
        "Could not mark all notifications as read. Try again." to "Impossible de tout marquer comme lu. Réessayez.",
        "Yesterday" to "Hier",
        "Older" to "Plus anciennes",
        "Other dates" to "Autres dates",
        "Next month" to "Mois suivant",
        "Calendar month" to "Mois du calendrier",
        "Subscription window" to "Période de souscription",
        "{0} events" to "Événements de {0}",
        "About this calendar" to "À propos du calendrier",
        "No events" to "Aucun événement",
        "Next · {0} {1}" to "À venir · {0} {1}",
        "Record pending bond purchase" to "Enregistrer un achat d’obligation en attente",
        "Record purchase" to "Enregistrer un achat",
        "Issuances · BNR FY 2026/2027" to "Émissions · BNR 2026/2027",
        "Dates follow the BNR Treasury Bond Issuance Calendar for FY 2026/2027, as of 24 June 2026. The schedule runs from July 2026 to June 2027. Confirm changes with BNR or your broker." to
            "Les dates suivent le calendrier d’émission des obligations du Trésor de la BNR pour l’exercice 2026/2027, publié le 24 juin 2026. Il couvre juillet 2026 à juin 2027. Vérifiez les changements auprès de la BNR ou de votre courtier.",
        "Highlighted ranges run from the book opening date through the closing date. The calendar automatically highlights the current or nearest subscription window in the displayed month. Settlement, coupons and maturities are individual dates." to
            "Les plages surlignées vont de l’ouverture à la clôture des souscriptions. Le calendrier sélectionne automatiquement la période en cours ou la plus proche dans le mois affiché. Règlements, coupons et échéances sont des dates individuelles.",
        "Your payments come from active bond purchases. Coupons are schedule estimates, not confirmation that a payment was received." to
            "Vos paiements proviennent des achats d’obligations actifs. Les coupons sont des estimations du calendrier, pas une confirmation de réception du paiement.",
        "Got it" to "Compris",
        "{0}, subscriptions open {1}, close {2}" to "{0}, ouverture des souscriptions le {1}, clôture le {2}",
        "Opens" to "Ouverture",
        "Subscriptions" to "Souscriptions",
        "Closes" to "Clôture",
        ", today" to ", aujourd’hui",
        ", {0}, subscription window {1} to {2}" to ", {0}, souscription du {1} au {2}",
        ", no events" to ", aucun événement",
        "Collapse details" to "Réduire les détails",
        "Expand details" to "Afficher les détails",
        "Recorded applications" to "Demandes enregistrées",
        "Confirm the terms and submit your bid to your broker before the book closes." to
            "Confirmez les conditions et transmettez votre ordre au courtier avant la clôture.",
        "Confirm your bid with the broker before today’s closing deadline." to
            "Confirmez votre ordre auprès du courtier avant l’heure limite d’aujourd’hui.",
        "Check allocation, cash debit, and your purchase record with your broker." to
            "Vérifiez l’attribution, le débit et l’enregistrement de l’achat auprès de votre courtier.",
        "Review the prospectus and prepare your bid before the book opens." to
            "Consultez le prospectus et préparez votre ordre avant l’ouverture.",
        "Date" to "Date",
        "Broker" to "Courtier",
        "Estimated" to "Estimé",
        "{0} schedule · Expected net coupon; confirm receipt with your broker." to
            "Calendrier {0} · Coupon net prévu ; confirmez sa réception auprès du courtier.",
        "Expected principal repayment; confirm receipt with your broker." to
            "Remboursement du capital prévu ; confirmez sa réception auprès du courtier.",
        "Refreshing…" to "Actualisation…",
        "Couldn’t refresh" to "Échec de l’actualisation",
        "Release to refresh" to "Relâchez pour actualiser",
        "Pull to refresh" to "Tirez pour actualiser",
        "Refresh portfolio" to "Actualiser le portefeuille",
        "Jan" to "janv.",
        "Feb" to "févr.",
        "Mar" to "mars",
        "Apr" to "avr.",
        "May" to "mai",
        "Jun" to "juin",
        "Jul" to "juil.",
        "Aug" to "août",
        "Sep" to "sept.",
        "Oct" to "oct.",
        "Nov" to "nov.",
        "Dec" to "déc.",
        "Exchange close" to "Clôture boursière",
        "Contract prices {0}–{1} · median" to "Cours des contrats {0}–{1} · médiane",
        "Contract trade" to "Transaction contractuelle",
        "Unpriced" to "Cours indisponible",
        "Purchase cost" to "Coût d’achat",
        "Market value" to "Valeur de marché",
        "Since purchase" to "Depuis l’achat",
        "{0} shares · Total cost {1}" to "{0} actions · Coût total {1}",
        "{0} shares · {1}" to "{0} actions · {1}",
        "Owner account" to "Compte propriétaire",
        "Personal account" to "Compte personnel",
        "Privacy" to "Confidentialité",
        "Protect screenshots & recordings" to "Protéger les captures et enregistrements",
        "Hide numbers" to "Masquer les montants",
        "Temporarily required by capture protection" to "Requis temporairement par la protection des captures",
        "Conceal financial figures throughout the app" to "Masquer les chiffres financiers dans toute l’app",
        "PDF imports & your data" to "Imports PDF et données",
        "How your documents are handled" to "Traitement de vos documents",
        "Delete account" to "Supprimer le compte",
        "Permanently remove your account and data" to "Supprimer définitivement le compte et ses données",
        "Appearance" to "Apparence",
        "Chart style" to "Style du graphique",
        "Investing" to "Investissement",
        "Monthly investment target" to "Objectif d’investissement mensuel",
        "Security" to "Sécurité",
        "Secure sign-in" to "Connexion sécurisée",
        "Unlock with {0}" to "Déverrouiller avec {0}",
        "Remember sign-in on this device" to "Mémoriser la connexion sur cet appareil",
        "Set up a device screen lock first" to "Configurez d’abord le verrouillage de l’appareil",
        "Lock app now" to "Verrouiller l’app",
        "Require device authentication to reopen" to "Exiger l’authentification à la réouverture",
        "Passwords & AutoFill" to "Mots de passe et remplissage automatique",
        "Use your phone’s password manager" to "Utiliser le gestionnaire de mots de passe du téléphone",
        "Tools" to "Outils",
        "Investment simulator" to "Simulateur d’investissement",
        "Bond education" to "Comprendre les obligations",
        "Find bond purchases" to "Rechercher des achats d’obligations",
        "Links" to "Liens",
        "These links open in your browser." to "Ces liens s’ouvrent dans votre navigateur.",
        "Portfolio website" to "Site du portefeuille",
        "Password setup" to "Configurer le mot de passe",
        "Opens in browser" to "Ouvrir dans le navigateur",
        "Administration" to "Administration",
        "Accounts" to "Comptes",
        "View registered accounts" to "Voir les comptes enregistrés",
        "Invitations" to "Invitations",
        "Create and manage invitations" to "Créer et gérer les invitations",
        "Session" to "Session",
        "Sign out" to "Se déconnecter",
        "Enable secure sign-in" to "Activer la connexion sécurisée",
        "Confirm your password to unlock with {0}. The app locks when you leave it and remembers your sign-in after a restart." to
            "Confirmez votre mot de passe pour déverrouiller avec {0}. L’app se verrouille lorsque vous la quittez et conserve votre connexion après un redémarrage.",
        "Password" to "Mot de passe",
        "Enable" to "Activer",
        "PDFs are read on your device. Saving a purchase uploads its PDF to your private Documents. Review the figures before confirming." to
            "Les PDF sont lus sur votre appareil. Enregistrer un achat téléverse son PDF dans vos Documents privés. Vérifiez les chiffres avant de confirmer.",
        "Your phone’s password manager can fill your login. Enable Password AutoFill in your phone’s settings to use saved passwords.\n\nSecure sign-in is separate: it lets you reopen this app with device authentication without typing your password." to
            "Le gestionnaire de mots de passe de votre téléphone peut remplir vos identifiants. Activez le remplissage automatique dans les réglages du téléphone.\n\nLa connexion sécurisée est distincte : elle permet de rouvrir cette app avec l’authentification de l’appareil, sans saisir votre mot de passe.",
        "Done" to "Terminé",
        "Delete account?" to "Supprimer le compte ?",
        "Permanently delete {0}, its investments, documents and active sessions. This cannot be undone. Files you downloaded and entries in your phone’s password manager remain on your device." to
            "Supprimer définitivement {0}, ses investissements, documents et sessions actives. Cette action est irréversible. Les fichiers téléchargés et les entrées du gestionnaire de mots de passe restent sur votre appareil.",
        "Confirm your password" to "Confirmez votre mot de passe",
        "Sign out?" to "Se déconnecter ?",
        "Saved secure sign-in will be removed from this device. Your portfolio and password-manager entries remain available." to
            "La connexion sécurisée enregistrée sera supprimée de cet appareil. Votre portefeuille et les entrées du gestionnaire de mots de passe resteront disponibles.",
        "Bond purchases" to "Achats d’obligations",
        "Refresh {0}" to "Actualiser {0}",
        "Close" to "Fermer",
        "Search bonds, ISIN, broker" to "Rechercher une obligation, un ISIN, un courtier",
        "No bond purchases yet" to "Aucun achat d’obligation",
        "No matches" to "Aucun résultat",
        "Clear search" to "Effacer la recherche",
        "No accounts yet" to "Aucun compte",
        "Account" to "Compte",
        "Invitations are available" to "Les invitations sont ouvertes",
        "Invitations are unavailable" to "Les invitations sont fermées",
        "Active invitation" to "Invitation active",
        "Expires" to "Expiration",
        "Invitation email (optional)" to "E-mail d’invitation (facultatif)",
        "Create & share invitation" to "Créer et partager une invitation",
        "Close invitations" to "Fermer les invitations",
        "System" to "Système",
        "Light" to "Clair",
        "Dark" to "Sombre",
        "Bond name" to "Nom de l’obligation",
        "Issuer" to "Émetteur",
        "Government of Rwanda" to "Gouvernement du Rwanda",
        "Currency" to "Devise",
        "Purchase date · YYYY-MM-DD" to "Date d’achat · AAAA-MM-JJ",
        "Settlement date · YYYY-MM-DD" to "Date de règlement · AAAA-MM-JJ",
        "Maturity date · YYYY-MM-DD" to "Date d’échéance · AAAA-MM-JJ",
        "Tenor in years" to "Durée en années",
        "Face value" to "Valeur nominale",
        "Price (%)" to "Prix (%)",
        "Accrued interest paid" to "Intérêts courus payés",
        "Fees paid" to "Frais payés",
        "Annual coupon (%)" to "Coupon annuel (%)",
        "Withholding tax (%)" to "Retenue à la source (%)",
        "Coupon payments per year" to "Versements de coupon par an",
        "First coupon date · YYYY-MM-DD (optional)" to "Premier coupon · AAAA-MM-JJ (facultatif)",
        "Confirmed coupon dates, separated by commas" to "Dates de coupon confirmées, séparées par des virgules",
        "Account reference" to "Référence du compte",
        "Source URL (optional)" to "URL source (facultatif)",
        "Notes" to "Notes",
        "← Cancel" to "← Annuler",
        "Record keeping" to "Suivi des opérations",
        "Add bond purchase" to "Ajouter un achat d’obligation",
        "Edit purchase" to "Modifier l’achat",
        "Save the broker-confirmed terms. This updates the same portfolio as your web app." to
            "Enregistrez les conditions confirmées par le courtier. Le portefeuille est synchronisé avec votre app web.",
        "Instrument" to "Instrument",
        "Market" to "Marché",
        "Treasury minimum: 100,000, in multiples of 100,000." to
            "Minimum du Trésor : 100 000, par multiples de 100 000.",
        "The server applies 5% for Treasury bonds." to "Le serveur applique 5 % aux obligations du Trésor.",
        "Required for confirmed schedules. Leave empty for an estimated schedule." to
            "Requis pour un calendrier confirmé. Laissez vide pour une estimation.",
        "Schedule" to "Calendrier",
        "Status" to "Statut",
        "Total cash cost" to "Coût total décaissé",
        "Enter a valid {0}." to "Saisissez une valeur valide pour {0}.",
        "Rate" to "Taux",
        "Enter the bond name." to "Saisissez le nom de l’obligation.",
        "Face value must be positive." to "La valeur nominale doit être positive.",
        "Check the purchase details." to "Vérifiez les détails de l’achat.",
        "Saving…" to "Enregistrement…",
        "Security name" to "Nom du titre",
        "Ticker" to "Symbole",
        "Trade date · YYYY-MM-DD" to "Date de transaction · AAAA-MM-JJ",
        "Number of shares" to "Nombre d’actions",
        "Price per share (RWF)" to "Prix par action (RWF)",
        "Brokerage commission" to "Commission de courtage",
        "RSE transaction fee" to "Frais de transaction RSE",
        "CSD transaction levy" to "Prélèvement de transaction CSD",
        "CMA transaction fee" to "Frais de transaction CMA",
        "Contract note" to "Avis d’opéré",
        "CDS account number" to "Numéro de compte CDS",
        "CDS reference" to "Référence CDS",
        "Trade report ID" to "Référence de transaction",
        "Add share purchase" to "Ajouter un achat d’actions",
        "Record the details from your RSE purchase contract note." to
            "Saisissez les détails de votre avis d’opéré RSE.",
        "Gross consideration" to "Montant brut",
        "Total charges" to "Total des frais",
        "Net amount payable" to "Montant net à payer",
        "Enter a positive whole number of shares." to "Saisissez un nombre entier positif d’actions.",
        "Check the share details." to "Vérifiez les détails des actions.",
        "Save share purchase" to "Enregistrer l’achat d’actions",
        "Filled from your PDF" to "Extrait de votre PDF",
        "Review the extracted dates, amounts, and fees below. Nothing is saved until you confirm." to
            "Vérifiez les dates, montants et frais ci-dessous. Rien n’est enregistré avant confirmation.",
        "Text recognition was used. Check every field carefully." to
            "Reconnaissance de texte utilisée. Vérifiez attentivement chaque champ.",
        "Please complete: " to "Veuillez compléter : ",
        "Use an amount in RWF 100,000 increments." to "Utilisez un montant par tranches de 100 000 RWF.",
        "This bond has no settlement date yet." to "Cette obligation n’a pas encore de date de règlement.",
        "This bond has no maturity date yet." to "Cette obligation n’a pas encore de date d’échéance.",
        "Choose a bond that has not matured." to "Choisissez une obligation non échue.",
        "Choose a published bond." to "Choisissez une obligation publiée.",
        "Pending application. Allocation, executed price and coupon are unconfirmed; stored price is provisional." to
            "Demande en attente. Attribution, prix exécuté et coupon non confirmés ; le prix enregistré est provisoire.",
        "Some details could not be read. Try a clearer PDF." to
            "Certains détails sont illisibles. Essayez un PDF plus net.",
        "The PDF figures could not be verified. Try another confirmation PDF." to
            "Les chiffres du PDF n’ont pas pu être vérifiés. Essayez un autre PDF de confirmation.",
        "No purchase details were found." to "Aucun détail d’achat trouvé.",
        "Use a BNR bond confirmation PDF." to "Utilisez un PDF de confirmation d’obligation BNR.",
        "The PDF dates could not be verified." to "Les dates du PDF n’ont pas pu être vérifiées.",
        "Some figures could not be read. Try a clearer PDF." to
            "Certains chiffres sont illisibles. Essayez un PDF plus net.",
        "Unsupported purchase document." to "Document d’achat non pris en charge.",
        "This PDF does not match the pending purchase." to "Ce PDF ne correspond pas à l’achat en attente.",
        "Observation {0}" to "Observation {0}",
        "Latest · {0}" to "Dernier · {0}",
        "{0} chart, {1} observations. {2}, {3}" to "Graphique {0}, {1} observations. {2}, {3}",
        "Months: " to "Mois : ",
        "Import confirmed purchase" to "Importer un achat confirmé",
        "Coupon details from the shared BNR issuance report" to
            "Détails des coupons issus du rapport d’émission BNR partagé",
        "BNR confirmation or issuance results PDF" to "PDF BNR de confirmation ou résultats d’émission",
        "Accepted PDFs" to "PDF acceptés",
        "BNR bond results • Share purchase contracts • BK Capital statements" to
            "Résultats BNR • Contrats d’achat d’actions • Relevés BK Capital",
        "Reading PDF…" to "Lecture du PDF…",
        "Upload confirmation" to "Téléverser la confirmation",
        "Choose purchase PDF" to "Choisir le PDF d’achat",
        "Read on your device · Up to 10 MB" to "Lu sur votre appareil · 10 Mo maximum",
        "Monthly contribution (RWF)" to "Versement mensuel (RWF)",
        "Horizon in years" to "Horizon en années",
        "Start month (1–12)" to "Mois de départ (1–12)",
        "Start year" to "Année de départ",
        "Coupon reinvestment (%)" to "Réinvestissement des coupons (%)",
        "Auction fill rate (%)" to "Taux d’attribution aux enchères (%)",
        "Purchase minimum (RWF)" to "Achat minimum (RWF)",
        "Purchase charge (RWF)" to "Frais d’achat (RWF)",
        "← Home" to "← Accueil",
        "Plan the long term" to "Planifier à long terme",
        "Explore monthly contributions, cash injections, coupon reinvestment, auction allocation, and maturity proceeds." to
            "Explorez les versements mensuels, apports ponctuels, réinvestissements, attributions aux enchères et remboursements.",
        "Planning assumptions" to "Hypothèses de simulation",
        "Illustrative estimates. The model repeats the issuance tenor cycle and uses your configured rates; future auctions and returns are uncertain." to
            "Estimations indicatives. Le modèle répète le cycle des durées d’émission et utilise vos taux ; les enchères et rendements futurs sont incertains.",
        "Include my active RWF bond purchases" to "Inclure mes achats d’obligations RWF actifs",
        "Allowed tenors & annual coupons" to "Durées et coupons annuels",
        "{0} years" to "{0} ans",
        "{0}-year annual coupon (%)" to "Coupon annuel à {0} ans (%)",
        "Contribution periods" to "Périodes de versement",
        "When periods are added, they replace the default monthly contribution. Overlapping periods add together." to
            "Ces périodes remplacent le versement mensuel par défaut. Les périodes qui se chevauchent s’additionnent.",
        "Amount (RWF)" to "Montant (RWF)",
        "Start month index" to "Indice du mois de début",
        "End month index" to "Indice du mois de fin",
        "Remove period" to "Supprimer la période",
        "+ Contribution period" to "+ Période de versement",
        "One-time cash injections" to "Apports ponctuels",
        "Label" to "Libellé",
        "Month index" to "Indice du mois",
        "Remove injection" to "Supprimer l’apport",
        "Cash injection" to "Apport ponctuel",
        "+ Cash injection" to "+ Apport ponctuel",
        "Enter valid planning assumptions." to "Saisissez des hypothèses valides.",
        "Use a whole horizon between 1 and 100 years." to "Choisissez un horizon entier de 1 à 100 ans.",
        "Start month must be 1–12." to "Le mois de départ doit être compris entre 1 et 12.",
        "Use a whole start year between 2000 and 2199." to "Choisissez une année entière de 2000 à 2199.",
        "Purchase minimum must be positive." to "Le minimum d’achat doit être positif.",
        "Choose 1, 2, 3, 4, 6, or 12 coupon payments per year." to
            "Choisissez 1, 2, 3, 4, 6 ou 12 versements de coupon par an.",
        "Reinvestment and fill rates must be 0–100%." to
            "Les taux de réinvestissement et d’attribution doivent être de 0 à 100 %.",
        "Select at least one tenor." to "Sélectionnez au moins une durée.",
        "Coupon assumptions must be between 10.65% and 13.5%." to
            "Les coupons doivent être compris entre 10,65 % et 13,5 %.",
        "Invalid contribution amount." to "Montant de versement invalide.",
        "Invalid start month." to "Mois de début invalide.",
        "Invalid end month." to "Mois de fin invalide.",
        "Contribution periods must fit the horizon." to "Les périodes doivent tenir dans l’horizon.",
        "Invalid injection amount." to "Montant d’apport invalide.",
        "Invalid injection month." to "Mois d’apport invalide.",
        "Cash injections must fit the horizon." to "Les apports doivent tenir dans l’horizon.",
        "Calculate projection" to "Calculer la projection",
        "No projection yet" to "Aucune projection",
        "Edit assumptions" to "Modifier les hypothèses",
        "Projected account value" to "Valeur projetée du compte",
        "Bond portfolio" to "Portefeuille obligataire",
        "Cash balance" to "Solde disponible",
        "Total contributions & charges" to "Total des versements et frais",
        "Total net coupons" to "Total des coupons nets",
        "Reinvested coupons" to "Coupons réinvestis",
        "Annual passive income" to "Revenu passif annuel",
        "Monthly passive income" to "Revenu passif mensuel",
        "50M milestone month" to "Mois du seuil de 50 M",
        "100M milestone month" to "Mois du seuil de 100 M",
        "200M milestone month" to "Mois du seuil de 200 M",
        "Income crossover year" to "Année de croisement des revenus",
        "Not reached" to "Non atteint",
        "Projected monthly account value" to "Valeur mensuelle projetée du compte",
        "Monthly projection" to "Projection mensuelle",
        "Closing account" to "Solde de clôture",
        "Contribution" to "Versement",
        "New bond purchase" to "Nouvel achat d’obligation",
        "Matured principal" to "Capital remboursé",
        "Learning library" to "Bibliothèque pédagogique",
        "Learn about bonds and investment planning." to
            "Découvrez les obligations et la planification des investissements.",
        "Search lessons" to "Rechercher une leçon",
        "No lessons available" to "Aucune leçon",
        "Open source ↗" to "Ouvrir la source ↗",
        "Asset allocation" to "Répartition des actifs",
        "Previous insight" to "Conseil précédent",
        "Next insight" to "Conseil suivant",
        "Missing documents" to "Documents manquants",
        "See all" to "Tout voir",
        "Your investments" to "Vos investissements",
        "Past 12 months" to "12 derniers mois",
        "Bonds" to "Obligations",
        "No bonds in the past year" to "Aucune obligation cette année",
        "No {0} bonds" to "Aucune obligation ({0})",
        "Show all" to "Tout afficher",
        "No shares in the past year" to "Aucune action cette année",
        "Gabo logo" to "Logo Gabo",
        "Home" to "Accueil",
        "Markets" to "Marchés",
        "Go to Home" to "Aller à l’accueil",
        "Portfolio" to "Portefeuille",
        "Your way forward" to "Votre voie vers l’avenir",
        "Shares at purchase cost" to "Actions au coût d’achat",
        "Some shares at purchase cost" to "Certaines actions au coût d’achat",
        "Cached closing prices" to "Cours de clôture en cache",
        "Latest closing prices" to "Derniers cours de clôture",
        "Bonds at principal value" to "Obligations à la valeur nominale",
        "About this estimate" to "À propos de l’estimation",
        "{0}\n\nTracked investments, including pending requests at recorded amounts. Bonds use principal value; shares use the latest available RSE closing price. Unpriced shares use purchase cash cost. Cash balances, liabilities, dividends and selling fees are excluded. Annual coupons are shown separately." to
            "{0}\n\nInvestissements suivis, y compris les demandes en attente aux montants enregistrés. Les obligations sont valorisées au nominal ; les actions au dernier cours de clôture RSE disponible. Sans cours, le coût d’achat est utilisé. Soldes bancaires, dettes, dividendes et frais de vente sont exclus. Les coupons annuels sont affichés séparément.",
        "Estimated net worth" to "Patrimoine estimé",
        "Valuation basis" to "Base de valorisation",
        "Bond principal" to "Capital obligataire",
        "RSE equity value" to "Valeur des actions RSE",
        "Annual net coupon" to "Coupon net annuel",
        "Cash allocation" to "Répartition des coûts",
        "Shares {0}, bonds {1} of cash cost" to "Actions {0}, obligations {1} du coût décaissé",
        "No cost" to "Aucun coût",
        "Coupon income" to "Revenus des coupons",
        "Annual net" to "Net annuel",
        "Accrued" to "Couru",
        "No upcoming coupons" to "Aucun coupon à venir",
        "Open coupon in calendar" to "Voir le coupon dans le calendrier",
        "Next coupon · {0}" to "Prochain coupon · {0}",
        "Monthly target" to "Objectif mensuel",
        "Check progress" to "Voir la progression",
        "Invested" to "Investi",
        "Remaining" to "Restant",
        "{0} · Target reached" to "{0} · Objectif atteint",
        "{0} pending" to "{0} en attente",
        "Unavailable" to "Indisponible",
        "Invalid document URL." to "URL du document invalide.",
        "The server did not return a PDF." to "Le serveur n’a pas renvoyé de PDF.",
        "Document saved." to "Document enregistré.",
        "Search documents" to "Rechercher des documents",
        "Refresh documents" to "Actualiser les documents",
        "No documents yet" to "Aucun document",
        "Refresh" to "Actualiser",
        "Clear filters" to "Effacer les filtres",
        "Download {0}" to "Télécharger {0}",
        "Closes & trades · known dates only" to "Clôtures et transactions · dates connues uniquement",
        "Exchange closes · known dates only" to "Clôtures boursières · dates connues uniquement",
        "Contract prices unavailable" to "Cours contractuels indisponibles",
        "No price history" to "Aucun historique de cours",
        "Retry price history" to "Recharger l’historique des cours",
        "Stale prices" to "Cours anciens",
        "Refresh prices" to "Actualiser les cours",
        "Company {0} of {1}" to "Entreprise {0} sur {1}",
        "Your holdings" to "Vos positions",
        "No active share holdings" to "Aucune position en actions active",
        "Watchlist" to "Liste de suivi",
        "Closing prices · excludes dividends and selling fees" to
            "Cours de clôture · hors dividendes et frais de vente",
        "Search bond or ISIN" to "Rechercher une obligation ou un ISIN",
        "No bond prices yet" to "Aucun cours obligataire",
        "Saved closing prices" to "Cours de clôture enregistrés",
        "Refresh investment history" to "Actualiser l’historique des investissements",
        "History unavailable" to "Historique indisponible",
        "Try again" to "Réessayer",
        "Search investments" to "Rechercher des investissements",
        "No investments found" to "Aucun investissement trouvé",
        "Opening file" to "Ouverture du fichier",
        "Extracting data" to "Extraction des données",
        "Checking details" to "Vérification des détails",
        "Confirming purchase" to "Confirmation de l’achat",
        "Choose a PDF of up to 10 MB." to "Choisissez un PDF de 10 Mo maximum.",
        "This PDF does not match the statement purchase. Choose its confirmation document." to
            "Ce PDF ne correspond pas à l’achat du relevé. Choisissez son document de confirmation.",
        "Missing PDF · {0} · {1}" to "PDF manquant · {0} · {1}",
        "Upload missing confirmation" to "Téléverser la confirmation manquante",
        "BK Capital statement" to "Relevé BK Capital",
        "Check again" to "Vérifier à nouveau",
        "{0} recorded · {1} missing PDFs" to "{0} enregistrés · {1} PDF manquants",
        "Recorded · {0}" to "Enregistré · {0}",
        "Missing PDFs stay in your portfolio as reminders. Amounts are added to totals after confirmation." to
            "Les PDF manquants restent comme rappels dans votre portefeuille. Les montants sont ajoutés aux totaux après confirmation.",
        "No missing documents" to "Aucun document manquant",
        "Expanded" to "Développé",
        "Collapsed" to "Réduit",
        "Collapse purchase" to "Réduire l’achat",
        "Expand purchase" to "Développer l’achat",
        "Pending" to "En attente",
        "Next coupon" to "Prochain coupon",
        "No remaining coupons" to "Aucun coupon restant",
        "Net per payment" to "Net par versement",
        "Scheduled to date" to "Prévu à ce jour",
        "Accrued coupon" to "Coupon couru",
        "Remaining coupons" to "Coupons restants",
        "Coupon schedule · {0}" to "Calendrier des coupons · {0}",
        "Manage purchase" to "Gérer l’achat",
        "Details" to "Détails",
        "Purchase date" to "Date d’achat",
        "First coupon" to "Premier coupon",
        "Fees" to "Frais",
        "Coupon rate" to "Taux du coupon",
        "Withholding tax" to "Retenue à la source",
        "Payments per year" to "Versements par an",
        "{0} shares · Cost {1}" to "{0} actions · Coût {1}",
        "Exchange" to "Bourse",
        "CDS account" to "Compte CDS",
        "Trade report" to "Référence de transaction",
        "Price per share" to "Prix par action",
        "Source document" to "Document source",
        "Awaiting BNR confirmation" to "En attente de confirmation BNR",
        "Amount applied" to "Montant demandé",
        "Recorded" to "Enregistré",
        "Expected settlement" to "Règlement prévu",
        "Your target is hidden." to "Votre objectif est masqué.",
        "Show numbers to edit" to "Afficher les montants pour modifier",
        "Confirmed purchases, including fees." to "Achats confirmés, frais inclus.",
        "Saved on this device." to "Enregistré sur cet appareil.",
        "Save" to "Enregistrer",
        "Recent months" to "Mois récents",
        "This month’s target reached" to "Objectif du mois atteint",
        "{0} to your target" to "{0} avant votre objectif",
        "Calendar" to "Calendrier",
        "Documents" to "Documents",
        "Stocks" to "Actions",
        "Settings" to "Réglages",
        "Statement review" to "Vérification du relevé",
        "Pending purchase" to "Achat en attente",
        "Add purchase" to "Ajouter un achat",
        "Review bond" to "Vérifier l’obligation",
        "Add bond" to "Ajouter une obligation",
        "Edit bond" to "Modifier l’obligation",
        "Review shares" to "Vérifier les actions",
        "Add shares" to "Ajouter des actions",
        "Simulator" to "Simulateur",
        "Learn" to "Apprendre",
        "Bond details" to "Détails de l’obligation",
        "All investments" to "Tous les investissements",
        "Investment journal" to "Journal d’investissement",
        "Back" to "Retour",
        "Dismiss" to "Fermer",
        "Your investment journal" to "Votre journal d’investissement",
        "Get started" to "Commencer",
        "Welcome back" to "Bon retour",
        "Track your investments, coupon income, and what comes next." to
            "Suivez vos investissements, revenus de coupons et prochaines échéances.",
        "Create your account" to "Créer votre compte",
        "Sign in to your portfolio" to "Connectez-vous à votre portefeuille",
        "Your invitation works once. Your portfolio stays private to your account." to
            "Votre invitation est à usage unique. Votre portefeuille reste privé.",
        "Use your email and password to access your own investments." to
            "Utilisez votre e-mail et votre mot de passe pour accéder à vos investissements.",
        "Email" to "E-mail",
        "Confirm password" to "Confirmer le mot de passe",
        "Invitation token" to "Jeton d’invitation",
        "Use at least 15 characters. A long, unique passphrase works well." to
            "Utilisez au moins 15 caractères. Une phrase longue et unique convient bien.",
        "Save sign-in with {0}" to "Enregistrer la connexion avec {0}",
        "Securely saved on this device" to "Enregistré en sécurité sur cet appareil",
        "Set up device authentication first" to "Configurez d’abord l’authentification de l’appareil",
        "Enter an invitation and matching passwords of at least 15 characters." to
            "Saisissez une invitation et des mots de passe identiques d’au moins 15 caractères.",
        "Create account" to "Créer le compte",
        "Open private portfolio" to "Ouvrir mon portefeuille privé",
        "Already have an account? Sign in" to "Vous avez déjà un compte ? Se connecter",
        "Use an invitation" to "Utiliser une invitation",
        "Your portfolio stays private" to "Votre portefeuille reste privé",
        "Pause logo animation" to "Mettre l’animation du logo en pause",
        "Play logo animation" to "Reprendre l’animation du logo",
        "SECURE ACCESS" to "ACCÈS PROTÉGÉ",
        "Bonds · Shares · Documents" to "Obligations · Actions · Documents",
        "Portfolio locked" to "Portefeuille verrouillé",
        "Your saved sign-in is protected on this device." to
            "Votre connexion enregistrée est protégée sur cet appareil.",
        "Unlocking…" to "Déverrouillage…",
        "Use password instead" to "Utiliser le mot de passe",
        "Delete purchase?" to "Supprimer l’achat ?",
        "This removes {0} from your synchronized portfolio." to "Cela retire {0} de votre portefeuille synchronisé.",
        "Delete" to "Supprimer",
        "Keep purchase" to "Conserver l’achat",
        "← Back" to "← Retour",
        "Purchase details" to "Détails de l’achat",
        "Coupon tracking" to "Suivi des coupons",
        "{0} schedule · as of {1}" to "Calendrier {0} · au {1}",
        "Scheduled past" to "Échéances passées",
        "Upcoming" to "À venir",
        "Blocks screenshots and screen recordings" to "Bloque les captures et enregistrements d’écran",
        "Masks numbers on screen and in screenshots and recordings" to
            "Masque les chiffres à l’écran, dans les captures et les enregistrements",
        "Masks financial numbers only in captures (experimental)" to
            "Masque les chiffres financiers uniquement dans les captures (expérimental)",
        "screen lock" to "verrouillage de l’écran",
        "device authentication" to "authentification de l’appareil",
        "Device authentication is already open." to "L’authentification de l’appareil est déjà ouverte.",
        "Unlock Gabo" to "Déverrouiller Gabo",
        "Access your saved portfolio sign-in" to "Accéder à votre connexion enregistrée",
        "Saved sign-in is unavailable. Use your password to sign in again." to
            "Connexion enregistrée indisponible. Connectez-vous avec votre mot de passe.",
        "Saved sign-in is too large." to "La connexion enregistrée est trop volumineuse.",
        "Set up device biometrics or a screen lock first." to "Configurez la biométrie ou le verrouillage de l’écran.",
        "Could not securely save your sign-in." to "Impossible d’enregistrer votre connexion en sécurité.",
        "Could not remove saved sign-in." to "Impossible de supprimer la connexion enregistrée.",
        "A file picker is already open." to "Un sélecteur de fichier est déjà ouvert.",
        "Could not open the selected PDF." to "Impossible d’ouvrir le PDF sélectionné.",
        "A save dialog is already open." to "Une boîte d’enregistrement est déjà ouverte.",
        "Unable to save the document." to "Impossible d’enregistrer le document.",
        "Share invitation" to "Partager l’invitation",
        "No active window is available." to "Aucune fenêtre active disponible.",
        "A document picker is already open." to "Un sélecteur de document est déjà ouvert.",
        "Could not read the selected PDF." to "Impossible de lire le PDF sélectionné.",
        "The selected PDF is empty." to "Le PDF sélectionné est vide.",
        "Unable to prepare the document." to "Impossible de préparer le document.",
        "The local engine is closed." to "Le moteur local est fermé.",
        "Unknown investment operation." to "Opération d’investissement inconnue.",
        "Could not read this purchase PDF. Try a clearer copy." to
            "Impossible de lire ce PDF d’achat. Essayez une copie plus nette.",
        "The investment operation could not be completed. Check the input and try again." to
            "L’opération n’a pas pu être effectuée. Vérifiez la saisie et réessayez.",
        "Could not recognize this PDF. Use a BNR bond result, share purchase contract or BK Capital statement." to
            "PDF non reconnu. Utilisez un résultat BNR, un contrat d’achat d’actions ou un relevé BK Capital.",
        "Reading page {0} of {1}…" to "Lecture de la page {0} sur {1}…",
        "Recognizing page {0} on this device…" to "Reconnaissance de la page {0} sur cet appareil…",
        "Numbers hidden while screen sharing is active" to "Montants masqués pendant le partage d’écran",
        "Screen shield unavailable; numbers stay hidden" to "Protection indisponible ; les montants restent masqués",
        "Best-effort capture shielding; numbers stay visible" to "Protection des captures au mieux ; montants visibles",
        "device passcode" to "code de l’appareil",
        "Unlock your saved Gabo sign-in" to "Déverrouiller votre connexion Gabo enregistrée",
        "Set up Face ID, Touch ID, or a device passcode first." to
            "Configurez d’abord Face ID, Touch ID ou le code de l’appareil.",
        "Save in Passwords?" to "Enregistrer dans Mots de passe ?",
        "Save your sign-in for {0} in Apple Passwords so you can use AutoFill next time." to
            "Enregistrez vos identifiants pour {0} dans Mots de passe Apple afin de les remplir automatiquement la prochaine fois.",
        "Not now" to "Plus tard",
        "Save password" to "Enregistrer le mot de passe",
        "Password wasn’t saved" to "Le mot de passe n’a pas été enregistré",
        "You can continue signing in. Try saving again later, or add the login in Apple Passwords." to
            "Vous pouvez continuer. Réessayez plus tard ou ajoutez les identifiants dans Mots de passe Apple.",
        "Continue" to "Continuer",
        "Hello, {0}!" to "Bonjour, {0} !",
        "Saved session is invalid." to "La session enregistrée est invalide.",
        "Saved session belongs to another server." to "La session enregistrée appartient à un autre serveur.",
        "Enter a valid server origin." to "Saisissez une adresse de serveur valide.",
        "Use an HTTPS server URL. HTTP is available in debug builds only." to
            "Utilisez une URL HTTPS. HTTP est réservé aux versions de développement.",
        "Enter the server origin only, for example {0}" to "Saisissez uniquement l’origine du serveur, par exemple {0}",
        "Invalid API path." to "Chemin API invalide.",
        "Response is too large." to "La réponse est trop volumineuse.",
        "Server returned HTTP {0}. Please try again." to "Le serveur a renvoyé HTTP {0}. Réessayez.",
        "Bond Education" to "Comprendre les obligations",
        "No finance knowledge required" to "Aucune connaissance financière requise",
        "Rwanda bondsfrom absolute zero." to "Les obligations rwandaises, en partant de zéro.",
        "Start here even if words such as coupon, par, yield, or maturity mean nothing to you yet. The course first explains borrowing and lending with one simple RWF 100,000 example. Each level then adds one new idea, repeats the important definitions in context, and gradually builds toward evaluating real Rwanda Treasury bonds on the Rwanda Stock Exchange." to
            "Commencez ici même si les mots coupon, pair, rendement ou échéance vous sont inconnus. Ce cours explique d’abord l’emprunt et le prêt avec un exemple de 100 000 RWF. Chaque niveau ajoute une notion, reprend les définitions en contexte et vous guide vers l’analyse des obligations du Trésor rwandais cotées à la Bourse du Rwanda.",
        "Level 0" to "Niveau 0",
        "Understand the promise" to "Comprendre l’engagement",
        "Who borrows, who lends, what gets paid, and when." to
            "Qui emprunte, qui prête, quels paiements et à quelles dates.",
        "Levels 1–2" to "Niveaux 1–2",
        "Understand the numbers" to "Comprendre les chiffres",
        "Face value, coupon cash, price, tax, and yield." to "Valeur nominale, coupons, prix, fiscalité et rendement.",
        "Level 3 · Advanced" to "Niveau 3 · Avancé",
        "Evaluate and execute" to "Évaluer et passer un ordre",
        "Compare listings, contact a broker, and place an order." to
            "Comparer les cotations, contacter un courtier et passer un ordre.",
        "00 · Start from zero" to "00 · Partir de zéro",
        "01 · Learn the numbers" to "01 · Comprendre les chiffres",
        "02 · Avoid bad deals" to "02 · Éviter les mauvais achats",
        "03 · Execute the deal" to "03 · Passer un ordre",
        "Learning path" to "Parcours pédagogique",
        "00Start from zeroDefinitions, 100k units, and beginner FAQ" to
            "00 Partir de zéro · Définitions, tranches de 100 000 et questions de débutant",
        "01Learn the numbersFace value, coupon, price, and tax" to
            "01 Comprendre les chiffres · Nominal, coupon, prix et fiscalité",
        "02Avoid bad dealsYTM, premiums, and reinvestment risk" to
            "02 Éviter les mauvais achats · Rendement actuariel, surcote et risque de réinvestissement",
        "03Execute the dealBroker orders, discounts, and RSE screening" to
            "03 Passer un ordre · Courtier, décote et analyse RSE",
        "Educational analysis only. Confirm live prices, settlement amounts, tax treatment, and security terms with the official prospectus and your broker." to
            "Analyse pédagogique uniquement. Confirmez les cours actuels, les montants de règlement, la fiscalité et les conditions du titre avec le prospectus officiel et votre courtier.",
        "Level 0 · Start here" to "Niveau 0 · Commencer ici",
        "A bond is a formal government I.O.U." to
            "Une obligation est une reconnaissance de dette officielle de l’État.",
        "Imagine lending money to someone who gives you a written promise showing how much they borrowed, when they will pay you interest, and the date they will return your original money. A Treasury bond is the Government version of that promise. It has more rules and an electronic ownership record, but the basic idea is still lending." to
            "Imaginez prêter de l’argent contre une promesse écrite précisant la somme empruntée, les dates d’intérêts et la date de remboursement du capital. Une obligation du Trésor est la version étatique de cet engagement. Les règles et l’enregistrement électronique sont plus élaborés, mais le principe reste un prêt.",
        "First definition" to "Première définition",
        "What Is a Rwanda Treasury Bond?" to "Qu’est-ce qu’une obligation du Trésor rwandais ?",
        "When the Government of Rwanda needs money for public financing, it can issue Treasury bonds. The Government is the issuer: it creates the promise and owes the payments. You are the investor: you provide the money and receive the promised cash flows. You are lending to the Government, not buying a piece of it." to
            "Pour financer les dépenses publiques, l’État rwandais peut émettre des obligations du Trésor. L’État est l’émetteur : il crée l’engagement et doit les paiements. Vous êtes l’investisseur : vous apportez l’argent et recevez les flux promis. Vous prêtez à l’État ; vous n’en achetez pas une part.",
        "The bond identifies how much principal exists, how interest is calculated, when interest is scheduled to be paid, and when principal is scheduled to be returned. Rwanda Treasury bonds commonly pay interest twice per year, but each bond series has its own exact dates. A buyer must read the prospectus or confirmation for that particular series rather than assuming that every bond pays in the same months." to
            "L’obligation précise le capital, le calcul des intérêts, leurs dates de versement et la date de remboursement. Les obligations du Trésor rwandais versent couramment des intérêts deux fois par an, mais chaque série possède ses dates exactes. Consultez son prospectus ou sa confirmation plutôt que de supposer des mois identiques pour tous les titres.",
        "Treasury bonds are often described as lower-credit-risk investments because payment is backed by the Government. Lower credit risk does not make every purchase price good and does not make the account value permanently stable. If the investor sells before maturity, the selling price can be above or below the original purchase price. Inflation can also reduce what future Rwandan francs can buy." to
            "Ces obligations sont souvent considérées comme présentant un risque de crédit moindre grâce à la garantie de l’État. Cela ne rend ni tous les prix d’achat intéressants, ni la valeur du compte stable. Avant l’échéance, le prix de vente peut dépasser ou être inférieur au prix d’achat. L’inflation réduit aussi le pouvoir d’achat des francs futurs.",
        "A familiar comparison is a brand-new high-end smartphone. The manufacturer releases one model with fixed specifications, but later owners may resell that same phone for different prices. Someone who urgently needs cash might sell cheaply; strong demand might push another resale price higher. A bond behaves similarly on the secondary market: its face value, coupon, and maturity stay attached to the bond, while the price buyers and sellers agree to can move." to
            "Pensez à un smartphone haut de gamme neuf : ses caractéristiques restent fixes, mais ses propriétaires peuvent le revendre à différents prix. Un besoin urgent de liquidités peut faire baisser le prix ; une forte demande peut le relever. Sur le marché secondaire, le nominal, le coupon et l’échéance de l’obligation restent fixes alors que le prix négocié varie.",
        "The whole bond in one sentence" to "Toute l’obligation en une phrase",
        "You provide money now; the issuer promises interest on scheduled dates and principal at maturity." to
            "Vous avancez de l’argent ; l’émetteur promet des intérêts aux dates prévues et le remboursement du capital à l’échéance.",
        "One slow example" to "Un exemple pas à pas",
        "Follow RWF 100,000 from Purchase to Maturity" to "Suivre 100 000 RWF de l’achat à l’échéance",
        "Imagine a new Treasury bond with RWF 100,000 of face value, a 12% annual coupon rate, two coupon payments per year, and a five-year maturity. For this first example, assume it is bought at its original issue for exactly RWF 100,000 and ignore tax and fees temporarily. Removing those extra details lets us see the basic promise clearly." to
            "Prenons une nouvelle obligation de 100 000 RWF de nominal, avec un coupon annuel de 12 %, deux versements par an et une échéance à cinq ans. Supposons un achat à l’émission pour exactement 100 000 RWF, sans impôts ni frais pour ce premier exemple. Cela permet de voir clairement l’engagement de base.",
        "The annual interest calculation is RWF 100,000 multiplied by 12%, which equals RWF 12,000 per year. Because payment happens twice per year, each scheduled coupon is half of RWF 12,000, or RWF 6,000. The investor does not normally receive a little interest every day in the bank account. Interest accumulates economically, but cash arrives on the scheduled coupon dates." to
            "L’intérêt annuel est de 100 000 RWF × 12 % = 12 000 RWF. Avec deux versements, chaque coupon prévu est de 6 000 RWF. L’investisseur ne reçoit généralement pas d’intérêts chaque jour sur son compte : ils s’accumulent économiquement, mais sont versés aux dates prévues.",
        "If the investor holds the bond for all five years and the Government pays as agreed, the investor receives ten coupon payments of RWF 6,000. Total gross coupon cash is therefore RWF 60,000. On the maturity date, the investor also receives the RWF 100,000 principal. The principal repayment is not an extra RWF 100,000 profit; it is the original amount lent being returned." to
            "Si l’investisseur conserve l’obligation cinq ans et que l’État paie comme prévu, il reçoit dix coupons de 6 000 RWF, soit 60 000 RWF bruts. À l’échéance, il récupère aussi ses 100 000 RWF de capital. Ce remboursement n’est pas un bénéfice supplémentaire : c’est la restitution de la somme prêtée.",
        "You provide" to "Vous apportez",
        "RWF 100,000" to "100 000 RWF",
        "The original amount lent in this simplified example." to
            "La somme initialement prêtée dans cet exemple simplifié.",
        "You receive during 5 years" to "Vous recevez sur 5 ans",
        "10 × RWF 6,000" to "10 × 6 000 RWF",
        "Gross semiannual coupons before tax." to "Coupons semestriels bruts, avant impôt.",
        "You receive at maturity" to "Vous recevez à l’échéance",
        "The principal is returned if payment occurs as agreed." to
            "Le capital est restitué si les paiements ont lieu comme prévu.",
        "Why can't I invest an arbitrary RWF 97,000 from the start? Why is it tied to the 100k unit rule?" to
            "Pourquoi ne puis-je pas investir exactement 97 000 RWF au départ ? Pourquoi des tranches de 100 000 ?",
        "A Government bond is a standardized loan certificate, not a savings account that accepts any balance. BNR auction notices commonly structure non-competitive amounts in multiples of RWF 100,000. You choose how many face-value blocks you want." to
            "Une obligation d’État est un prêt standardisé, pas un compte d’épargne acceptant n’importe quel solde. Les avis d’adjudication BNR prévoient couramment des offres non compétitives par multiples de 100 000 RWF. Vous choisissez le nombre de tranches de nominal.",
        "The market price of a block can move, just as a used smartphone can resell above or below its launch price. A block priced at 97 costs RWF 97,000 clean, but it remains a RWF 100,000 face-value block in the securities record." to
            "Le prix d’une tranche peut varier, comme celui d’un smartphone d’occasion. Une tranche cotée à 97 coûte 97 000 RWF hors intérêts courus, mais représente toujours 100 000 RWF de nominal dans le registre des titres.",
        "1 block = RWF 100,000 face value 5 blocks = RWF 500,000 face value At price 97, 5 blocks cost RWF 485,000 clean" to
            "1 tranche = 100 000 RWF de nominal ; 5 tranches = 500 000 RWF. Au prix de 97, ces 5 tranches coûtent 485 000 RWF hors intérêts courus.",
        "Words you will see repeatedly" to "Les termes que vous retrouverez",
        "The Beginner Vocabulary" to "Le vocabulaire du débutant",
        "Principal is the amount borrowed and expected to be repaid at maturity. Face value or par value is the principal amount printed in the bond records and used to calculate coupon cash. In everyday discussion, these terms often point to the same contractual amount." to
            "Le capital est le montant emprunté à rembourser à l’échéance. La valeur nominale, ou pair, est le capital inscrit au registre de l’obligation et servant au calcul des coupons. Dans le langage courant, ces termes désignent souvent la même somme contractuelle.",
        "Interest is the compensation paid for using someone else's money. A coupon is one scheduled interest payment. The coupon rate is the annual percentage applied to face value to determine coupon cash. A 12% coupon rate on RWF 100,000 face value means RWF 12,000 gross interest per full year, not necessarily a 12% return on whatever market price a later buyer pays." to
            "L’intérêt rémunère l’utilisation de l’argent d’autrui. Un coupon est un versement d’intérêt prévu. Le taux du coupon est le pourcentage annuel appliqué au nominal. À 12 % sur 100 000 RWF, il produit 12 000 RWF bruts par an ; ce n’est pas nécessairement un rendement de 12 % sur le prix de marché payé par un acheteur ultérieur.",
        "Maturity is the contractual end date when principal is due. Tenor describes the bond's length, often measured from original issuance to maturity. Remaining maturity describes how much time is left today. A bond originally issued with a 20-year tenor may have only 12 years remaining when you discover it." to
            "L’échéance est la date contractuelle de remboursement du capital. La durée initiale va généralement de l’émission à l’échéance. La durée résiduelle est le temps restant aujourd’hui. Une obligation émise sur 20 ans peut n’avoir plus que 12 ans à courir lorsque vous la découvrez.",
        "Price is what a buyer must pay to acquire the bond. Price and face value can be different after issuance. Yield is a way of expressing the return created by the cash flows relative to the price paid. The coupon rate belongs to the bond; yield changes when the market price or remaining time changes." to
            "Le prix est la somme à payer pour acheter l’obligation ; après l’émission, il peut différer du nominal. Le rendement exprime le retour des flux par rapport au prix payé. Le taux du coupon appartient au titre ; le rendement évolue avec le prix et le temps restant.",
        "Where a purchase happens" to "Où se déroule un achat",
        "Primary Market, Secondary Market, Broker, and CSD" to "Marché primaire, marché secondaire, courtier et CSD",
        "The primary market is where newly issued or reopened Government debt is offered. The National Bank of Rwanda acts as fiscal agent in the issuance process. Investors submit orders or bids through the permitted channels, often with assistance from an intermediary such as BK Capital. Money raised in the primary market goes toward the Government financing operation." to
            "Le marché primaire propose les nouvelles émissions ou réouvertures de dette publique. La Banque nationale du Rwanda agit comme agent financier de l’État. Les investisseurs soumettent leurs ordres par les canaux autorisés, souvent avec un intermédiaire tel que BK Capital. Les fonds levés financent l’opération de l’État.",
        "The secondary market is where an existing investor sells a bond to another investor after issuance. The Government is not creating a new bond in that trade. The buyer pays the seller through the market's trading and settlement process. Because buyers and sellers negotiate under current market conditions, an existing bond can trade at 97, 100, 107, or another price." to
            "Le marché secondaire permet à un investisseur de vendre une obligation existante à un autre. L’État n’émet pas de nouveau titre lors de cette transaction. L’acheteur paie le vendeur via les mécanismes de négociation et de règlement. Selon les conditions du marché, le titre peut se négocier à 97, 100, 107 ou un autre prix.",
        "A broker helps communicate orders, locate available bonds, execute trades, and provide a contract note or confirmation. The Central Securities Depository, commonly shortened to CSD, maintains electronic ownership and supports settlement. You do not normally receive a paper certificate that must be hidden at home; ownership is recorded electronically." to
            "Le courtier transmet les ordres, cherche les titres disponibles, exécute les transactions et fournit un avis d’opéré ou une confirmation. Le dépositaire central de titres (CSD) tient le registre électronique de propriété et facilite le règlement. La propriété est enregistrée électroniquement plutôt que sur un certificat à conserver chez soi.",
        "Beginner checkpoint" to "Point de contrôle",
        "At this point, you only need four ideas: a bond is a loan, coupons are interest payments, maturity is when principal is due, and an existing bond's market price can differ from its face value. The next level explains why that price difference changes your real return." to
            "Retenez quatre idées : l’obligation est un prêt, les coupons sont des intérêts, l’échéance est la date de remboursement du capital et le prix de marché peut différer du nominal. Le niveau suivant explique l’effet de cet écart sur votre rendement réel.",
        "If an investor sells a RWF 100,000 bond block for 97k, can I pay 97k and still own 100k face value?" to
            "Si un investisseur vend une tranche nominale de 100 000 RWF à 97 000, puis-je payer 97 000 et posséder 100 000 de nominal ?",
        "Yes. Think of it like a high-end smartphone that originally came with a fixed specification. A person who urgently needs cash may resell that same phone for less, but the phone does not lose its original storage capacity. Here, the previous investor accepts RWF 97,000 clean for a bond block registered with RWF 100,000 face value." to
            "Oui. Comme un smartphone revendu moins cher sans perdre sa capacité de stockage, une obligation conserve son nominal. Le vendeur accepte ici 97 000 RWF hors intérêts courus pour une tranche enregistrée à 100 000 RWF de nominal.",
        "After settlement, the electronic ownership record moves to your CSD account. Coupon cash and maturity principal follow the RWF 100,000 face value, not the RWF 97,000 bargain price. Your final debit can still include accrued interest and fees." to
            "Après règlement, la propriété passe sur votre compte CSD. Les coupons et le remboursement suivent les 100 000 RWF de nominal, pas les 97 000 RWF du prix avantageux. Votre débit final peut néanmoins comprendre les intérêts courus et les frais.",
        "Clean price: RWF 97,000 Face value owned: RWF 100,000 12% annual gross coupon: RWF 12,000 Principal due at maturity: RWF 100,000" to
            "Prix hors coupon couru : 97 000 RWF ; nominal détenu : 100 000 RWF ; coupon annuel brut à 12 % : 12 000 RWF ; capital dû à l’échéance : 100 000 RWF.",
        "Level 1 · Learn the numbers" to "Niveau 1 · Comprendre les chiffres",
        "Now separate the bond's promise from the price you pay." to
            "Distinguer l’engagement de l’obligation du prix payé.",
        "Level 0 used a new bond bought for exactly its face value. Real secondary-market purchases are less tidy. The bond keeps its original coupon and maturity date, but its price moves. This level introduces one distinction at a time: face value versus price, coupon rate versus yield, clean price versus total settlement cash, and gross coupon versus after-tax coupon." to
            "Le niveau 0 utilisait une obligation neuve achetée au nominal. Sur le marché secondaire, le coupon et l’échéance restent fixes mais le prix varie. Nous distinguons progressivement nominal et prix, coupon et rendement, prix hors coupon couru et règlement total, puis coupon brut et coupon net d’impôt.",
        "Level 1.1 · Price" to "Niveau 1.1 · Prix",
        "Face Value (Par) vs. Market Price" to "Valeur nominale (pair) et prix de marché",
        "Face value, also called par value, is the number written on the bond's official record. It is the amount used to calculate coupon cash and the principal expected back at maturity. If you own RWF 1,000,000 face value with a 12% coupon, the gross annual coupon is RWF 120,000, even if you bought that position for less or more than RWF 1,000,000." to
            "Le nominal est la somme inscrite dans le registre officiel. Il sert au calcul des coupons et au remboursement prévu. Pour 1 000 000 RWF de nominal à 12 %, le coupon annuel brut vaut 120 000 RWF, même si l’achat coûte plus ou moins d’un million.",
        "Bond prices are commonly expressed as a percentage of par. When an RSE or broker quote is identified as a clean price, 100 means RWF 100 of principal costs RWF 100 before accrued interest and transaction charges. A clean price of 97 is a discount: RWF 1,000,000 face value has a clean market cost of RWF 970,000. A clean price of 107 is a premium: the same face value has a clean market cost of RWF 1,070,000. The coupon amount remains tied to RWF 1,000,000 face value, not to the market cash paid." to
            "Les prix sont généralement exprimés en pourcentage du pair. Une cotation hors coupon couru de 100 signifie que 100 RWF de capital coûtent 100 RWF avant intérêts courus et frais. À 97, un million de nominal coûte 970 000 RWF : c’est une décote. À 107, il coûte 1 070 000 RWF : c’est une surcote. Le coupon reste calculé sur le million de nominal.",
        "At maturity, the issuer pays face value, not whatever price you happened to pay another investor. Buy below 100 and you can receive more principal than your clean purchase price. Buy above 100 and part of your purchase price disappears when principal returns to 100. This movement back toward face value is called pull to par." to
            "À l’échéance, l’émetteur rembourse le nominal, pas votre prix d’achat. Acheter sous 100 permet de récupérer davantage de capital que le prix hors coupon couru. Acheter au-dessus de 100 fait disparaître la surcote lorsque le remboursement revient à 100. C’est la convergence vers le pair.",
        "Translate a quoted price into clean cash" to "Convertir le prix coté en montant hors coupon couru",
        "Clean consideration equals face value multiplied by quoted price divided by 100." to
            "Montant hors coupon couru = nominal × prix coté / 100.",
        "Cclean is the clean consideration, F is face value, and q is the quoted clean price." to
            "Cclean désigne le montant hors coupon couru, F le nominal et q le prix coté hors coupon couru.",
        "For RWF 1,000,000 face at 107, the clean consideration is RWF 1,070,000. That is not yet the final settlement amount: accrued interest and broker or market charges may still be added." to
            "Un million de nominal à 107 coûte 1 070 000 RWF hors coupon couru. Ce n’est pas encore le règlement final : les intérêts courus et les frais peuvent s’ajouter.",
        "Level 1.2 · Return" to "Niveau 1.2 · Rendement",
        "Coupon Rate vs. Yield to Maturity (YTM)" to "Taux du coupon et rendement actuariel à l’échéance (YTM)",
        "The coupon rate is the interest percentage printed on the bond. It determines coupon cash by multiplying that percentage by face value. With semiannual payments, a 13.5% bond with RWF 1,000,000 face value pays RWF 67,500 gross every six months. The rate does not adjust merely because the bond later trades above or below 100." to
            "Le taux du coupon est imprimé dans les conditions du titre. Appliqué au nominal, il détermine les intérêts. Avec des versements semestriels, un titre à 13,5 % et un million de nominal verse 67 500 RWF bruts tous les six mois. Ce taux ne change pas lorsque le prix passe au-dessus ou en dessous de 100.",
        "Yield to maturity is the fairer comparison number. It asks what annualized return the whole deal represents when you include today's price, every remaining coupon, and the principal paid at maturity. A high-coupon bond bought at an expensive premium can therefore have a lower YTM than a lower-coupon bond bought cheaply." to
            "Le rendement actuariel à l’échéance (YTM) permet une comparaison plus juste : il combine le prix actuel, tous les coupons restants et le remboursement final. Un titre au coupon élevé mais acheté avec une forte surcote peut avoir un YTM inférieur à celui d’un titre moins rémunérateur acheté moins cher.",
        "YTM in beginner language" to "Le YTM expliqué simplement",
        "YTM asks: “If I pay this price today, receive all remaining coupons, receive principal at maturity, and the issuer pays as promised, what single annualized rate makes those cash flows equivalent to my purchase price?” A lower purchase price usually raises YTM. A higher purchase price usually lowers YTM." to
            "Le YTM répond à cette question : si je paie ce prix aujourd’hui et reçois tous les coupons et le capital comme promis, quel taux annualisé unique rend ces flux équivalents au prix payé ? Un prix plus bas augmente généralement le YTM ; un prix plus haut le réduit.",
        "Quoted YTM is not a promise that the investor will realize exactly that annual compound return. It normally assumes the bond is held to maturity, every contractual payment occurs on time, and interim coupons can be reinvested at a rate consistent with the calculated yield. Selling early replaces the known maturity payment with an unknown sale price. Reinvesting coupons at lower rates reduces realized compound return even when the issuer pays every coupon exactly as scheduled." to
            "Le YTM affiché ne garantit pas ce rendement composé exact. Il suppose généralement une conservation jusqu’à l’échéance, des paiements ponctuels et un réinvestissement des coupons à un taux cohérent. Une vente anticipée remplace le remboursement connu par un prix de vente inconnu. Réinvestir à moindre taux réduit le rendement composé réalisé, même si tous les coupons sont payés.",
        "The comparison equation" to "L’équation de comparaison",
        "Dirty price equals the sum from t equals 1 to N of coupon at period t divided by one plus annual yield over two raised to period t, plus face value divided by one plus annual yield over two raised to N." to
            "Prix coupon couru inclus = somme, de t = 1 à N, des coupons Ct / (1 + y/2)^t, plus le nominal / (1 + y/2)^N.",
        "Pdirty is the dirty price, Ct is the coupon paid in period t, y is annual YTM, N is the number of semiannual periods remaining, and F is face value." to
            "Pdirty est le prix coupon couru inclus, Ct le coupon de la période t, y le YTM annuel, N le nombre de semestres restants et F le nominal.",
        "For a semiannual bond, the model solves for annualized yield y. A net-of-tax version reduces coupon cash flows by applicable withholding tax before solving. Principal repayment should not be casually reduced by coupon withholding tax because it is a return of principal rather than coupon interest." to
            "Pour une obligation semestrielle, le modèle résout le taux annualisé y. La version nette réduit les coupons de la retenue applicable avant le calcul. Le remboursement du capital ne doit pas être réduit arbitrairement de cette retenue : c’est une restitution du capital, pas un intérêt.",
        "Level 1.3 · Settlement" to "Niveau 1.3 · Règlement",
        "Accrued Interest and Clean vs. Dirty Price" to "Intérêts courus et prix hors coupon ou coupon couru inclus",
        "Accrued interest sounds technical, but the household version is simple. Imagine you move into a rented house on the 15th of the month. At month-end, the electricity bill covers all 30 days. The previous tenant used electricity for the first half of the month, so you should not keep the benefit of that whole bill calculation for yourself. You settle up for the days they were there." to
            "Imaginez emménager le 15 du mois : la facture d’électricité de fin de mois couvre aussi la consommation de l’ancien locataire. Il faut répartir les jours entre vous. Les intérêts courus suivent une logique comparable de répartition dans le temps.",
        "Bonds have the same idea. Coupon interest builds up day by day, but the cash is paid only on scheduled coupon dates. If you buy from a seller halfway through a six-month coupon period, the seller has already earned roughly half of that coupon period. You usually pay them that earned portion on settlement day. Later, when the full coupon arrives in your account, part of it is really reimbursing money you already advanced to the seller." to
            "Les intérêts obligataires s’accumulent chaque jour, mais ne sont payés qu’aux dates de coupon. Si vous achetez au milieu d’un semestre, le vendeur a déjà acquis environ la moitié des intérêts de cette période. Vous la lui payez généralement au règlement. Une partie du coupon intégral reçu ensuite rembourse donc ce que vous avez avancé au vendeur.",
        "The clean price is the simple market quote before that interest adjustment. The dirty price is the fuller settlement price after accrued interest is added. Your final cash debit can also include broker commission and other charges. So a clean quote of 101.50 is useful, but it is not automatically the exact amount leaving your bank account." to
            "Le prix hors coupon couru est la cotation avant cet ajustement. Le prix coupon couru inclus ajoute les intérêts courus. Votre débit total peut encore inclure la commission et d’autres frais. Une cotation de 101,50 ne donne donc pas automatiquement la somme exacte débitée.",
        "The exact accrued-interest calculation depends on the prospectus day-count convention, coupon-period dates, and settlement date. A simplified actual-days illustration helps explain the economics: assume RWF 1,000,000 face, a 12% annual coupon, a RWF 60,000 gross semiannual coupon, and 90 elapsed days in a 182-day coupon period. Approximate accrued interest is RWF 60,000 x 90 / 182, or RWF 29,670. If the clean price is 101.50, clean consideration is RWF 1,015,000 and approximate dirty consideration is RWF 1,044,670 before fees." to
            "Le calcul exact dépend de la convention de décompte des jours, des dates des coupons et du règlement. Exemple simplifié : un million de nominal à 12 % donne un coupon semestriel brut de 60 000 RWF. Après 90 jours sur une période de 182, les intérêts courus valent environ 60 000 × 90 / 182 = 29 670 RWF. À 101,50, le montant hors coupon est 1 015 000 RWF ; coupon couru inclus, environ 1 044 670 RWF avant frais.",
        "Why the next coupon is not free money" to "Pourquoi le prochain coupon n’est pas de l’argent gratuit",
        "If the buyer soon receives the full RWF 60,000 gross coupon, approximately RWF 29,670 of that economic value was already paid to the seller through accrued interest. Only the post-settlement portion belongs economically to the buyer's holding period. Treating the full next coupon as immediate profit would double count the pre-purchase accrual." to
            "Sur le prochain coupon brut de 60 000 RWF, environ 29 670 ont déjà été payés au vendeur sous forme d’intérêts courus. Seule la part postérieure au règlement correspond économiquement à votre détention. Traiter le coupon entier comme un bénéfice immédiat compterait deux fois la part antérieure à l’achat.",
        "If I buy a bond right before a coupon date and get the next interest check almost immediately, is that free money?" to
            "Acheter juste avant un coupon pour recevoir rapidement les intérêts, est-ce de l’argent gratuit ?",
        "No. The coupon may arrive soon, but the seller did not give away the interest they earned during the current six-month cycle. On settlement day, you normally compensate the seller for the days they already held the bond. When the full coupon later lands in your account, part of it is simply the system returning cash you advanced at purchase." to
            "Non. Le vendeur conserve la rémunération des jours pendant lesquels il détenait le titre. Vous la compensez normalement au règlement. Quand le coupon complet arrive ensuite sur votre compte, une partie restitue simplement cette avance.",
        "Semiannual coupon: RWF 60,000 Seller held roughly half the period Accrued interest paid to seller: about RWF 30,000 Next coupon received by you: RWF 60,000 gross" to
            "Coupon semestriel : 60 000 RWF ; détention du vendeur : environ un demi-semestre ; intérêts courus payés : environ 30 000 RWF ; prochain coupon reçu : 60 000 RWF bruts.",
        "The first coupon can feel exciting, but it is not pure profit if you paid accrued interest upfront." to
            "Le premier coupon peut sembler séduisant, mais il n’est pas entièrement un profit si vous avez avancé des intérêts courus.",
        "Level 1.4 · Tax" to "Niveau 1.4 · Fiscalité",
        "Rwandan Sovereign Withholding Tax Treatment" to
            "Retenue à la source sur les obligations souveraines rwandaises",
        "Tax is removed before coupon cash reaches your account. Rwanda's Law No. 027/2022 provides a reduced 5% withholding treatment for interest from Treasury bonds with a maturity of at least three years. That is why this planner normally shows 5% rather than the broader 15% withholding rate mentioned for other covered payments." to
            "L’impôt est prélevé avant le versement du coupon. La loi rwandaise n° 027/2022 prévoit une retenue réduite de 5 % sur les intérêts d’obligations du Trésor d’une durée d’au moins trois ans. Le simulateur utilise donc généralement 5 %, plutôt que les 15 % applicables à d’autres paiements concernés.",
        "For a qualifying Rwanda Treasury bond modeled at a 5% withholding rate, a 12% gross coupon becomes an 11.4% annual coupon cash rate after withholding: 12% x 95%. On RWF 1,000,000 face value, RWF 120,000 gross annual coupon becomes RWF 114,000 net, normally split according to the security's payment schedule. Tax reduces coupon cash; it does not change the bond's contractual coupon printed in the prospectus." to
            "Avec une retenue de 5 %, un coupon brut de 12 % donne un flux annuel net de 11,4 % : 12 % × 95 %. Pour un million de nominal, 120 000 RWF bruts deviennent 114 000 RWF nets, répartis selon le calendrier du titre. L’impôt réduit le flux perçu sans modifier le taux contractuel du prospectus.",
        "Do not guess the tax from the countdown shown in a market table. Confirm the bond's classification, current law, and the broker or paying agent's treatment. Personal residence, taxpayer status, and later legal changes can affect the answer." to
            "Ne déduisez pas l’impôt du seul temps restant affiché. Vérifiez la classification du titre, la loi en vigueur et le traitement du courtier ou de l’agent payeur. Résidence, statut fiscal et évolutions légales peuvent changer la réponse.",
        "Tax is an input, not a permanent law of nature" to "La fiscalité est une hypothèse, pas une règle immuable",
        "This page reflects official materials checked on June 7, 2026. Tax legislation and administrative interpretation can change. Before committing capital, verify the current RRA law, the prospectus, and the withholding shown by BK Capital or the paying agent. The application uses 5% for its Rwanda Treasury-bond projections, but a projection is not a tax ruling." to
            "Cette page reflète les documents officiels vérifiés le 7 juin 2026. La législation et son interprétation peuvent changer. Avant d’investir, vérifiez la loi RRA actuelle, le prospectus et la retenue indiquée par BK Capital ou l’agent payeur. Le taux de 5 % utilisé par l’app n’est pas une décision fiscale.",
        "How exactly does the 5% withholding tax incentive work in Rwanda?" to
            "Comment fonctionne précisément la retenue réduite de 5 % au Rwanda ?",
        "Rwanda's income-tax law provides a reduced 5% withholding treatment for interest from Treasury bonds with a maturity of at least three years. In everyday terms, the tax is taken out of the interest payment before the net coupon reaches you. The bond still has the same gross coupon rate; your cash account receives the amount after withholding." to
            "La loi rwandaise prévoit une retenue de 5 % sur les intérêts d’obligations du Trésor d’une durée d’au moins trois ans. Elle est déduite avant que le coupon net vous parvienne. Le coupon brut du titre reste identique ; votre compte reçoit le montant après retenue.",
        "Raw semiannual interest: RWF 60,000 Withholding tax at 5%: RWF 3,000 Net cash received: RWF 57,000" to
            "Intérêts semestriels bruts : 60 000 RWF ; retenue de 5 % : 3 000 RWF ; montant net reçu : 57 000 RWF.",
        "Always confirm the current tax treatment from the prospectus, RRA rules, and the broker confirmation, especially if your taxpayer status is unusual." to
            "Confirmez toujours le traitement actuel avec le prospectus, les règles RRA et la confirmation du courtier, surtout si votre situation fiscale est particulière.",
        "Level 2 · Avoid bad deals" to "Niveau 2 · Éviter les mauvais achats",
        "A large coupon can still produce a disappointing return." to
            "Un coupon élevé peut produire un rendement décevant.",
        "You now know that coupon rate and return are not the same number. This level combines price, time, tax, and maturity in worked examples. Read it slowly: each example begins with the attractive headline, identifies the hidden cost, and then explains how that cost changes the result." to
            "Coupon et rendement ne sont pas identiques. Ce niveau combine prix, temps, impôt et échéance dans des exemples détaillés. Chaque exemple commence par le chiffre séduisant, révèle le coût caché et explique son effet sur le résultat.",
        "Level 2.1 · Worked scenario" to "Niveau 2.1 · Cas pratique",
        "The Premium Price Trap: 13.5% Coupon at 107" to "Le piège de la surcote : coupon de 13,5 % au prix de 107",
        "Consider RWF 1,000,000 face value of a Treasury bond paying a 13.5% annual coupon in two semiannual installments. The annual gross coupon is RWF 135,000, and each gross payment is RWF 67,500. At 5% withholding, annual coupon cash falls to RWF 128,250 and each net semiannual payment is RWF 64,125. Those figures look attractive when viewed without the purchase price." to
            "Un million de nominal à 13,5 % verse 135 000 RWF bruts par an, soit 67 500 par semestre. Après une retenue de 5 %, il reste 128 250 par an, soit 64 125 par semestre. Ces chiffres semblent intéressants tant que l’on ignore le prix d’achat.",
        "Now assume the bond has approximately 3.2 years remaining and trades at a clean price of 107. The investor pays RWF 1,070,000 clean for RWF 1,000,000 face value, before accrued interest and fees. At maturity, the issuer repays RWF 1,000,000, not RWF 1,070,000. The RWF 70,000 premium is gradually consumed through pull to par and becomes an explicit capital loss at redemption. The high coupons must first compensate for that loss before they produce excess return." to
            "Supposons environ 3,2 ans restants et un prix hors coupon de 107. Vous payez 1 070 000 RWF pour un million de nominal, avant intérêts courus et frais. À l’échéance, vous recevez un million, pas 1 070 000. La surcote de 70 000 est absorbée par la convergence vers le pair et devient une perte en capital au remboursement. Les coupons doivent d’abord la compenser.",
        "Simplified comparison" to "Comparaison simplifiée",
        "13.5% bond" to "Obligation à 13,5 %",
        "11.5% bond" to "Obligation à 11,5 %",
        "Clean price" to "Prix hors coupon couru",
        "Remaining life" to "Durée résiduelle",
        "Approx. 3.2 years" to "Environ 3,2 ans",
        "Approx. gross YTM" to "YTM brut approximatif",
        "Approx. after-tax YTM" to "YTM net approximatif",
        "Principal at maturity" to "Capital à l’échéance",
        "RWF 1,000,000" to "1 000 000 RWF",
        "Under a simplified seven-period semiannual model, excluding accrued interest and fees, the premium bond's approximate gross YTM is 11.03% and its approximate after-tax yield is 10.39%. A par-priced 11.5% bond with the same simplified remaining term produces an 11.5% gross yield and approximately 10.93% after coupon withholding. The supposedly more generous 13.5% coupon therefore delivers the lower modeled return because the buyer overpays for the cash-flow stream and loses the premium at maturity." to
            "Dans un modèle simplifié de sept semestres, hors intérêts courus et frais, le titre avec surcote donne environ 11,03 % bruts et 10,39 % nets. Un titre à 11,5 % acheté au pair sur la même durée simplifiée donne 11,5 % bruts et environ 10,93 % nets. Le coupon de 13,5 %, apparemment plus généreux, produit donc un rendement inférieur à cause du prix excessif et de la perte de surcote.",
        "Critical analytical rule" to "Règle d’analyse essentielle",
        "Never rank a secondary-market bond by coupon rate before converting the quoted price and remaining cash-flow schedule into YTM." to
            "Ne classez jamais les obligations du marché secondaire par leur seul coupon avant de calculer le YTM avec le prix et les flux restants.",
        "The exact result changes with settlement date, coupon dates, accrued interest, fees, tax status, and day-count method. The example demonstrates the mechanism; it is not a quote for a particular security." to
            "Le résultat exact varie avec le règlement, les coupons, les intérêts courus, les frais, le statut fiscal et le décompte des jours. L’exemple illustre un mécanisme, pas une cotation de titre précis.",
        "Should I always buy the bond with the highest printed coupon rate?" to
            "Faut-il toujours acheter l’obligation au coupon affiché le plus élevé ?",
        "Absolutely not. The coupon is the attractive number printed on the bond, but the purchase price decides how expensive those coupons are for you. If a 13.5% bond trades at 107, one RWF 1,000,000 face-value position costs RWF 1,070,000 clean. At maturity, the issuer returns RWF 1,000,000, so the RWF 70,000 premium disappears through the pull back to par." to
            "Non. Le coupon est séduisant, mais le prix décide de son coût. À 107, un million de nominal à 13,5 % coûte 1 070 000 RWF hors coupon couru. L’émetteur ne rembourse qu’un million : la surcote de 70 000 disparaît avec le retour au pair.",
        "The premium trap" to "Le piège de la surcote",
        "Clean purchase price: RWF 1,070,000 Principal returned at maturity: RWF 1,000,000 Premium lost at maturity: RWF 70,000" to
            "Prix hors coupon couru : 1 070 000 RWF ; remboursement final : 1 000 000 RWF ; surcote perdue : 70 000 RWF.",
        "Compare listings by Yield to Maturity, not coupon alone. YTM combines the price you pay, every remaining coupon, and the principal returned at maturity." to
            "Comparez par le rendement actuariel à l’échéance, pas par le seul coupon. Le YTM combine prix payé, coupons restants et remboursement final.",
        "Level 2.2 · Time risk" to "Niveau 2.2 · Risque temporel",
        "Reinvestment Risk and Short Remaining Duration" to "Risque de réinvestissement et durée résiduelle courte",
        "A bond can offer an excellent current YTM and still be a poor fit for a long compounding objective. A security with only 3.2 years remaining returns principal relatively soon. The investor then has to find a new home for that principal. If market yields have fallen, the attractive rate cannot be extended merely because the original bond once paid 13%. This uncertainty is reinvestment risk." to
            "Un excellent YTM actuel peut mal convenir à un objectif de capitalisation à long terme. Un titre ayant 3,2 ans à courir rend bientôt son capital : il faut alors le replacer. Si les taux ont baissé, l’ancien coupon de 13 % ne peut pas être prolongé. C’est le risque de réinvestissement.",
        "Assume RWF 10,000,000 face value of a par-priced 13% bond with 3.2 years remaining. At 5% coupon withholding, its annual net coupon rate is 12.35%, producing RWF 1,235,000 of net coupon cash per full year while it remains outstanding. Compare it with a par-priced 11.8% bond that can maintain a 15-year exposure. The longer bond's annual net coupon rate is 11.21%, producing RWF 1,121,000. The short bond initially pays RWF 114,000 more per year, but its rate disappears when principal returns." to
            "Dix millions de nominal au pair à 13 %, sur 3,2 ans restants, donnent un coupon net annuel de 12,35 % après retenue de 5 %, soit 1 235 000 RWF. Un titre à 11,8 % sur 15 ans donne 11,21 % nets, soit 1 121 000 RWF. Le premier paie 114 000 RWF de plus par an au départ, mais son taux cesse lors du remboursement.",
        "Suppose, purely as a stress scenario, that reinvestment opportunities after year 3.2 offer only 8% gross, or 7.6% after the same assumed withholding. A rough time-weighted rate over a 15-year objective becomes approximately 8.61% for the strategy that earns 12.35% for 3.2 years and 7.6% for the remaining 11.8 years. The 15-year 11.8% bond preserves an 11.21% net coupon rate over the assumed horizon. This simple comparison omits changing prices and detailed coupon reinvestment, but it shows why a temporarily higher rate can lose to a durable rate lock." to
            "Si le principal remboursé ne peut ensuite être replacé qu’à 8 % bruts, le coupon net tombe à 7,6 % pour les 11,8 années restantes de l’horizon de 15 ans. Le titre long à 11,8 % conserve 11,21 % nets sur l’horizon supposé. Cette comparaison simple omet les variations de prix et le réinvestissement détaillé, mais montre qu’un taux élevé temporaire peut être moins avantageux qu’un taux fixé durablement.",
        "Duration is not automatically good or bad" to "La durée n’est ni bonne ni mauvaise en soi",
        "Long maturity protects the investor from having to replace principal quickly when rates fall, but it also creates greater price sensitivity when rates rise. The appropriate choice depends on the date the money will be needed, tolerance for market-value fluctuations, and whether the investor can genuinely hold to maturity. Long-term compounding favors runway; near-term spending favors matching maturity to the liability." to
            "Une échéance lointaine évite de replacer rapidement le capital lorsque les taux baissent, mais accroît la sensibilité du prix lorsque les taux montent. Le choix dépend de la date du besoin d’argent, de la tolérance aux fluctuations et de la capacité à conserver le titre jusqu’au terme. La capitalisation à long terme privilégie la durée ; les dépenses proches exigent une échéance adaptée.",
        "What is reinvestment risk, and how can it ruin long-term compounding?" to
            "Qu’est-ce que le risque de réinvestissement et comment peut-il compromettre la capitalisation ?",
        "Imagine finding a wonderful 13% bond that matures in only two years. You enjoy that rate for 24 months, and then the Government returns your principal. Now you must find a new place for the money. If market rates have fallen to 8%, the high-rate part of your plan is over." to
            "Vous trouvez un titre à 13 % qui arrive à échéance dans deux ans. Vous profitez du taux 24 mois, puis l’État vous rend le capital. Il faut le replacer. Si le marché est tombé à 8 %, la période à taux élevé est terminée.",
        "A slightly lower 11.8% bond with 15 or 20 years remaining may be more useful for a long-term income plan because the rate stays attached to the principal for much longer. That does not make long bonds universally better: their market prices can move more, and they are unsuitable if you need the money soon." to
            "Un titre à 11,8 % avec 15 ou 20 ans restants peut mieux servir un revenu à long terme, car le taux accompagne le capital plus longtemps. Les titres longs ne sont pas toujours préférables : leurs cours varient davantage et ils conviennent mal à un besoin proche de liquidités.",
        "The hidden question" to "La question cachée",
        "Do not ask only, “What rate do I get today?” Also ask, “How soon will I be forced to find another investment?”" to
            "Demandez aussi : « Dans combien de temps serai-je obligé de trouver un autre placement ? » et pas seulement « Quel taux aujourd’hui ? »",
        "Starting with RWF 1,000,000 in a 12% Treasury bond, how long should it take to reach RWF 2,000,000 if I reinvest every net coupon? Please include the 5% tax, semiannual payments, the RWF 100,000 purchase unit, idle coupon cash, optional personal top-ups, and coupons pooled from other bonds." to
            "Avec un million de RWF à 12 %, combien de temps pour atteindre deux millions en réinvestissant les coupons nets, avec 5 % d’impôt, des paiements semestriels, des tranches de 100 000, des liquidités en attente, des apports personnels et des coupons d’autres titres ?",
        "This is the clearer version of the question because it separates four things that are easy to mix together: the printed 12% coupon, the 5% tax on coupon cash, the fact that coupons arrive only twice per year, and the rule that new bond purchases must be made in RWF 100,000 face-value chunks." to
            "Cette formulation distingue quatre éléments souvent confondus : le coupon affiché de 12 %, les 5 % d’impôt, les deux dates de paiement par an et l’obligation d’acheter de nouvelles tranches de 100 000 RWF de nominal.",
        "After 5% withholding, the net annual coupon rate is 11.4%. With two payments per year, each six-month payment is 5.7% of the bond face value. Your first RWF 1,000,000 position therefore pays RWF 57,000 net every six months." to
            "Après retenue, le coupon annuel net est de 11,4 %. Chaque semestre verse 5,7 % du nominal. Votre premier million produit donc 57 000 RWF nets tous les six mois.",
        "Paper theory: fractional semiannual reinvestment" to "Théorie : réinvestissement semestriel fractionné",
        "The net six-month rate is 12 percent multiplied by one minus 5 percent tax, divided by 2, which equals 5.7 percent. To double, 2 equals 1.057 raised to n, so n equals the natural logarithm of 2 divided by the natural logarithm of 1.057, approximately 12.5 periods." to
            "Le taux net semestriel vaut 12 % × (1 − 5 %) / 2 = 5,7 %. Pour doubler, 2 = 1,057^n ; donc n = ln(2) / ln(1,057), soit environ 12,5 périodes.",
        "n counts six-month coupon periods, not calendar years." to "n compte des semestres de coupon, pas des années.",
        "But cash is paid only on coupon dates" to "Mais les liquidités arrivent uniquement aux dates de coupon",
        "After 12 payments: about RWF 1,944,912" to "Après 12 versements : environ 1 944 912 RWF",
        "After 13 payments: about RWF 2,055,771" to "Après 13 versements : environ 2 055 771 RWF",
        "The equation's decimal answer is approximately 6.25 years, but you cannot reinvest half of a coupon period before the coupon is paid. On an actual semiannual payment calendar, perfect fractional reinvestment first passes RWF 2,000,000 at payment 13, around 6.5 years." to
            "L’équation donne environ 6,25 ans, mais on ne peut réinvestir la moitié d’une période avant son paiement. Sur un vrai calendrier semestriel, le réinvestissement fractionné parfait dépasse deux millions au 13e versement, vers 6,5 ans.",
        "Now apply the RWF 100,000 purchase rule. At month six, the RWF 57,000 coupon waits as cash. At month twelve, another RWF 57,000 raises cash to RWF 114,000, allowing one RWF 100,000 bond purchase and leaving RWF 14,000 idle. The same process repeats, but the coupon grows as more RWF 100,000 blocks are added." to
            "Appliquons les tranches de 100 000. Au sixième mois, 57 000 RWF attendent en espèces. Au douzième, le second coupon porte la trésorerie à 114 000 : on achète une tranche et conserve 14 000. Le cycle se répète, avec un coupon croissant à mesure que les tranches s’ajoutent.",
        "Simplified RWF 100,000-lot result" to "Résultat simplifié par tranches de 100 000 RWF",
        "Month 12: RWF 1,100,000 bonds + RWF 14,000 cash" to
            "Mois 12 : 1 100 000 RWF d’obligations + 14 000 RWF en espèces",
        "Month 36: RWF 1,300,000 bonds + RWF 81,900 cash" to
            "Mois 36 : 1 300 000 RWF d’obligations + 81 900 RWF en espèces",
        "Month 60: RWF 1,700,000 bonds + RWF 12,500 cash" to
            "Mois 60 : 1 700 000 RWF d’obligations + 12 500 RWF en espèces",
        "Month 72: RWF 1,900,000 bonds + RWF 12,000 cash" to
            "Mois 72 : 1 900 000 RWF d’obligations + 12 000 RWF en espèces",
        "Month 78: RWF 2,000,000 bonds + RWF 20,300 cash" to
            "Mois 78 : 2 000 000 RWF d’obligations + 20 300 RWF en espèces",
        "Under these simplified assumptions, the unassisted portfolio also reaches RWF 2,000,000 of bond face value at month 78, which is 6.5 years. Cash drag is still real: perfect fractional reinvestment would be worth about RWF 2,055,771 at that point, while the chunked strategy is about RWF 2,020,300. The minimum-unit rule costs roughly RWF 35,471 of modeled value by that date, but it does not push this particular first doubling into year seven." to
            "Sans apport, ce modèle simplifié atteint aussi deux millions de nominal au mois 78, soit 6,5 ans. Le coût de l’attente existe : le réinvestissement fractionné parfait vaudrait environ 2 055 771 RWF contre 2 020 300 par tranches, soit environ 35 471 de différence. Dans cet exemple précis, le minimum d’achat ne reporte toutefois pas le doublement à la septième année.",
        "Be careful when adding personal top-ups" to "Attention aux apports personnels",
        "Adding your own cash to complete each RWF 100,000 block is a useful strategy because it keeps coupons invested. It can make the account balance reach RWF 2,000,000 earlier. However, part of that second million came from your new contributions. That is not the same as the original RWF 1,000,000 doubling from investment returns alone." to
            "Compléter chaque tranche avec votre argent permet de maintenir les coupons investis et peut faire atteindre deux millions plus tôt. Mais une partie du deuxième million vient de ces nouveaux versements. Ce n’est pas le doublement du million initial par les seuls rendements.",
        "Pooling coupons from several bonds, using income from other investments, or staggering coupon dates can improve the percentage of cash that stays invested and reduce the average waiting time. As the portfolio becomes larger, a leftover below RWF 100,000 becomes a smaller percentage of total wealth, so performance moves closer to the theoretical line. A practical planning estimate is therefore approximately 6.5 years without extra contributions, assuming 12% gross coupon, 5% withholding, stable reinvestment at similar rates, immediate RWF 100,000 purchases when cash permits, and no fees or price premiums." to
            "Regrouper les coupons de plusieurs titres, d’autres revenus ou des dates échelonnées limite les liquidités en attente. Avec un portefeuille plus grand, un reliquat inférieur à 100 000 pèse moins et le résultat se rapproche de la théorie. Une estimation pratique reste environ 6,5 ans sans apport, avec 12 % bruts, 5 % de retenue, des taux similaires au réinvestissement, des achats immédiats de 100 000 dès que possible, sans frais ni surcote.",
        "Level 2.3 · Suitability" to "Niveau 2.3 · Adéquation",
        "A Yield Can Be Correct and the Purchase Can Still Be Wrong" to
            "Un rendement correct ne rend pas forcément l’achat approprié",
        "YTM is a return calculation, not a complete suitability test. A high YTM may be compensation for poor liquidity, a stale quote, unusual settlement terms, credit uncertainty outside sovereign debt, or a maturity date that conflicts with the investor's cash needs. A screen that ranks yield correctly can still encourage a bad decision if the investor ignores the conditions under which that yield is realizable." to
            "Le YTM calcule un rendement, pas l’adéquation complète du placement. Un taux élevé peut compenser une faible liquidité, un cours ancien, un règlement inhabituel, un risque de crédit hors dette souveraine ou une échéance incompatible avec vos besoins. Un classement correct des taux peut conduire à une mauvaise décision si les conditions de réalisation sont ignorées.",
        "A displayed closing price may represent a small historical trade rather than a currently executable offer. An investor should distinguish the last traded price, the broker's current ask, and the final all-in settlement amount. A model using 97.00 can overstate return if the available seller requires 100.50, or if accrued interest and fees are omitted. Likewise, a published RSE YTM can become stale when no new trade resets the market price." to
            "Le cours de clôture peut correspondre à une petite transaction ancienne, pas à une offre exécutable aujourd’hui. Distinguez dernier cours, prix vendeur actuel du courtier et règlement total. Un modèle à 97 surestime le rendement si le vendeur demande 100,50 ou si intérêts courus et frais manquent. Le YTM publié peut aussi vieillir sans nouvelle transaction.",
        "The final discipline is matching the bond to your real-life need for cash. Money reserved for school fees in four years should not be placed reflexively into a 20-year bond merely because its strategy score is higher. Selling before maturity exposes the investor to the market price then available. Government payment reliability reduces credit risk, but it does not eliminate interest-rate risk, inflation risk, liquidity risk, execution risk, or the personal risk of needing cash at an inconvenient time." to
            "Adaptez l’échéance à vos besoins réels : des frais scolaires dans quatre ans ne justifient pas automatiquement un titre à 20 ans mieux classé. Une vente anticipée dépend du prix disponible alors. La fiabilité des paiements publics réduit le risque de crédit sans éliminer les risques de taux, d’inflation, de liquidité, d’exécution et de besoin d’argent au mauvais moment.",
        "Level 3 · Execute the deal" to "Niveau 3 · Passer un ordre",
        "Move from understanding a bond to placing an order." to "Passer de la compréhension à l’achat.",
        "You do not need to operate the market's professional systems yourself. Your job is to identify the bond, decide the face-value amount you want, understand the likely price and risks, and give clear instructions to a licensed intermediary. The broker or authorized bank channel handles the market and CSD workflow on your behalf." to
            "Vous n’avez pas à manipuler vous-même les systèmes professionnels. Identifiez le titre, choisissez le nominal, comprenez prix et risques, puis donnez des instructions claires à un intermédiaire agréé. Le courtier ou la banque autorisée gère le marché et le CSD pour vous.",
        "Level 3.1 · Your buying path" to "Niveau 3.1 · Parcours d’achat",
        "From an RSE Listing to a Confirmed Purchase" to "D’une cotation RSE à un achat confirmé",
        "Start by opening or confirming your investment and CSD account details with a licensed intermediary. CMA's public licensee list includes securities brokers and investment banks such as BK Capital. BNR auction notices explain that authorized bank treasurers and brokers use the CSD platform to submit bids for their clients." to
            "Ouvrez ou vérifiez votre compte d’investissement et CSD auprès d’un intermédiaire agréé. La liste publique CMA comprend des courtiers et banques d’investissement tels que BK Capital. Les avis BNR précisent que les trésoriers bancaires autorisés et courtiers transmettent les offres de leurs clients via le CSD.",
        "For a primary auction or reopening, ask for the official notice and prospectus. Decide how much face value you want, whether your instruction is competitive or non-competitive where applicable, and the deadline for making funds available. For a secondary-market purchase, ask for a current executable offer, the face value available, accrued interest, fees, settlement date, and total cash required." to
            "Pour une adjudication ou réouverture, demandez l’avis officiel et le prospectus. Choisissez le nominal, le type d’offre compétitive ou non selon le cas, et vérifiez la date de disponibilité des fonds. Sur le marché secondaire, demandez une offre exécutable, le nominal disponible, les intérêts courus, les frais, la date de règlement et le total requis.",
        "Do not fund a trade from a website screenshot alone. The RSE closing price is useful market information, but the broker must confirm whether a seller is currently available and the final all-in settlement amount. Keep the order email, prospectus, contract note, payment proof, and CSD record together." to
            "Ne financez pas un achat sur la seule base d’une capture de site. Le cours RSE est indicatif ; le courtier doit confirmer vendeur disponible et règlement total. Conservez ensemble ordre par e-mail, prospectus, avis d’opéré, preuve de paiement et enregistrement CSD.",
        "Can I buy these bonds myself electronically, or do I need an intermediary?" to
            "Puis-je acheter électroniquement moi-même ou faut-il un intermédiaire ?",
        "As an individual, you normally give the order through an authorized market intermediary or bank channel rather than logging directly into the professional CSD bidding interface. BNR auction notices state that authorized commercial-bank treasurers and brokers submit CSD bids for their clients." to
            "Un particulier passe généralement par un intermédiaire agréé ou une banque autorisée plutôt que par l’interface professionnelle CSD. Les avis BNR précisent que les trésoriers bancaires autorisés et courtiers soumettent les offres CSD de leurs clients.",
        "BK Capital appears on CMA's licensee list as an investment bank. Other licensed intermediaries also exist, so verify the current CMA licensee list before sending money or identity documents. The intermediary can help open or reference your CSD account, clarify the order type, confirm settlement funding, and provide the trade confirmation." to
            "BK Capital figure comme banque d’investissement sur la liste CMA. D’autres intermédiaires existent : vérifiez la liste actuelle avant d’envoyer argent ou pièces d’identité. L’intermédiaire vous aide pour le compte CSD, le type d’ordre, les fonds et la confirmation.",
        "Protect the order" to "Protéger l’ordre",
        "Use verified contact details from the institution or CMA licensee list. Do not send funds to an account supplied only through an unverified message." to
            "Utilisez les coordonnées vérifiées de l’institution ou de la liste CMA. N’envoyez pas de fonds sur un compte communiqué uniquement par un message non vérifié.",
        "What is the simplest way to start a trade by email with BK Capital?" to
            "Comment commencer simplement un achat par e-mail auprès de BK Capital ?",
        "Send a clear instruction that identifies you, your CSD account, the exact security, the order type, and the desired face value. Ask the trading desk to confirm the price or auction terms, fees, accrued interest, settlement amount, deadline, funding method, and documents before execution." to
            "Indiquez votre identité, compte CSD, titre exact, type d’ordre et nominal souhaité. Demandez confirmation du prix ou des conditions d’enchères, des frais, des intérêts courus, du règlement, du délai, du financement et des documents avant exécution.",
        "Sample order email" to "Exemple d’e-mail d’ordre",
        "Copy email" to "Copier l’e-mail",
        "Subject: Fixed Income Order - Primary Auction [or Secondary Market] Dear BK Capital Trading Desk, Please execute the following fixed-income order on my behalf: Investor Name: Oreste MUHIRWA GABO CSD Account Number: [Your CSD Account ID] Bond Security Ticker: FXD 1/2026/10YRS Order Type: Primary Re-opening Auction (Non-Competitive Bid) Face Value Target Amount: RWF 2,000,000 Please confirm the required settlement amount, funding instructions, fees, documents, order deadline, and whether any additional authorization is required before execution. Best regards, Oreste MUHIRWA GABO" to
            "Objet : Ordre obligataire — Adjudication primaire [ou marché secondaire] Bonjour à l’équipe de négociation BK Capital, veuillez exécuter l’ordre suivant pour mon compte : Investisseur : Oreste MUHIRWA GABO ; compte CSD : [Votre identifiant CSD] ; titre : FXD 1/2026/10YRS ; type : réouverture primaire, offre non compétitive ; nominal souhaité : 2 000 000 RWF. Merci de confirmer le règlement requis, les instructions de financement, frais, documents, délai et autorisations supplémentaires avant exécution. Cordialement, Oreste MUHIRWA GABO",
        "This is a communication template, not proof that an order has been accepted. Replace every placeholder, verify the ticker against the current official notice, and wait for BK Capital to confirm the instructions and settlement amount." to
            "Ce modèle n’est pas une preuve d’acceptation de l’ordre. Remplacez chaque champ, vérifiez le symbole avec l’avis officiel actuel et attendez la confirmation des instructions et du règlement par BK Capital.",
        "Level 3.2 · Secondary market" to "Niveau 3.2 · Marché secondaire",
        "Spotting Discount Sovereigns Below Par" to "Repérer les obligations souveraines sous le pair",
        "Start with the RSE Fixed Income Board to identify the bond code, issue date, maturity date, coupon rate, and published YTM. Then cross-check the RSE Bond Market page for a recent closing price, trade volume, and value. A Treasury bond below 100 deserves investigation because the investor receives the contractual coupons and, if held to maturity and paid as agreed, receives 100 of principal for less than 100 of clean purchase price." to
            "Identifiez code, émission, échéance, coupon et YTM sur le tableau obligataire RSE. Vérifiez ensuite cours récent, volume et valeur sur la page du marché obligataire. Un prix sous 100 mérite examen : l’investisseur reçoit les coupons contractuels et, si tout est payé comme prévu à l’échéance, 100 de capital pour moins de 100 de prix hors coupon couru.",
        "Consider a 15-year remaining bond with an 11.5% coupon trading at 97. For RWF 1,000,000 face value, clean consideration is RWF 970,000. The annual gross coupon remains RWF 115,000, or RWF 109,250 after an assumed 5% withholding rate. At maturity, the investor receives RWF 1,000,000, adding RWF 30,000 of pull-to-par value relative to the clean purchase price. In a simplified semiannual model, gross YTM rises to approximately 11.93% and after-tax YTM to approximately 11.35%, both above the nominal coupon comparison implied by price 100." to
            "Un titre ayant 15 ans restants, coupon de 11,5 %, coté à 97 coûte 970 000 RWF hors coupon pour un million de nominal. Le coupon reste 115 000 RWF bruts par an, soit 109 250 après retenue supposée de 5 %. Le remboursement d’un million ajoute 30 000 RWF par rapport au prix hors coupon. Dans un modèle semestriel simplifié, le YTM atteint environ 11,93 % bruts et 11,35 % nets, au-dessus du rendement au pair.",
        "The discount is not automatically a bargain. It may reflect higher market yields, a seller's liquidity need, weak trading depth, or a quote that is no longer executable. Before treating the discount as opportunity, request a live bid or offer from BK Capital, confirm face value available, settlement date, accrued interest, commission, and any custody charges. Re-run YTM using the all-in dirty cash amount rather than the website closing price alone." to
            "Une décote n’est pas automatiquement une affaire. Elle peut traduire des rendements de marché plus élevés, le besoin de liquidités d’un vendeur, un marché étroit ou un cours inexécutable. Demandez à BK Capital une offre actuelle et confirmez nominal, règlement, intérêts courus, commission et frais de garde. Recalculez le YTM sur le débit total coupon couru inclus.",
        "Discount return has two engines" to "Les deux moteurs du rendement avec décote",
        "Hold-to-maturity return equals the sum of net coupons plus face value minus clean purchase price, minus costs." to
            "Le retour jusqu’à l’échéance comprend coupons nets + nominal − prix hors coupon couru − frais.",
        "The pull-to-par term is positive when the clean purchase price is below face value." to
            "La convergence vers le pair est positive si le prix hors coupon couru est inférieur au nominal.",
        "A discount increases yield because coupon cash is earned on face value while less clean capital is paid, and because par redemption exceeds the clean purchase price. Both effects must still be placed on the correct dates to calculate YTM." to
            "La décote accroît le rendement car les coupons sont calculés sur le nominal malgré un capital payé moindre, et le remboursement dépasse le prix hors coupon. Les deux effets doivent être datés correctement pour calculer le YTM.",
        "Level 3.3 · Primary market" to "Niveau 3.3 · Marché primaire",
        "How Re-opened BNR Issues Work" to "Comprendre les réouvertures BNR",
        "A reopening allows the Government of Rwanda, through the National Bank of Rwanda, to issue an additional amount of an existing Treasury-bond series instead of creating an entirely new bond. The reopened tranche normally keeps the existing series' coupon rate and final maturity date. Because time has passed since the original issue and market yields may have changed, investors compete through the auction price or yield rather than receiving a newly reset coupon." to
            "Une réouverture permet à l’État rwandais, via la BNR, d’émettre davantage d’une série existante plutôt qu’un nouveau titre. La tranche conserve normalement le coupon et l’échéance de la série. Le temps ayant passé et les taux ayant pu évoluer, les investisseurs enchérissent sur le prix ou le rendement plutôt que sur un coupon réinitialisé.",
        "Imagine a 20-year FXD series originally issued with a 13.15% coupon. If BNR reopens it later, the additional bonds may have roughly 19 years remaining but still pay the original 13.15% coupon and mature on the original date. If prevailing required yield is below 13.15%, successful pricing may be above par. If required yield is above the coupon, pricing may be below par. The coupon headline therefore does not reveal the auction return; the accepted dirty price and resulting yield do." to
            "Une série FXD émise sur 20 ans à 13,15 %, réouverte plus tard, peut n’avoir plus qu’environ 19 ans restants tout en conservant 13,15 % et l’échéance d’origine. Si le rendement exigé est inférieur au coupon, le prix peut dépasser le pair ; dans le cas contraire, il peut être inférieur. Le coupon seul ne révèle donc pas le rendement : il faut le prix accepté coupon couru inclus.",
        "Reopenings can make an existing bond series larger and easier to trade. They also let an investor buy long-dated cash flows without waiting for a brand-new maturity. Through a broker such as BK Capital, the investor should obtain the official reopening prospectus, auction timetable, bond code and ISIN, coupon dates, remaining tenor, minimum denomination, bidding instructions, settlement amount, and published auction result. The investor should verify that the new allocation is truly the same bond series rather than assuming it solely from a similar name." to
            "Les réouvertures augmentent la taille et potentiellement la négociabilité d’une série. Elles donnent accès à des flux longs sans attendre une émission neuve. Demandez au courtier prospectus officiel, calendrier, code et ISIN, coupons, durée restante, minimum, instructions, règlement et résultat publié. Vérifiez qu’il s’agit bien de la même série, sans vous fier à un nom similaire.",
        "Reopening decision" to "Décider d’une réouverture",
        "Focus on the auction yield and total settlement cash. A reopening with a 13.15% coupon can be less attractive than a new 12% bond if competitive demand pushes its price high enough. Conversely, a reopened high-coupon series offered at a reasonable price can provide a strong long-duration yield and a larger, potentially more actively traded issue." to
            "Regardez le rendement d’adjudication et le règlement total. Un coupon de 13,15 % peut être moins intéressant qu’un nouveau titre à 12 % si la demande pousse trop haut le prix. À prix raisonnable, une série réouverte à coupon élevé peut au contraire offrir un bon rendement long et une émission plus importante et plus négociée.",
        "Level 3.4 · Full analysis" to "Niveau 3.4 · Analyse complète",
        "A Full RSE-to-Broker Evaluation Process" to "Une évaluation complète de la RSE au courtier",
        "01Establish the exact security identity.Record the full bond name, ISIN or security code, original issue date, final maturity date, coupon rate, coupon frequency, and whether the row is an original issue or reopening. Similar FXD labels are not interchangeable, and two rows with similar coupons can have materially different remaining lives." to
            "01 Identifier précisément le titre. Notez nom complet, ISIN ou code, émission initiale, échéance finale, coupon, fréquence et émission originale ou réouverture. Les symboles FXD similaires ne sont pas interchangeables ; des coupons proches peuvent masquer des durées très différentes.",
        "02Separate live execution data from reference data.Treat the Fixed Income Board coupon and published YTM as reference fields. Look for a recent closing price and trading activity on the Bond Market page, then ask the broker for an executable quote. Record the observation time because a price without a timestamp can mislead." to
            "02 Distinguer exécution actuelle et références. Coupon et YTM du tableau obligataire sont des données de référence. Cherchez un cours et une activité récents sur le marché, puis demandez une cotation exécutable au courtier. Notez l’heure d’observation : un prix sans date peut tromper.",
        "03Build the remaining cash-flow calendar.List every future coupon date and the maturity principal. Do not assume all Rwanda Treasury bonds pay in January and July; each issuance follows its own schedule. Determine whether settlement occurs before or after the record-date conventions used by the paying system." to
            "03 Établir les flux restants. Listez tous les coupons futurs et le remboursement. Ne supposez pas des paiements en janvier et juillet pour tous les titres : chaque émission a son calendrier. Vérifiez la position du règlement par rapport aux dates d’enregistrement utilisées par le système payeur.",
        "04Calculate clean, accrued, dirty, and all-in cost.Convert quoted price into clean consideration, add accrued interest, then add broker commission and other confirmed charges. The all-in debit is the correct initial cash outflow for investor return calculations." to
            "04 Calculer prix hors coupon, intérêts courus, coupon couru inclus et total. Convertissez la cotation en montant, ajoutez intérêts courus, commission et frais confirmés. Le débit total constitue le flux initial correct pour le rendement de l’investisseur.",
        "05Solve gross and after-tax YTM.Use the actual settlement date and remaining payments. Solve once with contractual gross coupons and once with coupons reduced by the applicable withholding assumption. If no recent price exists, label any published-YTM tax adjustment as an approximation rather than a fully repriced result." to
            "05 Calculer le YTM brut et net. Utilisez règlement et paiements restants réels. Résolvez une fois avec les coupons bruts, puis avec les coupons diminués de la retenue. Sans prix récent, signalez qu’un ajustement fiscal du YTM publié est une approximation.",
        "06Measure runway and reinvestment exposure.Compare remaining maturity with the investor's objective. A high yield with three years left may be useful for a three-year liability but weak for a 20-year income plan. A long bond locks the rate longer but carries greater price volatility if sold before maturity." to
            "06 Mesurer durée et réinvestissement. Comparez durée restante et objectif. Un taux élevé sur trois ans peut convenir à une dépense dans trois ans, mais mal à un revenu sur 20 ans. Un titre long fixe le taux plus longtemps avec davantage de volatilité en cas de vente anticipée.",
        "07Stress the decision rather than admiring one number.Recalculate at a higher purchase price, lower reinvestment rate, earlier forced-sale date, and delayed execution. Ask how much of the expected return comes from coupons, discount accretion, or an assumption that cannot be guaranteed." to
            "07 Tester la robustesse. Recalculez avec prix plus élevé, réinvestissement moindre, vente anticipée et exécution retardée. Distinguez la part du rendement venant des coupons, de la convergence vers le pair et d’hypothèses non garanties.",
        "08Preserve the evidence after purchase.Store the broker confirmation, prospectus, settlement amount, accrued interest, fees, tax withheld, coupon dates, and maturity date in the private portfolio. Tracking actual cash flows against the original expected schedule turns a theoretical yield into an auditable investment record." to
            "08 Conserver les preuves après achat. Archivez confirmation, prospectus, règlement, intérêts courus, frais, retenue, coupons et échéance dans le portefeuille privé. Comparer les flux réels au calendrier initial transforme un rendement théorique en suivi vérifiable.",
        "Evidence of potential relative value" to "Indices d’une valeur relative intéressante",
        "A recent executable price below par, an after-tax YTM that remains strong after all costs, a long remaining runway, adequate issue size, confirmed coupon dates, and a maturity aligned with the investor's plan together form a stronger case than any single high coupon." to
            "Un prix actuel exécutable sous le pair, un YTM net solide après tous frais, une longue durée restante, une émission suffisante, des coupons confirmés et une échéance adaptée constituent un argument plus fort qu’un seul coupon élevé.",
        "Evidence that the apparent bargain may be false" to "Indices d’une fausse bonne affaire",
        "A stale closing price, no available seller, large accrued interest, an expensive premium, short remaining life, conflicting security identifiers, uncertain payment dates, or a maturity that forces an early sale can erase the screen's apparent advantage." to
            "Cours ancien, vendeur absent, intérêts courus élevés, surcote coûteuse, durée courte, identifiants contradictoires, paiements incertains ou échéance imposant une vente anticipée peuvent effacer l’avantage apparent.",
        "Primary references" to "Références officielles",
        "Verify the instrument before funding the trade." to "Vérifiez le titre avant de financer l’achat.",
        "Market pages can change, and a broker quote can differ from the last published trade. Use these official sources to validate the live market row, issuance documents, auction result, and current tax law. For a real purchase, the prospectus and broker confirmation control the transaction details, not an educational example on this page." to
            "Les pages de marché évoluent et le prix du courtier peut différer du dernier échange publié. Vérifiez cotation, documents d’émission, résultat d’enchères et fiscalité via les sources officielles. Pour un achat réel, le prospectus et la confirmation du courtier font foi, pas un exemple pédagogique.",
        "RSE Fixed Income BoardBond codes, maturity dates, coupon rates, and published YTM." to
            "Tableau obligataire RSE · Codes, échéances, coupons et YTM publiés.",
        "RSE Bond MarketRecent closing prices, trading volume, and market value." to
            "Marché obligataire RSE · Cours récents, volumes et valeur de marché.",
        "BNR Money Market InstrumentsProspectuses, reopening notices, calendars, and auction results." to
            "Instruments du marché monétaire BNR · Prospectus, réouvertures, calendriers et résultats.",
        "RRA Income Tax LawsThe 2022 income-tax law and its 2023 and 2025 amendments." to
            "Lois d’impôt sur le revenu RRA · Loi de 2022 et modifications de 2023 et 2025.",
        "Put the mechanics to work" to "Mettre ces notions en pratique",
        "Compare the lesson with live RSE listings, then model the cash flows." to
            "Comparez la leçon aux cotations RSE, puis modélisez les flux.",
        "The market table calculates an after-tax yield estimate, remaining maturity, price score, data confidence, and long-term strategy score. The simulator then shows how repeated purchases and coupon reinvestment may develop over time. Neither replaces a current executable quote or the official prospectus." to
            "Le tableau calcule rendement net estimé, durée restante, score de prix, confiance des données et stratégie à long terme. Le simulateur projette achats répétés et réinvestissement. Aucun ne remplace une offre actuelle exécutable ni le prospectus officiel.",
        "Open my portfolio" to "Ouvrir mon portefeuille",
        "Open the simulator" to "Ouvrir le simulateur",
        "Rwanda Treasury Bond Lab · Detailed educational material, analytical simulations, and private position tracking" to
            "Laboratoire des obligations du Trésor rwandais · Formation détaillée, simulations et suivi privé",
        "New 7-year bond" to "Nouvelle obligation à 7 ans",
        "New 10-year bond" to "Nouvelle obligation à 10 ans",
        "New 10 Year" to "Nouvelle émission à 10 ans",
        "New 15-year bond" to "Nouvelle obligation à 15 ans",
        "New 20-year bond" to "Nouvelle obligation à 20 ans",
        "New 20 Year Bond" to "Nouvelle émission à 20 ans",
        "New 5-year bond" to "Nouvelle obligation à 5 ans",
        "New 5 Year Bond" to "Nouvelle émission à 5 ans",
        "Reopen July 2026 7-year bond" to "Réouverture de l’obligation à 7 ans de juillet 2026",
        "Reopen 7 Year Bond issued in July 2026" to "Réouverture de l’obligation à 7 ans émise en juillet 2026",
        "Reopen August 2026 10-year bond" to "Réouverture de l’obligation à 10 ans d’août 2026",
        "Reopen 10 Year Bond issued in August 2026" to "Réouverture de l’obligation à 10 ans émise en août 2026",
        "New 25-year bond" to "Nouvelle obligation à 25 ans",
        "New 25 Year Bond" to "Nouvelle émission à 25 ans",
        "Reopen September 2026 15-year bond" to "Réouverture de l’obligation à 15 ans de septembre 2026",
        "Reopen 15-year bond issued issued in Sept. 2026" to
            "Réouverture de l’obligation à 15 ans émise en septembre 2026",
        "New 10 Year Bond" to "Nouvelle émission à 10 ans",
        "Reopen October 2026 20-year bond" to "Réouverture de l’obligation à 20 ans d’octobre 2026",
        "Reopen 20 Year Bond issued in October 2026" to "Réouverture de l’obligation à 20 ans émise en octobre 2026",
        "Language" to "Langue",
        "English" to "English",
        "Français" to "Français",
        "January" to "janvier",
        "February" to "février",
        "March" to "mars",
        "April" to "avril",
        "June" to "juin",
        "July" to "juillet",
        "August" to "août",
        "September" to "septembre",
        "October" to "octobre",
        "November" to "novembre",
        "December" to "décembre",
        "Monday" to "lundi",
        "Tuesday" to "mardi",
        "Wednesday" to "mercredi",
        "Thursday" to "jeudi",
        "Friday" to "vendredi",
        "Saturday" to "samedi",
        "Sunday" to "dimanche",
        "Area" to "Aire",
        "Line" to "Courbe",
        "Bars" to "Barres",
        "Active" to "Actif",
        "Matured" to "Échu",
        "Confirmed" to "Confirmé",
        "Unconfirmed" to "Non confirmé",
        "New" to "Nouvelle émission",
        "Reopening" to "Réouverture",
        "Estimated schedule" to "Calendrier estimé",
        "Confirmed schedule" to "Calendrier confirmé",
        "All" to "Tout",
        "1M" to "1 mois",
        "3M" to "3 mois",
        "6M" to "6 mois",
        "1Y" to "1 an",
        "YTD" to "Année",
        "MAX" to "Tout",
        "annual" to "annuel",
        "semiannual" to "semestriel",
        "Month" to "Mois",
        "Year" to "Année",
        "Submitted" to "En attente",
        "Sold" to "Vendu",
        "Treasury" to "Trésor",
        "Government" to "État",
        "Corporate" to "Entreprise",
        "Municipal" to "Collectivité",
        "Other" to "Autre",
        "Primary" to "Primaire",
        "Secondary" to "Secondaire",
        "Assumptions" to "Hypothèses",
        "Results" to "Résultats",
        "Bond" to "Obligation",
        "Equity" to "Action",
        "Statement" to "Relevé",
        "Contract" to "Contrat",
        "Report" to "Rapport",
        "Confirmation" to "Confirmation",
        "Document" to "Document",
        "Account creation is closed, or this invitation is invalid or expired." to
            "La création de compte est fermée ou cette invitation est invalide ou expirée.",
        "Account creation is unavailable on this JSON deployment. Existing owner sign-in remains available." to
            "La création de compte est indisponible sur ce déploiement JSON. Le propriétaire peut toujours se connecter.",
        "Account creation is unavailable. Please try signing in if your account was already created." to
            "La création de compte est indisponible. Essayez de vous connecter si votre compte existe déjà.",
        "Account not found, or the confirmation email does not match." to
            "Compte introuvable ou e-mail de confirmation incorrect.",
        "Accounts could not be loaded." to "Impossible de charger les comptes.",
        "Authentication required." to "Connexion requise.",
        "Check the purchase details and try again." to "Vérifiez les détails de l’achat et réessayez.",
        "Check the share details, dates and fee totals before saving." to
            "Vérifiez les actions, les dates et le total des frais avant d’enregistrer.",
        "Check the transaction details and try again." to "Vérifiez les détails de la transaction et réessayez.",
        "Choose bonds or equities." to "Choisissez les obligations ou les actions.",
        "Choose month, year, or all history." to "Choisissez un mois, une année ou tout l’historique.",
        "Choose up to ten stock symbols." to "Choisissez jusqu’à dix symboles boursiers.",
        "Could not verify this BK Capital statement." to "Impossible de vérifier ce relevé BK Capital.",
        "Document not found." to "Document introuvable.",
        "Documents could not be loaded." to "Impossible de charger les documents.",
        "Invalid PDF upload. Choose a PDF of up to 10 MB." to
            "Téléversement invalide. Choisissez un PDF de 10 Mo maximum.",
        "Invalid email or password." to "E-mail ou mot de passe incorrect.",
        "Invalid purchase id." to "Identifiant d’achat invalide.",
        "Invalid request origin." to "Origine de la requête invalide.",
        "Invitations require persistent account storage. This deployment uses the original owner-only JSON portfolio." to
            "Les invitations nécessitent un stockage permanent des comptes. Ce déploiement utilise le portefeuille JSON réservé au propriétaire.",
        "Missing documents could not be loaded." to "Impossible de charger les documents manquants.",
        "Owner access required." to "Accès propriétaire requis.",
        "Owner sign-in is not configured on this deployment. Save the owner credentials in Vercel and redeploy." to
            "La connexion propriétaire n’est pas configurée. Enregistrez ses identifiants dans Vercel et redéployez.",
        "Purchase not found." to "Achat introuvable.",
        "Registration could not be closed." to "Impossible de fermer les inscriptions.",
        "Registration settings are unavailable." to "Réglages d’inscription indisponibles.",
        "Select an account and confirm its email address." to "Sélectionnez un compte et confirmez son e-mail.",
        "Share purchases could not be loaded. Please try again." to
            "Impossible de charger les achats d’actions. Réessayez.",
        "Sign-in is unavailable. Check the account database configuration." to
            "Connexion indisponible. Vérifiez la configuration de la base des comptes.",
        "Sign-out could not be completed. Please try again." to "La déconnexion a échoué. Réessayez.",
        "The PDF could not be saved. Your purchase has not been confirmed. Try again." to
            "Le PDF n’a pas pu être enregistré. Votre achat n’a pas été confirmé. Réessayez.",
        "The account could not be deleted." to "Le compte n’a pas pu être supprimé.",
        "The account database is unavailable." to "La base des comptes est indisponible.",
        "The document could not be loaded." to "Le document n’a pas pu être chargé.",
        "The invitation could not be created." to "L’invitation n’a pas pu être créée.",
        "The main owner account cannot be deleted." to "Le compte du propriétaire principal ne peut pas être supprimé.",
        "The password is incorrect. Your account has not been deleted." to
            "Mot de passe incorrect. Votre compte n’a pas été supprimé.",
        "The portfolio could not be loaded. Please try again." to "Le portefeuille n’a pas pu être chargé. Réessayez.",
        "The portfolio database is not available." to "La base du portefeuille est indisponible.",
        "The purchase could not be deleted." to "L’achat n’a pas pu être supprimé.",
        "The purchase could not be loaded." to "L’achat n’a pas pu être chargé.",
        "The purchase could not be saved." to "L’achat n’a pas pu être enregistré.",
        "The share purchase could not be saved. Please try again." to
            "L’achat d’actions n’a pas pu être enregistré. Réessayez.",
        "The statement could not be checked. Please try again." to "Le relevé n’a pas pu être vérifié. Réessayez.",
        "The transaction could not be updated." to "La transaction n’a pas pu être mise à jour.",
        "There are no database accounts on this deployment." to
            "Ce déploiement ne contient aucun compte en base de données.",
        "This account is managed by Vercel. Remove its BONDS_FRIEND_EMAIL and BONDS_FRIEND_PASSWORD_HASH variables and redeploy to revoke access." to
            "Ce compte est géré par Vercel. Supprimez ses variables BONDS_FRIEND_EMAIL et BONDS_FRIEND_PASSWORD_HASH puis redéployez pour révoquer l’accès.",
        "This invitation cannot be used. Ask the owner for a new one." to
            "Cette invitation est inutilisable. Demandez-en une nouvelle au propriétaire.",
        "This purchase is already saved in your portfolio." to "Cet achat est déjà enregistré dans votre portefeuille.",
        "This share purchase is already saved in your portfolio." to
            "Cet achat d’actions est déjà enregistré dans votre portefeuille.",
        "Too many attempts. Try again in 15 minutes." to "Trop de tentatives. Réessayez dans 15 minutes.",
        "Unauthorized." to "Accès non autorisé.",
        "Use a valid email and a password between 15 and 128 characters." to
            "Utilisez un e-mail valide et un mot de passe de 15 à 128 caractères.",
        "Use a valid email that does not already have access, or leave it blank so your friend can choose." to
            "Utilisez un e-mail valide sans accès existant, ou laissez vide pour que votre ami choisisse.",
        "Your account could not be deleted. Please try again." to "Votre compte n’a pas pu être supprimé. Réessayez.",
        "Your login is ready, but synchronized portfolio storage has not been connected yet. Ask the owner to finish database setup." to
            "Vos identifiants sont prêts, mais le stockage synchronisé n’est pas encore connecté. Demandez au propriétaire de terminer la configuration.",
        "10-year bond" to "Obligation à 10 ans",
        "7-year bond" to "Obligation à 7 ans",
        "Amounts used" to "Montants utilisés",
        "BNR investor result" to "Résultat d’attribution BNR",
        "Bank charges" to "Frais bancaires",
        "Bond fee" to "Frais obligataires",
        "Bond result" to "Résultat obligataire",
        "Broker account statement" to "Relevé de compte du courtier",
        "Brokerage commission 1.50%" to "Commission de courtage 1,50 %",
        "CMA transaction fee 0.02%" to "Frais de transaction CMA 0,02 %",
        "CSD transaction levy 0.05%" to "Prélèvement CSD 0,05 %",
        "Cash paid" to "Montant payé",
        "Charges" to "Frais",
        "Closing balance" to "Solde de clôture",
        "Coupon schedule" to "Calendrier des coupons",
        "Coupon tax" to "Impôt sur coupon",
        "Custody fee" to "Frais de garde",
        "Equity contract" to "Contrat d’actions",
        "Equity purchase contract note" to "Avis d’opéré d’achat d’actions",
        "Estimated net coupon per payment" to "Coupon net estimé par versement",
        "Face value allocated" to "Valeur nominale attribuée",
        "Fees/charges" to "Frais et charges",
        "Final coupon and principal" to "Dernier coupon et capital",
        "Frequency" to "Fréquence",
        "Gross coupon rate" to "Taux du coupon brut",
        "Gross share cost" to "Coût brut des actions",
        "Left as credit" to "Solde créditeur restant",
        "Maturity date" to "Date d’échéance",
        "Net annual coupon rate" to "Taux annuel du coupon net",
        "Net coupon per payment" to "Coupon net par versement",
        "Opening balance" to "Solde d’ouverture",
        "Payments confirmed" to "Paiements confirmés",
        "Portfolio statement" to "Relevé de portefeuille",
        "Principal" to "Capital",
        "RSE transaction fee 0.14%" to "Frais de transaction RSE 0,14 %",
        "Settlement date" to "Date de règlement",
        "Statement period" to "Période du relevé",
        "Total fees and charges used" to "Total des frais et charges retenus",
        "Total payable" to "Total à payer",
        "Treasury bond" to "Obligation du Trésor",
        "Equities" to "Actions",
        "Only masked numbers appear in screen captures" to "Seuls les montants masqués apparaissent dans les captures",
        "Captures show masked numbers; your screen stays readable" to
            "Montants masqués dans les captures ; écran lisible pour vous",
        "Enable phone notifications" to "Activer les notifications du téléphone",
        "Holding value change" to "Variation de vos titres",
        "Estimated total gain/loss" to "Gain/perte total estimé",
        "Closing price change" to "Variation du cours de clôture",
        "Market close · {0}" to "Clôture du marché · {0}",
        "Market date unavailable" to "Date de marché indisponible",
        "Historical close; the latest market price may differ." to
            "Clôture passée ; le dernier cours peut être différent.",
        "Compared with {0}" to "Par rapport au {0}",
        "Based on your holdings at this market date. Unrealised, before selling costs." to
            "Selon vos titres à cette date. Gain latent, avant frais de vente.",
        "Earlier notifications" to "Notifications précédentes",
        "Notifications need the updated server." to "Les notifications nécessitent la mise à jour du serveur.",
        "Notifications could not be loaded. Try again." to "Impossible de charger les notifications. Réessayez.",
        "Could not mark this notification as read." to "Impossible de marquer cette notification comme lue.",
        "Phone notifications" to "Notifications du téléphone",
        "Notifications" to "Notifications",
        "Enabled" to "Activées",
        "Disabled" to "Désactivées",
        "View stocks" to "Voir les actions",
        "Notifications unavailable" to "Notifications indisponibles",
        "Latest" to "Récentes",
        "You’re all caught up" to "Vous êtes à jour",
        "Updates will appear here." to "Vos nouveautés apparaîtront ici.",
        "Coupon received" to "Coupon reçu",
        "Upcoming coupon" to "Prochain coupon",
        "Coupon due" to "Coupon dû",
        "Bond maturity" to "Échéance obligataire",
        "Subscriptions closing" to "Clôture des souscriptions",
        "Subscriptions open" to "Souscriptions ouvertes",
        "Purchase awaiting confirmation" to "Achat en attente de confirmation",
        "Missing purchase document" to "Justificatif d'achat manquant",
        "Monthly target reached" to "Objectif mensuel atteint",
        "New device signed in" to "Connexion d'un nouvel appareil",
        "Resolved" to "Résolu",
        "Marked automatically" to "Marqué automatiquement",
        "Confirmed by you" to "Confirmé par vous",
        "Not confirmed received" to "Réception non confirmée",
        "Mark not received" to "Marquer non reçu",
        "Confirm received" to "Confirmer la réception",
        "Confirmed received" to "Réception confirmée",
        "View calendar" to "Voir le calendrier",
        "View missing documents" to "Voir les documents manquants",
        "Open settings" to "Ouvrir les réglages",
        "Notification preferences" to "Préférences de notification",
        "Categories & coupon receipts" to "Catégories et réception des coupons",
        "Notification settings need the updated server." to "Ces réglages nécessitent la mise à jour du serveur.",
        "Share price changes" to "Variations des actions",
        "Coupon reminders" to "Rappels de coupons",
        "Bond maturities" to "Échéances obligataires",
        "Subscription windows" to "Périodes de souscription",
        "Pending purchases" to "Achats en attente",
        "Investment targets" to "Objectifs d'investissement",
        "Report updates" to "Rapports",
        "Security alerts" to "Alertes de sécurité",
        "Auto-confirm coupons" to "Confirmer les coupons automatiquement",
        "Mark received on the due date, from today onward. You can undo any receipt." to
            "Marquer reçus à l'échéance, à partir d'aujourd'hui. Chaque réception peut être annulée.",
        "Notification settings could not be saved." to "Impossible d'enregistrer les préférences de notification.",
        "Target saved on this device. Server sync failed." to
            "Objectif enregistré sur cet appareil. Échec de synchronisation.",
        "Published issuance terms" to "Conditions d'émission publiées",
        "A personal PDF is needed to confirm the final price." to
            "Votre PDF personnel est requis pour confirmer le prix final.",
        "Confirm your allocation?" to "Confirmer votre allocation ?",
        "Confirm that your full applied amount was allocated and these figures are correct." to
            "Confirmez que tout le montant demandé vous a été attribué et que ces chiffres sont corrects.",
        "No personal confirmation PDF will be added to Documents." to
            "Aucun PDF de confirmation personnel ne sera ajouté aux Documents.",
        "Yes, confirm purchase" to "Oui, confirmer l'achat",
        "Not yet" to "Pas encore",
        "Use your personal PDF to confirm the final allocation and price." to
            "Utilisez votre PDF personnel pour confirmer l'allocation et le prix définitifs.",
        "Purchase confirmed. No personal PDF was added." to "Achat confirmé. Aucun PDF personnel n'a été ajouté.",
        "No file needed. Confirm later with your PDF or published issuance terms." to
            "Aucun fichier requis. Confirmez ensuite avec votre PDF ou les conditions d'émission publiées.",
        "Matching pending purchases receive these terms. Your allocation stays unconfirmed." to
            "Ces conditions sont ajoutées aux achats en attente correspondants. Votre allocation reste non confirmée.",
        "Confirmation PDF uploaded" to "PDF de confirmation importé",
        "Match an existing purchase" to "Associer un achat existant",
        "Adds your confirmation PDF" to "Ajoute votre PDF de confirmation",
        "Device unlocked" to "Appareil déverrouillé",
        "Checking your server session. Your investments stay protected." to
            "Vérification de votre session sur le serveur. Vos investissements restent protégés.",
        "Your portfolio" to "Votre portefeuille",
        "Loading your saved investments…" to "Chargement de vos investissements enregistrés…",
        "Your investments have not loaded yet." to "Vos investissements ne sont pas encore chargés.",
        "Investments could not be loaded. Check your connection and try again." to
            "Impossible de charger vos investissements. Vérifiez votre connexion et réessayez.",
        "Loading your documents…" to "Chargement de vos documents…",
        "Documents could not be loaded. Try again." to "Impossible de charger vos documents. Réessayez.",
        "View allocation confirmation" to "Voir la confirmation d’allocation",
        "View share contract" to "Voir le contrat d’achat d’actions",
        "View issuance results" to "Voir les résultats de l’émission",
        "Automatic markings follow your settings; they do not verify payment into your account." to
            "Les marquages automatiques suivent vos paramètres ; ils ne vérifient pas le versement sur votre compte.",
        "Loading receipt status…" to "Chargement du statut de réception…",
        "Receipt status unavailable" to "Statut de réception indisponible",
        "Refresh receipts" to "Actualiser les réceptions",
        "Marked not received" to "Marqué comme non reçu",
        "Receipt method unavailable" to "Mode de confirmation indisponible",
        "Coupon marked automatically" to "Coupon marqué automatiquement",
        "{0} matched · {1} need attention" to "{0} rapprochés · {1} à vérifier",
        "Expected net coupon" to "Coupon net attendu",
        "Recorded receipt amount" to "Montant de réception enregistré",
        "Investment outlook" to "Perspectives d’investissement",
        "Scheduled cash flows & recorded buying fees" to "Flux prévus et frais d’achat enregistrés",
        "Cash flows" to "Flux prévus",
        "Buying fees" to "Frais d’achat",
        "Investment history unavailable" to "Historique des investissements indisponible",
        "Bond cash-flow outlook" to "Flux obligataires prévus",
        "Scheduled from saved bonds, including pending requests; not income received. The current month starts today. Principal repayments are not profit." to
            "Échéances des obligations enregistrées, y compris les demandes en attente, sans confirmation de réception. Le mois en cours commence aujourd’hui. Le remboursement du capital n’est pas un bénéfice.",
        "Recorded coupon rates and withholding taxes stay unchanged. No future purchases, reinvestment, dividends or market-price assumptions are included. Payment timing is not guaranteed." to
            "Les taux de coupon et retenues enregistrés restent inchangés. Aucun achat futur, réinvestissement, dividende ou cours hypothétique n’est inclus. Les dates de versement ne sont pas garanties.",
        "Saved confirmed dates take precedence. Other coupon dates are estimates from your bond terms." to
            "Les dates confirmées enregistrées sont prioritaires. Les autres dates de coupon sont estimées selon vos conditions obligataires.",
        "No active bond cash flows to forecast" to "Aucun flux d’obligation active à prévoir",
        "View purchases" to "Voir les achats",
        "Scheduled gross coupons" to "Coupons bruts prévus",
        "Withholding on coupons" to "Retenue sur les coupons",
        "Scheduled net coupons" to "Coupons nets prévus",
        "Includes estimated coupon dates" to "Comprend des dates de coupon estimées",
        "No scheduled payments this month" to "Aucun versement prévu ce mois-ci",
        "View payment dates" to "Voir les dates de versement",
        "Recorded purchase fees" to "Frais d’achat enregistrés",
        "Completed acquisitions through {0}." to "Acquisitions réalisées jusqu’au {0}.",
        "Includes recorded purchases even when later sold or matured. Pending requests use estimated costs; future completed purchases are excluded. This is acquisition history, not current portfolio value." to
            "Inclut les achats enregistrés, même revendus ou arrivés à échéance. Les demandes en attente utilisent les coûts estimés ; les achats réalisés à date future sont exclus. Il s’agit de l’historique d’acquisition, pas de la valeur actuelle du portefeuille.",
        "Fees are already included in cash cost and are not added again. Fee rate means recorded buying charges divided by trade consideration; accrued interest is separate. Selling, custody and unrecorded charges are excluded." to
            "Les frais sont déjà inclus dans le coût total et ne sont pas ajoutés à nouveau. Le taux de frais correspond aux frais d’achat enregistrés divisés par le montant négocié ; les intérêts courus sont séparés. Les frais de vente, de garde et non enregistrés sont exclus.",
        "No complete purchase costs available" to "Aucun coût d’achat complet disponible",
        "Purchases included" to "Achats inclus",
        "Trade consideration" to "Montant négocié",
        "Bond buying fees" to "Frais d’achat d’obligations",
        "Share buying fees" to "Frais d’achat d’actions",
        "Total buying fees" to "Total des frais d’achat",
        "Fees / consideration" to "Frais / montant négocié",
        "Some records need attention" to "Certains enregistrements sont à vérifier",
        "Missing or inconsistent values are not treated as zero. Check these records before relying on the totals." to
            "Les valeurs manquantes ou incohérentes ne sont pas considérées comme nulles. Vérifiez ces enregistrements avant d’utiliser les totaux.",
        "Check purchase date, maturity, currency and principal" to
            "Vérifiez la date d’achat, l’échéance, la devise et le capital",
        "Coupon rate, tax or frequency is missing or invalid" to
            "Le taux de coupon, la retenue ou la fréquence est manquant ou invalide",
        "Coupon dates unavailable" to "Dates de coupon indisponibles",
        "Purchase costs are incomplete or inconsistent" to "Les coûts d’achat sont incomplets ou incohérents",
        "Only the owner can publish shared issuance results. Ask for this public report to be reviewed, or upload your personal allocation confirmation." to
            "Seul le propriétaire peut publier les résultats d’émission partagés. Demandez la vérification de ce rapport public ou importez votre confirmation personnelle d’allocation.",
        "Contract prices appear only in your account’s charts. Public price history uses exchange observations, not private purchase contracts." to
            "Les prix des contrats apparaissent uniquement dans les graphiques de votre compte. L’historique public utilise les observations de la bourse, pas les contrats d’achat privés.",
        "Share details" to "Détails de l’action",
        "No upcoming payments for this holding" to "Aucun versement à venir pour cet investissement",
        "Coupon terms unavailable" to "Conditions du coupon indisponibles",
        "Due today" to "Échéance aujourd’hui",
        "In {0} days" to "Dans {0} jours",
        "Gross per payment" to "Montant brut par versement",
        "Scheduled income is not confirmation of payment. Dates and amounts follow your saved terms." to
            "Un revenu prévu ne confirme pas son versement. Les dates et montants suivent vos conditions enregistrées.",
        "Maturity timeline" to "Échéance de l’obligation",
        "Maturity reached" to "Échéance atteinte",
        "{0} days to maturity" to "{0} jours avant l’échéance",
        "Coupon rate is not yield to maturity. Redemption has not been verified by this timeline." to
            "Le taux de coupon n’est pas le rendement à l’échéance. Cette vue ne confirme pas le remboursement du capital.",
        "Income tracking" to "Suivi des revenus",
        "No linked document" to "Aucun document lié",
        "Terms and purchase" to "Conditions et achat",
        "Payment schedule" to "Calendrier des versements",
        "Past" to "Passés",
        "No payments in this period" to "Aucun versement sur cette période",
        "Your position" to "Votre position",
        "Return on purchase cost" to "Rendement sur le coût d’achat",
        "Includes recorded purchase fees. Excludes dividends, realized gains and future selling fees." to
            "Inclut les frais d’achat enregistrés. Exclut les dividendes, les gains réalisés et les futurs frais de vente.",
        "Price information" to "Informations sur le cours",
        "Quote date" to "Date du cours",
        "No usable market price. Purchase cost is not a market valuation." to
            "Aucun cours exploitable. Le coût d’achat n’est pas une valeur de marché.",
        "No verified upcoming dividend is available here. Dividend income is not included in the displayed return." to
            "Aucun prochain dividende vérifié n’est disponible ici. Les dividendes ne sont pas inclus dans le rendement affiché.",
        "Request date" to "Date de demande",
        "Estimated total" to "Total estimé",
        "Add pending purchase" to "Ajouter un achat en attente",
        "Purchase history" to "Historique des achats",
        "No purchases recorded for this share" to "Aucun achat enregistré pour cette action",
        "Dividends" to "Dividendes",
        "Tomorrow" to "Demain",
        "1 day to maturity" to "1 jour avant l’échéance",
        "Hide bond summary" to "Masquer le résumé de l’obligation",
        "Show bond summary" to "Afficher le résumé de l’obligation",
        "View bond details" to "Voir les détails de l’obligation",
        "Overview" to "Vue d’ensemble",
        "Payments" to "Versements",
        "Bond terms are now available" to "Les conditions de l’obligation sont disponibles",
        "Issuance results linked" to "Résultats d’émission associés",
        "Public bond terms and the issuance PDF are available. Your personal allocation has not been confirmed by this report." to
            "Les conditions publiques et le PDF d’émission sont disponibles. Ce rapport ne confirme pas votre allocation personnelle.",
        "This is a public BNR issuance report, not a personal contract or statement. I agree to share it with all users." to
            "Il s’agit d’un rapport public d’émission de la BNR, pas d’un contrat ou relevé personnel. J’accepte de le partager avec tous les utilisateurs.",
        "Confirm that this report is public before sharing it." to
            "Confirmez que ce rapport est public avant de le partager.",
        "Private · Only you" to "Privé · Vous uniquement",
        "Shared · Public issuance" to "Partagé · Émission publique",
        "Your PDF stays private. Only public bond terms, such as coupon rates and published payment dates, may be reused." to
            "Votre PDF reste privé. Seules les conditions publiques de l’obligation, comme le taux de coupon et les dates publiées de paiement, peuvent être réutilisées.",
        "Missing coupon details supplied from shared public security terms." to
            "Les informations de coupon manquantes proviennent des conditions publiques partagées du titre.",
        "The saved confirmation PDF could not be linked. Refresh Documents and try again." to
            "Le PDF de confirmation enregistré n’a pas pu être associé. Actualisez Documents et réessayez.",
        "The saved purchase differs from this PDF. Review it before attaching evidence." to
            "L’achat enregistré diffère de ce PDF. Vérifiez-le avant d’associer le justificatif.",
        "This purchase already has another confirmation PDF." to "Cet achat possède déjà un autre PDF de confirmation.",
        "Preparing preview" to "Préparation de l’aperçu",
        "Open PDF to view content" to "Ouvrir le PDF pour voir le contenu",
        "PDF preview" to "Aperçu du PDF",
        "Coupons due in {0}. Tap a payment to open its bond." to
            "Coupons dus en {0}. Touchez un versement pour ouvrir l’obligation.",
        "No coupons due in {0}" to "Aucun coupon dû en {0}",
        "You have scheduled coupons in {0}. Preview them below." to "Des coupons sont prévus en {0}. Voici un aperçu.",
        "Next year with scheduled coupons" to "Prochaine année avec des coupons prévus",
        "Preview of scheduled net payments, not confirmed receipts." to
            "Aperçu des versements nets prévus, pas des réceptions confirmées.",
        "View {0} coupons" to "Voir les coupons de {0}",
        "Investments are saved privately on this device. PDF import and live markets are not available in Guest Mode yet." to
            "Les placements sont enregistrés uniquement sur cet appareil. L’import de PDF et les cours en direct ne sont pas encore disponibles en mode invité.",
        "Your investments stay on this device. They are not synced or backed up. PDF import and live markets are not available yet." to
            "Vos placements restent sur cet appareil, sans synchronisation ni sauvegarde externe. L’import de PDF et les cours en direct ne sont pas encore disponibles.",
        "Add a bond or share purchase. Your records are saved privately on this device." to
            "Ajoutez un achat d’obligations ou d’actions. Vos données sont enregistrées uniquement sur cet appareil.",
        "Acquisition amounts only. No live market valuation." to
            "Montants d’acquisition uniquement. Aucune valorisation en direct.",
        "Saved privately on this device. No account upload." to
            "Enregistré uniquement sur cet appareil. Aucun envoi vers un compte.",
        "Local portfolio could not be opened or saved. Your existing data was not reset. Unlock your device and retry." to
            "Impossible d’ouvrir ou d’enregistrer le portefeuille local. Vos données n’ont pas été réinitialisées. Déverrouillez votre appareil et réessayez.",
        "Delete local investment?" to "Supprimer le placement local ?",
        "This removes the investment and its receipt states from this device. This cannot be undone." to
            "Le placement et ses états de réception seront supprimés de cet appareil. Cette action est irréversible.",
        "Recorded received amount" to "Montant reçu enregistré",
        "Latest due coupon" to "Dernier coupon échu",
        "Edit share purchase" to "Modifier l’achat d’actions",
        "Mark received" to "Marquer comme reçu",
        "Investments and supported PDFs are saved privately on this device. Live markets are not available in Guest Mode yet." to
            "Les placements et PDF pris en charge restent sur cet appareil. Les cours en direct ne sont pas encore disponibles en mode invité.",
        "Your investments and PDFs stay on this device. They are not synced or backed up. Live markets are not available yet." to
            "Vos placements et PDF restent sur cet appareil, sans synchronisation ni sauvegarde externe. Les cours en direct ne sont pas encore disponibles.",
        "Private on-device import" to "Import privé sur l’appareil",
        "Import PDF privately" to "Importer un PDF en privé",
        "View original PDF" to "Voir le PDF original",
        "I checked these details against the original PDF." to "J’ai vérifié ces informations dans le PDF original.",
        "Link to an existing purchase (optional)" to "Lier à un achat existant (facultatif)",
        "Existing purchase selected" to "Achat existant sélectionné",
        "Choose existing purchase" to "Choisir un achat existant",
        "New purchase" to "Nouvel achat",
        "No local PDFs yet" to "Aucun PDF local pour le moment",
        "This PDF and its investment are already saved." to "Ce PDF et son placement sont déjà enregistrés.",
        "Delete PDF" to "Supprimer le PDF",
        "Delete local PDF?" to "Supprimer le PDF local ?",
        "Delete the original PDF from this device? Investment records and coupon receipts will remain. This cannot be undone." to
            "Supprimer le PDF original de cet appareil ? Les placements et états de réception des coupons seront conservés. Cette action est irréversible.",
        "Switch to your personal workspace to import PDFs." to "Passez à votre espace personnel pour importer des PDF.",
        "Choose the existing purchase before attaching this PDF." to
            "Choisissez l’achat existant avant de joindre ce PDF.",
        "The selected purchase does not match this PDF." to "L’achat sélectionné ne correspond pas à ce PDF.",
        "The existing figures differ. Correct the purchase before linking this PDF." to
            "Les montants existants diffèrent. Corrigez l’achat avant de lier ce PDF.",
        "Could not import this PDF. Use an unprotected BNR personal allocation notice or share contract, up to 10 MB and 10 pages. Statements and public issuance reports are not supported in Guest Mode yet." to
            "Impossible d’importer ce PDF. Utilisez un avis personnel d’allocation BNR ou un contrat d’achat d’actions non protégé, de 10 Mo et 10 pages maximum. Les relevés et rapports publics d’émission ne sont pas encore pris en charge en mode invité.",
        "PDF received. Switch to your personal workspace or finish your current action to import it privately." to
            "PDF reçu. Passez à votre espace personnel ou terminez l’action en cours pour l’importer en privé.",
        "Enter the ISIN before saving an imported investment." to
            "Saisissez l’ISIN avant d’enregistrer un placement importé.",
        "Local PDF processing timed out. Try a clearer text-based PDF or enter the investment manually." to
            "Le traitement local du PDF a pris trop de temps. Essayez un PDF contenant du texte plus lisible ou saisissez le placement manuellement.",
        "This removes the investment and its receipt states. Saved PDFs stay in Documents until you delete them separately." to
            "Le placement et ses états de réception seront supprimés. Les PDF enregistrés restent dans Documents jusqu’à leur suppression séparée.",
        "Continue as Guest" to "Continuer en mode invité",
        "Explore fictional sample" to "Explorer un exemple fictif",
        "Start personal portfolio" to "Commencer un portefeuille personnel",
        "Choose how to begin. No account or upload is required." to
            "Choisissez comment commencer. Aucun compte ni envoi de fichier n’est requis.",
        "Illustrative examples only. Sample records are separate from your personal portfolio." to
            "Exemples illustratifs uniquement, séparés de votre portefeuille personnel.",
        "Start with an empty workspace. Saving investments, PDF import and live markets are not available in Guest Mode yet." to
            "Commencez avec un espace vide. L’enregistrement des placements, l’import de PDF et les cours en direct ne sont pas encore disponibles en mode invité.",
        "Guest · Fictional sample" to "Invité · Exemple fictif",
        "Guest · Personal workspace" to "Invité · Espace personnel",
        "These examples are fictional. They are not your investments or live market values." to
            "Ces exemples sont fictifs. Ils ne représentent ni vos placements ni des cours réels.",
        "Your choice is remembered on this device. Investment entry is not available in Guest Mode yet." to
            "Votre choix est mémorisé sur cet appareil. La saisie de placements n’est pas encore disponible en mode invité.",
        "Sign in to your account" to "Se connecter à votre compte",
        "Sample portfolio" to "Portefeuille fictif",
        "Fictional examples · acquisition amounts only" to "Exemples fictifs · montants d’acquisition uniquement",
        "Sample bond principal" to "Capital obligataire fictif",
        "Example bond — fictional" to "Obligation d’exemple — fictive",
        "Example company — fictional" to "Société d’exemple — fictive",
        "No live valuation or verified income is shown for sample records." to
            "Aucune valorisation en direct ni aucun revenu vérifié ne sont affichés pour les exemples.",
        "Your personal portfolio starts here" to "Votre portefeuille personnel commence ici",
        "Investment entry is not available in Guest Mode yet. Sign in to manage saved investments today." to
            "La saisie de placements n’est pas encore disponible en mode invité. Connectez-vous pour gérer vos placements enregistrés.",
        "Change guest experience" to "Changer d’expérience invité",
        "Guest settings" to "Paramètres du mode invité",
        "Changing guest experience never transfers sample records or uploads a personal portfolio." to
            "Changer d’expérience invité ne transfère pas les exemples et n’envoie pas de portefeuille personnel.",
        "Guest PDF import is not available yet" to "L’import de PDF en mode invité n’est pas encore disponible",
        "Guest payment calendar is not available yet" to
            "Le calendrier des versements en mode invité n’est pas encore disponible",
        "Guest live markets are not available yet" to
            "Les cours en direct en mode invité ne sont pas encore disponibles",
        "This feature is not available in Guest Mode yet. Sign in to use account features." to
            "Cette fonctionnalité n’est pas encore disponible en mode invité. Connectez-vous pour utiliser les fonctionnalités du compte.",
        "Return to Guest" to "Revenir au mode invité",
        "Guest mode could not be saved. Try again." to "Le mode invité n’a pas pu être enregistré. Réessayez.",
        "View yearly coupons" to "Voir les coupons annuels",
        "Previous year" to "Année précédente",
        "Next year" to "Année suivante",
        "This year" to "Cette année",
        "A year of coupon dates across your bonds. Tap a payment to open its bond." to
            "Une année de coupons pour vos obligations. Touchez un versement pour ouvrir l’obligation.",
        "Known scheduled net coupons" to "Coupons nets prévus connus",
        "Automatic markings do not verify receipt. Scheduled coupons are expected income, not cash received." to
            "Le marquage automatique ne confirme pas la réception. Les coupons prévus sont des revenus attendus, pas des fonds reçus.",
        "Some coupon terms need attention" to "Certaines modalités des coupons sont à vérifier",
        "Missing terms are not treated as zero. Open the bond to check its dates, coupon rate and tax." to
            "Les modalités manquantes ne sont pas assimilées à zéro. Ouvrez l’obligation pour vérifier ses dates, son taux de coupon et sa retenue fiscale.",
        "No coupons in this year" to "Aucun coupon pour cette année",
        "Try another year. Pending purchases are not included." to
            "Essayez une autre année. Les achats en attente sont exclus.",
        "Estimated coupon date" to "Date de coupon estimée",
        "{0} of {1} coupons" to "{0} coupons sur {1}",
        "Load more coupons" to "Afficher plus de coupons",
        "Grouped by coupon due date, not bank settlement date. Schedules cover active and matured bonds; sold bonds show recorded entries only. Saved dates take precedence; other dates are estimates. Principal repayments are excluded." to
            "Classement par date d’échéance du coupon, et non par date bancaire. Les échéanciers couvrent les obligations actives et arrivées à échéance ; seules les écritures enregistrées figurent pour les obligations vendues. Les dates enregistrées sont prioritaires ; les autres sont estimées. Les remboursements du capital sont exclus.",
        "Document details" to "Détails du document",
        "View share details" to "Voir les détails de l’action",
        "Related investments" to "Investissements associés",
        "Load related investments" to "Charger les investissements associés",
        "File information" to "Informations du fichier",
        "Document date" to "Date du document",
        "Annual coupon rate" to "Taux de coupon annuel",
        "Recorded principal" to "Capital enregistré",
        "Payment ledger" to "Registre des versements",
        "Expected amounts and recorded receipts stay separate." to
            "Les montants prévus et les réceptions enregistrées restent distincts.",
        "Show fewer payments" to "Réduire les versements",
        "Show all {0} payments" to "Voir les {0} versements",
        "Equity investment" to "Investissement en actions",
        "Market price unavailable" to "Cours indisponible",
        "Cached closing price" to "Cours de clôture en cache",
        "Latest available close" to "Dernière clôture disponible",
        "Shares held" to "Actions détenues",
        "Acquisition cost" to "Coût d’acquisition",
        "Purchase ledger" to "Registre des achats",
        "Recorded trades, fees and original evidence." to "Opérations, frais et justificatifs d’origine enregistrés.",
        "Loading purchase history…" to "Chargement de l’historique des achats…",
        "Show fewer purchases" to "Réduire les achats",
        "Show all {0} purchases" to "Voir les {0} achats",
        "Purchase fees" to "Frais d’achat",
        "Purchase breakdown" to "Détail de l’achat",

        // Explicit guest-to-account transfer review.
        "Transfer Guest Data" to "Transférer les données invité",
        "Review data saved on this device" to "Examiner les données de cet appareil",
        "Guest data" to "Données invité",
        "Review before transferring" to "Vérifier avant le transfert",
        "Nothing is uploaded until you select items and confirm. Your original guest data stays on this device." to
            "Aucun envoi avant votre sélection et confirmation. Vos données invité restent sur cet appareil.",
        "Destination account" to "Compte destinataire",
        "Server" to "Serveur",
        "Existing cloud investments and receipts are never silently replaced. Conflicts need your review." to
            "Les placements et réceptions du compte ne sont jamais remplacés sans examen. Les conflits nécessitent votre vérification.",
        "Preparing transfer review…" to "Préparation du transfert…",
        "No personal guest data on this device" to "Aucune donnée invité personnelle sur cet appareil",
        "Coupon receipts" to "Réceptions de coupons",
        "Original PDFs" to "PDF originaux",
        "Transferred previously to this account" to "Déjà transféré vers ce compte",
        "Marked received" to "Marqué reçu",
        "Select this receipt's bond first, or transfer that bond before retrying." to
            "Sélectionnez d’abord l’obligation liée, ou transférez-la avant de réessayer.",
        "Reimport this PDF in Guest Mode to verify its document type." to
            "Réimportez ce PDF en mode invité pour vérifier son type.",
        "View local PDF" to "Voir le PDF local",
        "Document date (from PDF)" to "Date du document (dans le PDF)",
        "YYYY-MM-DD · Check the original PDF" to "AAAA-MM-JJ · Vérifiez le PDF original",
        "Review financial details" to "Vérifier les données financières",
        "Saved to your account" to "Enregistré dans votre compte",
        "Already in your account · matched" to "Déjà dans votre compte · correspondance",
        "Transfer already acknowledged" to "Transfert déjà confirmé",
        "selected items" to "éléments sélectionnés",
        "Only selected originals are uploaded. A PDF is sent in full, including any other investments mentioned inside it. Unselected PDFs stay on this device." to
            "Seuls les originaux sélectionnés sont envoyés. Chaque PDF est envoyé en entier, y compris les autres placements qu’il mentionne. Les PDF non sélectionnés restent sur cet appareil.",
        "Automatic receipt markings remain automatic; they do not verify a bank payment. Original guest records are not deleted after transfer." to
            "Les réceptions automatiques restent automatiques et ne prouvent pas un versement bancaire. Les données invité ne sont pas supprimées après le transfert.",
        "I reviewed the selected data and consent to sending it to this account." to
            "J’ai vérifié les données sélectionnées et consens à leur envoi vers ce compte.",
        "Transfer selected data" to "Transférer la sélection",
        "Stop transfer" to "Arrêter le transfert",
        "Stopping does not undo items already saved. You can review and confirm a retry later." to
            "L’arrêt n’annule pas les éléments déjà enregistrés. Vous pourrez vérifier et confirmer une nouvelle tentative.",
        "Back to transfer review" to "Retour à la vérification",
        "The account service needs the migration update before data can be transferred." to
            "Le serveur doit être mis à jour avant de pouvoir transférer les données.",
        "Could not prepare the transfer. Check your signed-in account and retry. No guest data was uploaded." to
            "Préparation impossible. Vérifiez le compte connecté puis réessayez. Aucune donnée invité n’a été envoyée.",
        "Transfer this receipt's bond first." to "Transférez d’abord l’obligation liée à cette réception.",
        "A selected PDF has not finished transferring." to "Un PDF sélectionné n’a pas terminé son transfert.",
        "Review this item in Guest Mode and your account. No existing financial record was replaced." to
            "Vérifiez cet élément en mode invité et dans votre compte. Aucune donnée financière existante n’a été remplacée.",
        "Transfer stopped. Check the account and connection, then review and confirm a retry. Your original guest data is still on this device." to
            "Transfert arrêté. Vérifiez le compte et la connexion, puis confirmez une nouvelle tentative. Vos données invité sont toujours sur cet appareil.",
        "Review the selected guest data and confirm again." to
            "Vérifiez les données invité sélectionnées puis confirmez à nouveau.",
        "Could not open the protected local PDF. Unlock this device and retry." to
            "Impossible d’ouvrir le PDF local protégé. Déverrouillez cet appareil et réessayez.",
        "Last seen" to "Dernière activité",
        "Unknown device" to "Appareil inconnu",
        "iPhone / iPad" to "iPhone / iPad",
        "Times use your device’s time zone." to "Les heures utilisent le fuseau horaire de votre appareil.",
        "Cash & transactions" to "Trésorerie et opérations",
        "Sales, dividends, deposits and withdrawals" to "Ventes, dividendes, dépôts et retraits",
        "Encrypted backup" to "Sauvegarde chiffrée",
        "Back up or restore your private guest workspace" to "Sauvegarder ou restaurer votre espace invité privé",
        "Cash transactions" to "Opérations de trésorerie",
        "Recorded cash balance" to "Solde de trésorerie enregistré",
        "Dividends received" to "Dividendes reçus",
        "Realized gain / loss" to "Gain / perte réalisé(e)",
        "Add transaction" to "Ajouter une opération",
        "Deposit" to "Dépôt",
        "Withdrawal" to "Retrait",
        "Dividend" to "Dividende",
        "Share sale" to "Vente d’actions",
        "Choose the purchase this transaction belongs to." to "Choisissez l’achat auquel cette opération se rapporte.",
        "Date (YYYY-MM-DD)" to "Date (AAAA-MM-JJ)",
        "Shares sold" to "Actions vendues",
        "Sale price per share" to "Prix de vente par action",
        "Selling fees" to "Frais de vente",
        "Sale taxes" to "Taxes sur la vente",
        "Net dividend received" to "Dividende net reçu",
        "Note (optional)" to "Note (facultative)",
        "Review transaction" to "Vérifier l’opération",
        "Confirm transaction" to "Confirmer l’opération",
        "Save transaction" to "Enregistrer l’opération",
        "Remove transaction" to "Supprimer l’opération",
        "Remove transaction?" to "Supprimer cette opération ?",
        "Cash activity" to "Mouvements de trésorerie",
        "Cost allocated to this sale" to "Coût affecté à cette vente",
        "Record sale or dividend" to "Enregistrer une vente ou un dividende",
        "Shares remaining" to "Actions restantes",
        "Remaining acquisition cost" to "Coût d’acquisition restant",
        "Investment activity" to "Activité de l’investissement",
        "Purchased" to "Achat",
        "Document added" to "Document ajouté",
        "Coupon marked not received" to "Coupon marqué non reçu",
        "Coupon confirmed received" to "Coupon reçu et confirmé",
        "Official closing price" to "Cours de clôture officiel",
        "Market date" to "Date du marché",
        "Source: Rwanda Stock Exchange" to "Source : Rwanda Stock Exchange",
        "This is a saved quote, not a live trading price." to
            "Il s’agit d’un cours enregistré, pas d’un cours en direct.",
        "Confirmed coupon schedule" to "Échéancier des coupons confirmé",
        "Estimated coupon schedule · verify with your broker" to
            "Échéancier estimé · vérifiez auprès de votre courtier",
        "Your private guest backup" to "Votre sauvegarde privée en mode invité",
        "Backup password" to "Mot de passe de sauvegarde",
        "Confirm backup password (export)" to "Confirmer le mot de passe (export)",
        "Export encrypted backup" to "Exporter la sauvegarde chiffrée",
        "Select backup to restore" to "Choisir une sauvegarde à restaurer",
        "Replace guest workspace?" to "Remplacer l’espace invité ?",
        "Replace and restore" to "Remplacer et restaurer",
        "Backup restored." to "Sauvegarde restaurée.",
        "Encrypted backup saved." to "Sauvegarde chiffrée enregistrée.",
        "The backup passwords do not match." to "Les mots de passe ne correspondent pas.",
        "Use a backup password between 12 and 256 characters." to "Utilisez un mot de passe de 12 à 256 caractères.",
        "Wrong backup password or damaged backup. Your current data was not changed." to
            "Mot de passe incorrect ou sauvegarde endommagée. Vos données actuelles n’ont pas été modifiées.",
        "Choose a valid Inzira backup." to "Choisissez une sauvegard’Inzira valide.",
        "Loading complete purchase history…" to "Chargement de l’historique complet des achats…",
        "Cash activity is currently unavailable. Your investments remain available." to
            "Ces opérations nécessitent la mise à jour du serveur. Vos investissements restent accessibles.",
        "You cannot sell more shares than remain." to "Vous ne pouvez pas vendre plus d’actions qu’il n’en reste.",
        "Remove linked transactions before editing this purchase." to
            "Supprimez les opérations liées avant de modifier cet achat.",
        "Remove linked transactions before deleting this purchase." to
            "Supprimez les opérations liées avant de supprimer cet achat.",
        "Check the quantity, price and charges. You cannot sell more shares than remain." to
            "Vérifiez la quantité, le prix et les frais. Vous ne pouvez pas vendre plus d’actions qu’il n’en reste.",
        "Recorded cash includes deposits, withdrawals, dividends, sale proceeds, purchase costs and manually confirmed coupons. Add your opening funding and missing transactions to reconcile it with your broker. Automatic coupon markings are excluded." to
            "La trésorerie enregistrée inclut dépôts, retraits, dividendes, ventes, achats et coupons confirmés manuellement. Ajoutez le financement initial et les opérations manquantes pour rapprocher le solde de celui du courtier. Les marquages automatiques sont exclus.",
        "Purchase costs are allocated proportionally within the selected purchase. This is a portfolio record, not a tax calculation." to
            "Les frais d’achat sont répartis proportionnellement dans l’achat choisi. Il s’agit d’un suivi de portefeuille, pas d’un calcul fiscal.",
        "This corrects your ledger and recalculates the balance. Original purchases stay saved." to
            "Cette correction recalcule le solde. Les achats originaux restent enregistrés.",
        "Includes guest investments, cash transactions, coupon receipts and original PDFs. Choose a strong password you can keep safely. There is no password recovery. The encrypted file can be restored on Android or iPhone." to
            "Inclut les investissements invités, opérations, reçus de coupons et PDF originaux. Choisissez un mot de passe fort et conservez-le en lieu sûr. Il ne peut pas être récupéré. Le fichier chiffré peut être restauré sur Android ou iPhone.",
        "This replaces your current guest investments, transactions and PDFs with the selected backup. Account data on the server is unaffected. Export your current workspace first if you want to keep it." to
            "Cette restauration remplace les investissements, opérations et PDF de votre espace invité par la sauvegarde choisie. Le compte sur le serveur reste inchangé. Exportez d’abord votre espace actuel si vous souhaitez le conserver.",
        "Choose share purchase" to "Choisir un achat d’actions",
        "Cash activity could not be refreshed. Try again." to "Impossible d’actualiser les mouvements. Réessayez.",
        "Net sale proceeds" to "Produit net de la vente",
        "Record bid" to "Enregistrer une offre",
        "Increase amount" to "Augmenter le montant",
        "Decrease amount" to "Diminuer le montant",
        "No file needed" to "Aucun fichier requis",
        "Record the amount now. Confirm your allocation after BNR publishes results." to
            "Enregistrez le montant maintenant. Confirmez votre allocation après la publication des résultats de la BNR.",
        "This does not submit an application to BNR or your broker." to
            "Cela ne soumet pas de demande à la BNR ni à votre courtier.",
        "Add temporary purchase" to "Ajouter un achat provisoire",
        "Save bid" to "Enregistrer l’offre",
        "Bid amount (RWF)" to "Montant de l’offre (RWF)",
        "From the application form" to "Informations du formulaire",
        "Bid saved. Awaiting BNR results and allocation confirmation." to
            "Offre enregistrée. En attente des résultats de la BNR et de la confirmation d’attribution.",
        "Bids are unavailable for this form or the subscription window has closed." to
            "Les offres sont indisponibles pour ce formulaire ou la période de souscription est close.",
        "This subscription window is closed or its issuance month has not started." to
            "La souscription est close ou le mois de l’émission n’a pas encore commencé.",
        "The application form details could not be verified. Open the form or contact the owner." to
            "Les informations du formulaire n’ont pas pu être vérifiées. Ouvrez le formulaire ou contactez le propriétaire.",
        "Record your bid here. This does not submit it to BNR or your broker. It stays unconfirmed until results and your allocation are verified." to
            "Enregistrez votre offre ici. Elle n’est pas transmise à la BNR ni à votre courtier. Elle reste non confirmée jusqu’à la vérification des résultats et de votre attribution.",
        "The bid could not be verified. Refresh your portfolio before retrying." to
            "L’offre n’a pas pu être vérifiée. Actualisez votre portefeuille avant de réessayer.",
        "This bid identity is already in use." to "Cet identifiant d’offre est déjà utilisé.",
        "Bond reminder" to "Rappel obligataire",
        "Remind me about bonds" to "Me rappeler les obligations",
        "Get a phone alert when the form is available, and follow the subscription window on your Lock Screen where supported." to
            "Recevez une notification dès que le formulaire est disponible et suivez la souscription sur votre écran verrouillé, si votre téléphone le permet.",
        "Without a reminder, these updates appear only in the app." to
            "Sans rappel, ces informations apparaissent uniquement dans l’application.",
        "Phone notifications are unavailable in this build." to
            "Les notifications du téléphone sont indisponibles dans cette version.",
        "Live status is temporary and follows your phone’s settings. Confirm the closing time with your broker." to
            "Le suivi est temporaire et dépend des réglages de votre téléphone. Confirmez l’heure de clôture avec votre courtier.",
        "Bond reminders could not be loaded. Try again." to "Impossible de charger les rappels. Réessayez.",
        "Bond reminder could not be saved. Try again." to "Impossible d’enregistrer le rappel. Réessayez.",
        "Bond reminder saved" to "Rappel enregistré",
        "Bond reminder removed" to "Rappel supprimé",
        "Application form available" to "Formulaire disponible",
        "Set reminder for {0}" to "Activer le rappel pour {0}",
        "Remove reminder for {0}" to "Supprimer le rappel pour {0}",
        "Reminder on" to "Rappel activé",
        "Reminder off" to "Rappel désactivé",
        "Reminder removed." to "Rappel supprimé.",
        "Reminder saved. Phone alerts need setup." to "Rappel enregistré. Les notifications restent à configurer.",
        "Reminder saved. Enable phone notifications." to "Rappel enregistré. Activez les notifications du téléphone.",
        "Reminder saved. We’ll alert you when the form is ready." to
            "Rappel enregistré. Vous serez averti dès que le formulaire sera prêt.",
        "Set reminder" to "Activer le rappel",
        "Reminder set" to "Rappel activé",
        "Home screen widgets" to "Widgets de l’écran d’accueil",
        "What’s next · Small" to "À venir · Petit",
        "What’s next · Medium" to "À venir · Moyen",
        "One upcoming event · no amounts" to "Un événement à venir · sans montants",
        "Two upcoming events · no amounts" to "Deux événements à venir · sans montants",
        "Face value requested (RWF)" to "Valeur nominale demandée (RWF)",
        "Clean purchase cost" to "Coût hors intérêts courus",
        "Estimated accrued interest" to "Intérêts courus estimés",
        "Not published" to "Non publié",
        "Awaiting settlement terms" to "Conditions de règlement en attente",
        "Clean price is provisional. Final price and fees may differ." to
            "Le prix hors intérêts est provisoire. Le prix final et les frais peuvent varier.",
        "Final allocation and fees still require confirmation." to
            "L’allocation finale et les frais restent à confirmer.",
        "Accrued interest per RWF 100" to "Intérêts courus pour 100 RWF",
        "Clean price per RWF 100" to "Prix hors intérêts pour 100 RWF",
        "Application form terms" to "Conditions du formulaire",
        "Refresh form data" to "Actualiser les données du formulaire",
        "Only the owner can refresh application form data." to
            "Seul le propriétaire peut actualiser les données du formulaire.",
        "Choose a saved bond application form." to "Choisissez un formulaire obligataire enregistré.",
        "The refreshed form could not be verified. Try again." to
            "Les données actualisées n’ont pas pu être vérifiées. Réessayez.",
        "Form data refreshed." to "Données du formulaire actualisées.",
        "Form data refreshed. Reload your portfolio to update the estimates." to
            "Données actualisées. Rechargez votre portefeuille pour mettre à jour les estimations.",
        "Provisional clean price" to "Prix hors intérêts provisoire",
        "Accrued interest" to "Intérêts courus",
        "Review the saved purchase before updating it." to "Vérifiez l’achat enregistré avant de le mettre à jour.",
        "This purchase is no longer available. Refresh your portfolio." to
            "Cet achat n’est plus disponible. Actualisez votre portefeuille.",
        "This purchase changed. Review its contract again before updating." to
            "Cet achat a changé. Vérifiez à nouveau son contrat avant de le mettre à jour.",
        "The purchase update could not be verified. Refresh before trying again." to
            "La mise à jour de l’achat n’a pas pu être vérifiée. Actualisez avant de réessayer.",
        "Confirm the corrected purchase details." to "Confirmez les données corrigées de l’achat.",
        "Multiple matching purchases require review." to "Plusieurs achats correspondent. Vérifiez-les.",
        "Share purchase not found." to "Achat d’actions introuvable.",
        "A correction must use the same security and currency." to
            "Une correction doit concerner le même titre et la même devise.",
        "Share contract PDF not found." to "PDF du contrat d’actions introuvable.",
        "This purchase changed. Review its latest contract before updating." to
            "Cet achat a changé. Vérifiez son dernier contrat avant de le mettre à jour.",
        "Remove linked transactions before correcting this purchase." to
            "Retirez les opérations liées avant de corriger cet achat.",
        "Another purchase already uses these contract details. Review the duplicates before updating." to
            "Un autre achat utilise déjà ces données de contrat. Vérifiez les doublons avant la mise à jour.",
        "The saved contract PDF is unavailable. Refresh before updating." to
            "Le PDF du contrat enregistré n’est pas disponible. Actualisez avant la mise à jour.",
        "Choose the order this contract completes. The actual price and date may differ from your estimate." to
            "Choisissez la demande finalisée par ce contrat. Le prix et la date réels peuvent différer de votre estimation.",
        "Same company and quantity. Choose an earlier request to replace its estimate with the contract's actual date and price." to
            "Même société et même quantité. Choisissez une demande antérieure pour remplacer l’estimation par la date et le prix réels du contrat.",
        "Update an existing purchase" to "Mettre à jour un achat existant",
        "For a corrected contract, choose the original purchase. It will be updated and counted once." to
            "Pour un contrat corrigé, choisissez l’achat d’origine. Il sera mis à jour et compté une seule fois.",
        "This is a separate purchase" to "Il s’agit d’un autre achat",
        "Review changes" to "Vérifier les modifications",
        "The purchase details match. This attaches the selected contract." to
            "Les données de l’achat correspondent. Le contrat sélectionné sera joint.",
        "The previous PDF stays in Library. Purchases with recorded transactions cannot be corrected here." to
            "Le PDF précédent reste dans la bibliothèque. Les achats avec des opérations enregistrées ne peuvent pas être corrigés ici.",
        "This contract reference is already saved. Select the purchase to review it." to
            "Cette référence de contrat est déjà enregistrée. Sélectionnez l’achat pour le vérifier.",
        "Update existing purchase" to "Mettre à jour l’achat existant",
        "Contract reference" to "Référence du contrat",
    )
