package models;

import java.util.Date;
import utils.StringUtil;

public class Bloc {

    public String hash;
    public String previousHash;
    private String data;
    private long timestamp;
    private int nonce;

    @Override
    public String toString() {
        return StringUtil.getJson(this);
    }

    public Bloc(String previousHash, String payload) {
        this.previousHash = previousHash;
        this.data = payload;
        this.timestamp = new Date().getTime() / 1000;
        this.hash = calculateHash();
    }

    public String calculateHash() {
        return StringUtil.applySha256(
            previousHash +
                data +
                Long.toString(timestamp) +
                Integer.toString(nonce)
        );
    }

    public void mining(int difficulty) {
        String target = new String(new char[difficulty]).replace('\0', '0');

        while (!hash.substring(0, difficulty).equals(target)) {
            nonce++;
            hash = calculateHash();
        }

        System.out.println("Bloc miné : " + hash);
    }
}
