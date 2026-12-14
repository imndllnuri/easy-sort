package com.easysort.core.action;

/**
 * Button icons as pixel patterns ('#' = filled), one character per GUI pixel.
 * Drawn by each platform's MiniButton. Patterns instead of font characters, so
 * they look the same with every language, font and resource pack.
 */
public enum ButtonIcon {
	EQUALS(
			"........",
			"........",
			".######.",
			"........",
			"........",
			".######.",
			"........",
			"........"),
	ARROW_UP(
			"........",
			"...##...",
			"..####..",
			".######.",
			"...##...",
			"...##...",
			"...##...",
			"........"),
	ARROW_DOWN(
			"........",
			"...##...",
			"...##...",
			"...##...",
			".######.",
			"..####..",
			"...##...",
			"........"),
	GEAR(
			"...##...",
			".#.##.#.",
			"..####..",
			"###..###",
			"###..###",
			"..####..",
			".#.##.#.",
			"...##..."),
	STAR(
			"...##...",
			"...##...",
			"########",
			".######.",
			"..####..",
			".######.",
			".##..##.",
			"........");

	/** Width and height of every icon, in GUI pixels. */
	public static final int SIZE = 8;

	private final String[] rows;

	ButtonIcon(String... rows) {
		this.rows = rows;
	}

	public boolean isFilled(int x, int y) {
		return rows[y].charAt(x) == '#';
	}
}
