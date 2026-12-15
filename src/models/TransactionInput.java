package models;

public class TransactionInput {

    public String transactionOutputId;
    public TransactionOutput utxo;

    public TransactionInput(String transactionOutputId) {
        this.transactionOutputId = transactionOutputId;
    }

    public TransactionInput(
        String transactionOutputId,
        TransactionOutput utxo
    ) {
        this.transactionOutputId = transactionOutputId;
        this.utxo = utxo;
    }
}
