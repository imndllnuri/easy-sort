package com.easysort.core.action;

/**
 * Button icons as pixel patterns ('#' = filled), one character per GUI pixel.
 * Drawn by each platform's MiniButton. Patterns instead of font characters, so
 * they look the same with every language, font and resource pack.
 */
public enum ButtonIcon implements PixelIcon {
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
	DOUBLE_ARROW_UP(
			"...##...",
			"..####..",
			".##..##.",
			"........",
			"...##...",
			"..####..",
			".##..##.",
			"........"),
	DOUBLE_ARROW_DOWN(
			"........",
			".##..##.",
			"..####..",
			"...##...",
			"........",
			".##..##.",
			"..####..",
			"...##..."),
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
			"........"),
	DIGIT_1(
			"........",
			"...##...",
			"..###...",
			"...##...",
			"...##...",
			"...##...",
			"..####..",
			"........"),
	DIGIT_2(
			"........",
			".####...",
			".....#..",
			"..###...",
			".#......",
			".#......",
			".#####..",
			"........"),
	DIGIT_3(
			"........",
			".####...",
			".....#..",
			"..###...",
			".....#..",
			".....#..",
			".####...",
			"........"),
	DIGIT_4(
			"........",
			".#..#...",
			".#..#...",
			".#####..",
			"....#...",
			"....#...",
			"....#...",
			"........"),
	DIGIT_5(
			"........",
			".#####..",
			".#......",
			".####...",
			".....#..",
			".....#..",
			".####...",
			"........");

	/** Width and height of every icon, in GUI pixels. */
	public static final int SIZE = 8;

	private final String[] rows;

	ButtonIcon(String... rows) {
		this.rows = rows;
	}

	/** @param number 1 to 5 */
	public static ButtonIcon digit(int number) {
		return values()[DIGIT_1.ordinal() + number - 1];
	}

	@Override
	public boolean isFilled(int x, int y) {
		return rows[y].charAt(x) == '#';
	}
}
