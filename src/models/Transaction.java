package models;

import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.Date;
import utils.StringUtil;

public class Transaction {

    public String transactionId;
    public PublicKey sender;
    public PublicKey receiver;
    public float amount;
    public long timestamp;
    public byte[] signature;
    public ArrayList<TransactionOutput> outputs = new ArrayList<>();
    public ArrayList<TransactionInput> inputs = new ArrayList<>();

    public Transaction(
        PublicKey sender,
        PublicKey receiver,
        float amount,
        ArrayList<TransactionInput> inputs
    ) {
        this.sender = sender;
        this.receiver = receiver;
        this.amount = amount;
        this.inputs = inputs;
        this.timestamp = new Date().getTime() / 1000;
    }

    // ATTENTION : le texte signé ici doit être EXACTEMENT le même que dans
    // verifySignature(), même ordre, mêmes champs. Sinon la vérification échoue
    // alors que personne n'a triché.
    public void createSignature(PrivateKey privateKey) {
        String data =
            StringUtil.getStringFromKey(sender) +
            StringUtil.getStringFromKey(receiver) +
            Float.toString(amount) +
            Long.toString(timestamp);
        signature = StringUtil.applyECDSASig(privateKey, data);
    }

    // On vérifie avec la clé PUBLIQUE du sender
    public boolean verifySignature() {
        String data =
            StringUtil.getStringFromKey(sender) +
            StringUtil.getStringFromKey(receiver) +
            Float.toString(amount) +
            Long.toString(timestamp);
        return StringUtil.verifyECDSASig(sender, data, signature);
    }

    public float getTotalTransactionInput() {
        float somme = 0;
        for (TransactionInput i : inputs) {
            if (i.utxo == null) {
                continue; // billet non résolu : ignoré dans le total
            }
            somme = somme + i.utxo.amount;
        }
        return somme;
    }

    public String calculateHash() {
        return StringUtil.applySha256(
            StringUtil.getStringFromKey(sender) +
                StringUtil.getStringFromKey(receiver) +
                Float.toString(amount) +
                Long.toString(timestamp)
        );
    }

    public boolean processTransaction() {
        // On vérifie si c'est bien le sender qui a initié la transaction
        if (!verifySignature()) {
            System.out.println("Refusée : signature invalide");
            return false;
        }

        if (amount <= 0) {
            System.out.println("Refusée : montant invalide");
            return false;
        }

        // Vérification de chaque input (Eviter des doublons donc une double dépense)
        ArrayList<String> dejaVus = new ArrayList<>();
        for (TransactionInput i : inputs) {
            if (dejaVus.contains(i.transactionOutputId)) {
                System.out.println("Refusée : même billet utilisé deux fois");
                return false;
            }
            dejaVus.add(i.transactionOutputId);

            i.utxo = Ledger.UTXOs.get(i.transactionOutputId);
            if (i.utxo == null) {
                System.out.println(
                    "Refusée : billet introuvable ou déjà dépensé"
                );
                return false;
            }

            if (
                !StringUtil.getStringFromKey(i.utxo.reciepient).equals(
                    StringUtil.getStringFromKey(sender)
                )
            ) {
                System.out.println(
                    "Refusée : le billet n'appartient pas au sender"
                );
                return false;
            }
        }

        float total = getTotalTransactionInput();
        if (total < amount) {
            System.out.println("Refusée : fonds insuffisants");
            return false;
        }

        float reliquat = total - amount;
        transactionId = calculateHash();
        outputs.add(new TransactionOutput(receiver, amount, transactionId));

        // La monnaie revient au sender. Pas d'output si le reliquat vaut 0.
        if (reliquat > 0) {
            outputs.add(new TransactionOutput(sender, reliquat, transactionId));
        }

        for (TransactionInput i : inputs) {
            Ledger.UTXOs.remove(i.utxo.id);
        }

        for (TransactionOutput o : outputs) {
            Ledger.UTXOs.put(o.id, o);
        }
        return true;
    }
}
