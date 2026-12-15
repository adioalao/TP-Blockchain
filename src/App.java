import java.security.PublicKey;
import java.security.Security;
import java.util.ArrayList;
import java.util.Scanner;
import models.Bloc;
import models.Ledger;
import models.Transaction;
import models.TransactionInput;
import models.TransactionOutput;
import models.Wallet;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import utils.OutputDisplay;
import utils.StringUtil;

public class App {

    public static int level = 4;
    public static ArrayList<Bloc> blockchain = new ArrayList<>();
    public static ArrayList<Wallet> wallets = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);
    // File d'attente : transactions acceptées mais pas encore dans un bloc.
    public static ArrayList<Transaction> enAttente = new ArrayList<>();

    // Wallet "source" : émetteur des transactions de genèse. Il n'est PAS dans
    // `wallets`, donc il n'apparaît pas dans les listes du menu.
    // Il est créé dans main(), pas ici : une initialisation à cet endroit
    // s'exécuterait AVANT Security.addProvider(...) et planterait (provider "BC").
    static Wallet coinbase;

    // ---------- Fonctions de lecture ----------

    static int lireEntier(String question) {
        while (true) {
            System.out.print(question);
            try {
                return Integer.parseInt(sc.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Ce n'est pas un nombre, recommence.");
            }
        }
    }

    static float lireDecimal(String question) {
        while (true) {
            System.out.print(question);
            try {
                // replace : on accepte "12,5" comme "12.5" (Float.parseFloat refuse la virgule)
                return Float.parseFloat(sc.nextLine().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Ce n'est pas un nombre, recommence.");
            }
        }
    }

    // L'utilisateur tape un numéro à partir de 1, la liste commence à 0.
    static boolean numeroValide(int n, int taille) {
        return n >= 1 && n <= taille;
    }

    // Demande un numéro de wallet et renvoie le wallet, ou null si le numéro est invalide.
    static Wallet lireWallet(String question) {
        int n = lireEntier(question);
        if (!numeroValide(n, wallets.size())) {
            System.out.println("Numéro invalide.");
            return null;
        }
        return wallets.get(n - 1);
    }

    // ---------- Partie I : blocs ----------

    public static void addBloc(Bloc bloc) {
        bloc.mining(level);
        blockchain.add(bloc);
    }

    public static boolean isChainValid() {
        for (int i = 0; i < blockchain.size(); i++) {
            Bloc current = blockchain.get(i);

            // 1. Le hash stocké = le hash recalculé ?
            if (!current.hash.equals(current.calculateHash())) {
                // (i + 1) : affichage seulement, l'indice réel reste i.
                System.out.println(
                    "Bloc " + (i + 1) + " : hash invalide (contenu modifié)"
                );
                return false;
            }

            // 2. Chaînage. Pas pour la genèse (i = 0) : pas de bloc précédent.
            if (i > 0) {
                Bloc previous = blockchain.get(i - 1);
                // current.previousHash = ce que le bloc DIT ; previous.hash = ce que le précédent EST.
                if (!current.previousHash.equals(previous.hash)) {
                    System.out.println(
                        "Bloc " + (i + 1) + " : previousHash ne correspond pas"
                    );
                    return false;
                }
            }

            // 3. Minage : le hash commence par `level` zéros ?
            if (!current.hash.substring(0, level).equals("0".repeat(level))) {
                System.out.println("Bloc " + (i + 1) + " : non miné");
                return false;
            }
        }
        return true;
    }

    // ---------- Actions : blocs et wallets ----------

    // Raccourcit un texte à n caractères au plus.
    // ATTENTION : substring(0, n) planterait sur un texte plus court que n. C'est
    // justement le cas de previousHash après falsifierBloc() : il vaut "triche" (6
    // caractères). C'est aussi pour ça qu'il ne faut plus utiliser substring(0, 15)
    // directement, ni dans App ni dans Bloc.toString().
    static String court(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n) + "...";
    }

    // Construit le tableau d'une liste de transactions (réutilisable partout).
    static String[][] tableauTransactions(ArrayList<Transaction> liste) {
        // + 1 : la ligne 0 est l'en-tête, pas une transaction.
        String[][] data = new String[liste.size() + 1][3];
        data[0][0] = "N°";
        data[0][1] = "Id";
        data[0][2] = "Montant";
        for (int i = 0; i < liste.size(); i++) {
            Transaction t = liste.get(i);
            data[i + 1][0] = String.valueOf(i + 1);
            data[i + 1][1] = court(t.transactionId, 15);
            data[i + 1][2] = String.valueOf(t.amount);
        }
        return data;
    }

    static void afficherChaine() {
        if (blockchain.isEmpty()) {
            System.out.println("La chaîne est vide.");
            return;
        }

        // 4 colonnes : numéro, hash, hash précédent, nombre de transactions.
        String[][] data = new String[blockchain.size() + 1][4];
        data[0][0] = "Bloc";
        data[0][1] = "Hash";
        data[0][2] = "Précédent";
        data[0][3] = "Nombres de transactions";
        for (int i = 0; i < blockchain.size(); i++) {
            Bloc b = blockchain.get(i);
            // Décalage : le bloc i est à la ligne i + 1 (la ligne 0 est l'en-tête).
            data[i + 1][0] = String.valueOf(i + 1); // affichage à partir de 1
            data[i + 1][1] = court(b.hash, 15);
            data[i + 1][2] = court(b.previousHash, 15);
            data[i + 1][3] = String.valueOf(b.transactions.size());
        }
        OutputDisplay.displayTableau(data);

        // Le détail de chaque bloc, sous le tableau principal.
        for (int i = 0; i < blockchain.size(); i++) {
            Bloc b = blockchain.get(i);
            // Un bloc sans transaction donnerait un tableau avec seulement l'en-tête.
            if (b.transactions.isEmpty()) {
                continue;
            }
            System.out.println("\nTransactions du bloc " + (i + 1) + " :");
            OutputDisplay.displayTableau(tableauTransactions(b.transactions));
        }
    }

    static void verifierChaine() {
        System.out.println("Blockchain valide ? " + isChainValid());
    }

    static void falsifierBloc() {
        if (blockchain.isEmpty()) {
            System.out.println("Aucun bloc à falsifier.");
            return;
        }
        int n = lireEntier("Numéro du bloc à falsifier (1 = genèse) : ");
        if (!numeroValide(n, blockchain.size())) {
            System.out.println("Numéro invalide.");
            return;
        }
        // ATTENTION : la falsification est définitive. isChainValid() restera false
        // pour la suite du programme (il n'y a pas d'action "réparer").
        blockchain.get(n - 1).previousHash = "triche";
        System.out.println("Bloc " + n + " falsifié.");
    }

    static void creerWallet() {
        wallets.add(new Wallet());
        System.out.println("Wallet " + wallets.size() + " créé.");
    }

    static void listerWallets() {
        if (wallets.isEmpty()) {
            System.out.println("Aucun wallet (action 1).");
            return;
        }

        // + 1 : la première ligne (indice 0) est l'en-tête, pas un wallet.
        // 2 : deux colonnes, le numéro et la fin de la clé.
        String[][] data = new String[wallets.size() + 1][2];
        data[0][0] = "Wallet";
        data[0][1] = "Clé (fin)";

        for (int i = 0; i < wallets.size(); i++) {
            String cle = StringUtil.getStringFromKey(wallets.get(i).publicKey);

            // Décalage : le wallet i du programme est à la ligne i + 1 du tableau,
            // car la ligne 0 est l'en-tête.
            data[i + 1][0] = String.valueOf(i + 1); // numéro affiché : à partir de 1
            // On affiche la FIN de la clé : le début est identique pour toutes les
            // clés de la même courbe, il ne permettrait pas de les distinguer.
            // data[i + 1][1] = "..." + cle.substring(cle.length() - 12);
            data[i + 1][1] = cle;
        }

        OutputDisplay.displayTableau(data);
    }

    // ---------- Actions : argent, soldes, envois ----------

    // Vrai si `destinataire` a déjà reçu une genèse, minée ou en attente.
    static boolean aDejaRecuGenese(PublicKey destinataire) {
        // 1. Les genèses en attente.
        for (Transaction t : enAttente) {
            if (estGeneseDe(t, destinataire)) {
                return true;
            }
        }
        // 2. Les genèses déjà rangées dans un bloc. On doit regarder DANS la chaîne :
        // après le minage, enAttente est vidée, donc elle ne se souvient plus de rien.
        for (Bloc bloc : blockchain) {
            for (Transaction t : bloc.transactions) {
                if (estGeneseDe(t, destinataire)) {
                    return true;
                }
            }
        }
        return false;
    }

    // Une genèse = émise par coinbase. On vérifie aussi le destinataire.
    static boolean estGeneseDe(Transaction t, PublicKey destinataire) {
        return (
            t.sender.equals(coinbase.publicKey) &&
            t.receiver.equals(destinataire)
        );
    }

    // Genèse : crée de l'argent à partir de rien, au profit de `destinataire`.
    static void creerArgentInitial(PublicKey destinataire, float montant) {
        if (montant <= 0) {
            System.out.println("Montant invalide.");
            return;
        }

        // Refus AVANT toute création : si on refusait après, le billet serait déjà
        // dans Ledger.UTXOs et l'argent existerait quand même.
        if (aDejaRecuGenese(destinataire)) {
            System.out.println("Ce wallet a déjà reçu de l'argent initial.");
            return;
        }

        Transaction genese = new Transaction(
            coinbase.publicKey,
            destinataire,
            montant,
            new ArrayList<>()
        );
        coinbase.signTransaction(genese);

        genese.transactionId = genese.calculateHash();
        TransactionOutput billet = new TransactionOutput(
            destinataire,
            montant,
            genese.transactionId
        );
        genese.outputs.add(billet);

        Ledger.UTXOs.put(billet.id, billet);
        enAttente.add(genese);
        System.out.println("Argent initial créé. Valeur : " + montant);
    }

    // Renvoie le solde au lieu de l'afficher, pour pouvoir le réutiliser.
    static float calculerSolde(PublicKey pubkey) {
        float somme = 0;
        for (TransactionOutput t : Ledger.UTXOs.values()) {
            if (t.reciepient.equals(pubkey)) {
                somme += t.amount;
            }
        }
        return somme;
    }

    static void afficherSoldes() {
        if (wallets.isEmpty()) {
            System.out.println("Aucun wallet (action 1).");
            return;
        }
        String[][] data = new String[wallets.size() + 1][2];
        data[0][0] = "Wallet";
        data[0][1] = "Solde";
        for (int i = 0; i < wallets.size(); i++) {
            String cle = Float.toString(
                calculerSolde(wallets.get(i).publicKey)
            );

            // Décalage : le wallet i du programme est à la ligne i + 1 du tableau,
            // car la ligne 0 est l'en-tête.
            data[i + 1][0] = String.valueOf(i + 1); // numéro affiché : à partir de 1
            // On affiche la FIN de la clé : le début est identique pour toutes les
            // clés de la même courbe, il ne permettrait pas de les distinguer.
            // data[i + 1][1] = "..." + cle.substring(cle.length() - 12);
            data[i + 1][1] = cle;
        }

        OutputDisplay.displayTableau(data);
    }

    static void envoyerFonds(
        Wallet senderWallet,
        PublicKey receiver,
        float amount
    ) {
        ArrayList<TransactionInput> inputs = new ArrayList<>();
        for (TransactionOutput current : Ledger.UTXOs.values()) {
            if (current.reciepient.equals(senderWallet.publicKey)) {
                inputs.add(new TransactionInput(current.id));
            }
        }

        Transaction transac = new Transaction(
            senderWallet.publicKey,
            receiver,
            amount,
            inputs
        );
        senderWallet.signTransaction(transac);

        if (transac.processTransaction()) {
            enAttente.add(transac); // ajout au transaction traitée mais non miner
            System.out.println(
                "Envoi de " + amount + " effectué (en attente de minage)"
            );
        } else {
            System.out.println("Erreur lors de l'envoi");
        }
    }

    static void voirEnAttente() {
        if (enAttente.isEmpty()) {
            System.out.println("Aucune transaction en attente.");
            return;
        }
        OutputDisplay.displayTableau(tableauTransactions(enAttente));
    }

    static void minerBloc() {
        if (enAttente.isEmpty()) {
            System.out.println("Aucune transaction en attente.");
            return;
        }

        String precedent = blockchain.isEmpty()
            ? "0".repeat(64)
            : blockchain.getLast().hash;

        Bloc bloc = new Bloc(precedent);
        for (Transaction t : enAttente) {
            bloc.addTransaction(t);
        }

        // addBloc() mine PUIS ajoute à la chaîne (dans cet ordre).
        addBloc(bloc);

        // On vide la file APRÈS le minage. Le bloc a sa propre liste : vider
        // enAttente ne retire rien du bloc. Sans ce vidage, les mêmes transactions
        // seraient rangées une deuxième fois dans le bloc suivant.
        int nombre = bloc.transactions.size();
        enAttente.clear();
        System.out.println("Bloc ajouté avec " + nombre + " transaction(s).");
    }

    // ---------- Actions du menu qui demandent des saisies ----------

    static void menuCreerArgentInitial() {
        if (wallets.isEmpty()) {
            System.out.println("Aucun wallet (action 1).");
            return;
        }
        listerWallets();
        Wallet w = lireWallet("Wallet qui reçoit l'argent : ");
        if (w == null) {
            return;
        }
        float montant = lireDecimal("Montant : ");
        creerArgentInitial(w.publicKey, montant);
    }

    static void menuEnvoyerFonds() {
        if (wallets.size() < 2) {
            System.out.println("Il faut au moins 2 wallets (action 1).");
            return;
        }
        System.out.println("Wallets disponibles :");
        afficherSoldes();
        Wallet emetteur = lireWallet("Numéro du wallet émetteur : ");
        if (emetteur == null) {
            return;
        }
        Wallet destinataire = lireWallet("Numéro du wallet destinataire : ");
        if (destinataire == null) {
            return;
        }

        if (emetteur == destinataire) {
            System.out.println(
                "L'émetteur et le destinataire sont identiques."
            );
            return;
        }
        float montant = lireDecimal("Montant : ");
        envoyerFonds(emetteur, destinataire.publicKey, montant);
    }

    // ---------- Menu ----------

    static void afficherMenu() {
        System.out.println("\n===== MENU =====");
        System.out.println("1. Créer un wallet");
        System.out.println("2. Lister les wallets");
        System.out.println("3. Créer l'argent initial (genèse)");
        System.out.println("4. Afficher les soldes");
        System.out.println("5. Envoyer des fonds");
        System.out.println("6. Voir les transactions en attente");
        System.out.println("7. Miner un bloc");
        System.out.println("8. Afficher la chaîne de bloc");
        System.out.println("9. Vérifier la chaîne de bloc");
        System.out.println("10. Falsifier un bloc");
        System.out.println("0. Quitter");
    }

    public static void main(String[] args) {
        // DOIT venir avant le premier new Wallet() : Wallet utilise le provider "BC".
        Security.addProvider(new BouncyCastleProvider());
        coinbase = new Wallet();

        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            int choix = lireEntier("Ton choix : ");
            switch (choix) {
                case 1 -> creerWallet();
                case 2 -> listerWallets();
                case 3 -> menuCreerArgentInitial();
                case 4 -> afficherSoldes();
                case 5 -> menuEnvoyerFonds();
                case 6 -> voirEnAttente();
                case 7 -> minerBloc();
                case 8 -> afficherChaine();
                case 9 -> verifierChaine();
                case 10 -> falsifierBloc();
                case 0 -> continuer = false;
                default -> System.out.println("Choix inconnu.");
            }
        }
        System.out.println("\n\nAu revoir  !!!.");
    }
}
