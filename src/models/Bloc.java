package models;

import java.util.ArrayList;
import java.util.Date;
import utils.StringUtil;

public class Bloc {

    public String hash;
    public String previousHash;
    public ArrayList<Transaction> transactions = new ArrayList<>();
    private long timestamp;
    private int nonce;

    public Bloc(String previousHash) {
        this.previousHash = previousHash;
        this.timestamp = new Date().getTime() / 1000;
        this.hash = calculateHash();
    }

    public void addTransaction(Transaction t) {
        transactions.add(t);
    }

    public String calculateHash() {
        // Le hash du bloc dépend de ses transactions, via leurs identifiants
        String ids = "";
        for (Transaction t : transactions) {
            ids += t.transactionId;
        }
        return StringUtil.applySha256(
            previousHash +
                ids +
                Long.toString(timestamp) +
                Integer.toString(nonce)
        );
    }

    public void mining(int difficulty) {
        String target = "0".repeat(difficulty);

        // Recalcul INDISPENSABLE avant la boucle : le hash du constructeur ne
        // tient pas compte des transactions ajoutées depuis.
        hash = calculateHash();

        while (!hash.substring(0, difficulty).equals(target)) {
            nonce++;
            hash = calculateHash();
        }
        System.out.println("Bloc miné : " + hash);
    }

    @Override
    public String toString() {
        String s =
            "Bloc " +
            hash.substring(0, 15) +
            "... (précédent : " +
            previousHash.substring(0, 15) +
            "...)\n";
        s += "    * Transation de ce bloc : \n";
        for (Transaction t : transactions) {
            s +=
                "   - " +
                t.transactionId.substring(0, 15) +
                "... : " +
                t.amount +
                "\n";
        }
        return s;
    }
}
