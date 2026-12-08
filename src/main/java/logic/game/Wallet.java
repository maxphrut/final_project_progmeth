package logic.game;

/**
 * The player's coins. The balance is private so it can only change
 * through earn and spend, which never let it go below zero.
 */
public class Wallet {

    private int coins;

    public Wallet(int startCoins) {
        if (startCoins < 0) {
            throw new IllegalArgumentException("Coins cannot be negative");
        }
        this.coins = startCoins;
    }

    public boolean canAfford(int cost) {
        return cost <= coins;
    }

    /** Takes the coins if there are enough. Returns false and changes nothing otherwise. */
    public boolean spend(int cost) {
        if (cost < 0 || !canAfford(cost)) {
            return false;
        }
        coins -= cost;
        return true;
    }

    public void earn(int amount) {
        if (amount > 0) {
            coins += amount;
        }
    }

    public int getCoins() {
        return coins;
    }
}
