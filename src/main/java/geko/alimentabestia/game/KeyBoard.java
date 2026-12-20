package geko.alimentabestia.game;

import geko.alimentabestia.game.KeyChallenge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;

public final class KeyBoard {
    private static final int ALPHABET_SIZE = 26;
    private final KeyChallenge[] slots = new KeyChallenge[5];
    private final RandomSource random;
    private int nextTandaDelay;
    private int previousTandaLetters;
    private boolean dirty;

    KeyBoard(RandomSource random) {
        this.random = random;
    }

    private static int tandaSize(int elapsedTicks) {
        int extra = elapsedTicks / 600;
        return Math.min(5, 1 + extra);
    }

    void tick(int elapsedTicks) {
        if (!this.isEmpty()) {
            for (int i = 0; i < this.slots.length; ++i) {
                if (this.slots[i] == null || !this.slots[i].tick()) continue;
                this.retire(i);
            }
            return;
        }
        if (--this.nextTandaDelay <= 0) {
            this.spawnTanda(KeyBoard.tandaSize(elapsedTicks));
        }
    }

    float press(char letter, int sessionTick) {
        for (int i = 0; i < this.slots.length; ++i) {
            KeyChallenge challenge = this.slots[i];
            if (challenge == null || challenge.letter() != letter) continue;
            if (!challenge.press(sessionTick)) {
                return 0.0f;
            }
            this.dirty = true;
            if (challenge.isComplete()) {
                this.retire(i);
            }
            return 6.67f;
        }
        return 0.0f;
    }

    void clear() {
        for (int i = 0; i < this.slots.length; ++i) {
            if (this.slots[i] == null) continue;
            this.slots[i] = null;
            this.dirty = true;
        }
        this.nextTandaDelay = 0;
    }

    List<KeyChallenge> active() {
        ArrayList<KeyChallenge> out = new ArrayList<KeyChallenge>(5);
        for (KeyChallenge challenge : this.slots) {
            if (challenge == null) continue;
            out.add(challenge);
        }
        return out;
    }

    boolean isDirty() {
        return this.dirty;
    }

    void clearDirty() {
        this.dirty = false;
    }

    private boolean isEmpty() {
        for (KeyChallenge challenge : this.slots) {
            if (challenge == null) continue;
            return false;
        }
        return true;
    }

    private void retire(int slot) {
        this.slots[slot] = null;
        this.dirty = true;
        if (this.isEmpty()) {
            this.nextTandaDelay = 10;
        }
    }

    private void spawnTanda(int size) {
        for (int i = 0; i < size; ++i) {
            this.spawn(i);
        }
        int letters = 0;
        for (KeyChallenge challenge : this.slots) {
            if (challenge == null) continue;
            letters |= 1 << challenge.letter() - 97;
        }
        this.previousTandaLetters = letters;
    }

    private void spawn(int slot) {
        boolean[] letterTaken = new boolean[26];
        boolean[] cellTaken = new boolean[12];
        int freeLetters = 26;
        int freeCells = 12;
        for (int letter = 0; letter < 26; ++letter) {
            if ((this.previousTandaLetters & 1 << letter) == 0) continue;
            letterTaken[letter] = true;
            --freeLetters;
        }
        for (KeyChallenge challenge : this.slots) {
            if (challenge == null) continue;
            int letter = challenge.letter() - 97;
            if (!letterTaken[letter]) {
                letterTaken[letter] = true;
                --freeLetters;
            }
            if (cellTaken[challenge.cell()]) continue;
            cellTaken[challenge.cell()] = true;
            --freeCells;
        }
        if (freeLetters <= 0 || freeCells <= 0) {
            return;
        }
        int letter = this.pickFree(letterTaken, freeLetters);
        int cell = this.pickFree(cellTaken, freeCells);
        this.slots[slot] = new KeyChallenge((char)(97 + letter), cell, this.cellX(cell), this.cellY(cell));
        this.dirty = true;
    }

    private int pickFree(boolean[] taken, int free) {
        int pick = this.random.nextInt(free);
        for (int i = 0; i < taken.length; ++i) {
            if (taken[i] || pick-- != 0) continue;
            return i;
        }
        return 0;
    }

    private float cellX(int cell) {
        int col = cell % 4;
        float cellWidth = 0.19999999f;
        return 0.1f + cellWidth * ((float)col + this.jitter());
    }

    private float cellY(int cell) {
        int row = cell / 4;
        float cellHeight = 0.15333332f;
        return 0.3f + cellHeight * ((float)row + this.jitter());
    }

    private float jitter() {
        float margin = 0.19999999f;
        return margin + 0.6f * this.random.nextFloat();
    }
}

