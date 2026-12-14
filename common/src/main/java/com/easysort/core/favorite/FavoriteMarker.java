package com.easysort.core.favorite;

/** The small star drawn on a favorite slot, as a pixel pattern. */
public final class FavoriteMarker {

	public static final int SIZE = 5;

	private static final String[] ROWS = {
			"..#..",
			"#####",
			".###.",
			".###.",
			"#...#"};

	private FavoriteMarker() {
	}

	public static boolean isFilled(int x, int y) {
		return ROWS[y].charAt(x) == '#';
	}
}
