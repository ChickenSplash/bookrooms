package dev.chickensplash.bookrooms.world.layout;

/** Prints the nearest chiseled bookshelf, chest and enchanting table to 0, 0 (seed 12345), for in-game checks. */
public class Find {
    public static void main(String[] args) {
        long seed = 12345L;
        String[] names = {"lectern", "chest", "table"};
        int[][] best = new int[3][];
        for (int r = 0; r < 200; r++) {
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                    byte[] c = Layout.column(seed, x, z);
                    for (int y = 0; y < Layout.HEIGHT; y++) {
                        int k = Codes.isLectern(c[y]) ? 0 : Codes.isChest(c[y]) ? 1 : c[y] == Codes.ENCHANTING_TABLE ? 2 : -1;
                        if (k >= 0 && best[k] == null) best[k] = new int[] {x, y, z};
                    }
                }
            }
        }
        for (int k = 0; k < 3; k++) System.out.println(names[k] + " " + best[k][0] + " " + best[k][1] + " " + best[k][2]);
    }
}
