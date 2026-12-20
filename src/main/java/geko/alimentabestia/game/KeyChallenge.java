package geko.alimentabestia.game;

public final class KeyChallenge {
    private final char letter;
    private final int cell;
    private final float x;
    private final float y;
    private int presses;
    private int ticksLeft = 200;
    private int lastPressTick = -2;

    KeyChallenge(char letter, int cell, float x, float y) {
        this.letter = letter;
        this.cell = cell;
        this.x = x;
        this.y = y;
    }

    public char letter() {
        return this.letter;
    }

    public float x() {
        return this.x;
    }

    public float y() {
        return this.y;
    }

    int cell() {
        return this.cell;
    }

    boolean tick() {
        return --this.ticksLeft <= 0;
    }

    boolean press(int sessionTick) {
        if (sessionTick - this.lastPressTick < 2) {
            return false;
        }
        this.lastPressTick = sessionTick;
        ++this.presses;
        return true;
    }

    boolean isComplete() {
        return this.presses >= 10;
    }
}

