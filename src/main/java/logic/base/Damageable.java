package logic.base;

/**
 * Something a Pokemon can hit. Attacks only need this contract,
 * so a new kind of target works with every Pokemon without changing them.
 */
public interface Damageable {

    void takeDamage(int amount);

    boolean isDead();
}
