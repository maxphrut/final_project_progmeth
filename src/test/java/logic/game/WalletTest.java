package logic.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Coins must never go negative and must only change through earn and spend. */
class WalletTest {

    @Test
    void spendTakesCoinsWhenEnough() {
        Wallet w = new Wallet(50);
        assertTrue(w.spend(40));
        assertEquals(10, w.getCoins());
    }

    @Test
    void spendFailsAndKeepsCoinsWhenTooPoor() {
        Wallet w = new Wallet(39);
        assertFalse(w.spend(40));
        assertEquals(39, w.getCoins());
    }

    @Test
    void spendExactlyAllCoins() {
        Wallet w = new Wallet(40);
        assertTrue(w.spend(40));
        assertEquals(0, w.getCoins());
    }

    @Test
    void negativeAmountsAreIgnored() {
        Wallet w = new Wallet(10);
        assertFalse(w.spend(-5));
        w.earn(-5);
        assertEquals(10, w.getCoins());
    }

    @Test
    void negativeStartIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Wallet(-1));
    }
}
