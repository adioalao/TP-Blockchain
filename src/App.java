import java.security.Security;
import java.util.ArrayList;
import java.util.Scanner;
import models.*;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import utils.StringUtil;

public class App {

    public static int level = 6;
    public static ArrayList<Bloc> blockchain = new ArrayList<>();
    public static ArrayList<Wallet> wallets = new ArrayList<>();
    static Scanner sc = new Scanner(System.in);
    // File d'attente : transactions acceptées mais pas encore dans un bloc.
    public static ArrayList<Transaction> enAttente = new ArrayList<>();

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

    // ---------- Actions du menu ----------

    static void ajouterBloc() {
        System.out.print("Contenu du bloc : ");
        String contenu = sc.nextLine();
        // Si la chaîne est vide, ce bloc est la genèse : previousHash = 64 zéros.
        String precedent = blockchain.isEmpty()
            ? "0".repeat(64)
            : blockchain.getLast().hash;
        addBloc(new Bloc(precedent, contenu));
    }

    static void afficherChaine() {
        if (blockchain.isEmpty()) {
            System.out.println("La chaîne est vide.");
            return;
        }
        for (Bloc bloc : blockchain) {
            System.out.println(bloc);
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
            System.out.println("Aucun wallet.");
            return;
        }
        for (int i = 0; i < wallets.size(); i++) {
            String cle = StringUtil.getStringFromKey(wallets.get(i).publicKey);
            // On affiche la FIN de la clé : le début est identique pour toutes les
            // clés de la même courbe, il ne permettrait pas de les distinguer.
            System.out.println(
                "Wallet " +
                    (i + 1) +
                    " : ..." +
                    cle.substring(cle.length() - 12)
            );
        }
    }

    static void testerSignature() {
        if (wallets.size() < 2) {
            System.out.println("Il faut au moins 2 wallets (action 5).");
            return;
        }

        // On affiche les wallets AVANT de poser les questions, sinon l'utilisateur
        // doit deviner les numéros disponibles.
        System.out.println("Wallets disponibles :");
        listerWallets();

        int a = lireEntier("Numéro du wallet émetteur : ");
        int b = lireEntier("Numéro du wallet destinataire : ");
        if (
            !numeroValide(a, wallets.size()) || !numeroValide(b, wallets.size())
        ) {
            System.out.println("Numéro invalide.");
            return;
        }
        float montant = lireDecimal("Montant : ");

        // new ArrayList<>() : inputs vides. On teste seulement la signature,
        // pas le traitement (processTransaction refuserait : aucun billet).
        Wallet emetteur = wallets.get(a - 1);
        Transaction t = new Transaction(
            emetteur.publicKey,
            wallets.get(b - 1).publicKey,
            montant,
            new ArrayList<>()
        );
        emetteur.signTransaction(t);
        System.out.println("Signature valide ? " + t.verifySignature()); // true attendu

        // On change le montant APRÈS la signature : le texte signé n'est plus le même.
        t.amount = montant + 1;
        System.out.println(
            "Après modification du montant : " + t.verifySignature()
        ); // false attendu
    }

    static void creerArgentInitial() {
        System.out.println("Pas encore implémenté.");
    }

    static void afficherSoldes() {
        System.out.println("Pas encore implémenté.");
    }

    static void envoyerFonds() {
        System.out.println("Pas encore implémenté.");
    }

    static void voirEnAttente() {
        System.out.println("Pas encore implémenté.");
    }

    static void minerBloc() {
        System.out.println("Pas encore implémenté.");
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
        System.out.println("8. Afficher la chaîne");
        System.out.println("9. Vérifier la chaîne");
        System.out.println("10. Falsifier un bloc");
        System.out.println("0. Quitter");
    }

    public static void main(String[] args) {
        // DOIT venir avant le premier new Wallet() : Wallet utilise le provider "BC".
        Security.addProvider(new BouncyCastleProvider());

        boolean continuer = true;
        while (continuer) {
            afficherMenu();
            int choix = lireEntier("Ton choix : ");
            switch (choix) {
                case 1 -> creerWallet();
                case 2 -> listerWallets();
                case 3 -> creerArgentInitial();
                case 4 -> afficherSoldes();
                case 5 -> envoyerFonds();
                case 6 -> voirEnAttente();
                case 7 -> minerBloc();
                case 8 -> afficherChaine();
                case 9 -> verifierChaine();
                case 10 -> falsifierBloc();
                case 0 -> continuer = false;
                default -> System.out.println("Choix inconnu.");
            }
        }
        System.out.println("Au revoir.");
    }
}
