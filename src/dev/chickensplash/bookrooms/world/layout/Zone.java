package dev.chickensplash.bookrooms.world.layout;

/** The zones: each sets a region's character on one level (see {@link Zones#zone}). */
public enum Zone {
    //            id                   title                width 1,2,3,4            loops rooms  plain,hall,ring,cross,ell        lower  oak   lantern
    STACKS("the_stacks", "The Stacks", new int[] {5, 45, 40, 10}, 0.06, 1, 3, new int[] {40, 15, 15, 15, 15}, 0.10, 0.12, 0.45),
    NARROWS("the_narrows", "The Narrows", new int[] {45, 40, 15, 0}, 0.02, 0, 1, new int[] {60, 0, 20, 10, 10}, 0.20, 0.12, 0.35),
    HALLS("the_halls", "The Halls", new int[] {0, 15, 40, 45}, 0.12, 2, 4, new int[] {20, 60, 10, 10, 0}, 0.05, 0.12, 0.60),
    READING_ROOMS("the_reading_rooms", "The Reading Rooms", new int[] {0, 40, 45, 15}, 0.08, 3, 6, new int[] {30, 10, 20, 20, 20}, 0.08, 0.20, 0.90),
    /** Like a mineshaft: tight, low and dark, hung with cobwebs round cave spider spawners. */
    WEBS("the_webs", "The Webs", new int[] {25, 50, 25, 0}, 0.10, 0, 1, new int[] {60, 0, 20, 10, 10}, 0.25, 0.45, 0.15);

    /** The Webs isn't rolled with the others: it comes in blobs laid over them (see {@link Webs#inWebs}). */
    static final int[] WEIGHTS = {40, 20, 20, 20};

    public final String id, title;
    final int[] widths, rooms;
    final double loops, lower, oak, lantern;
    final int minRooms, maxRooms;

    /**
     * @param lower chance a patch of corridor has its ceiling 1 or 2 lower (doubled for 1-wide corridors)
     * @param oak chance a patch at normal height has an oak ceiling (lowered ones always do)
     * @param lantern chance each lantern square has a lantern
     */
    Zone(String id, String title, int[] widths, double loops, int minRooms, int maxRooms, int[] rooms,
            double lower, double oak, double lantern) {
        this.id = id;
        this.title = title;
        this.widths = widths;
        this.loops = loops;
        this.minRooms = minRooms;
        this.maxRooms = maxRooms;
        this.rooms = rooms;
        this.lower = lower;
        this.oak = oak;
        this.lantern = lantern;
    }
}
