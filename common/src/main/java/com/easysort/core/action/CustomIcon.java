package com.easysort.core.action;

/** An icon an add-on draws itself: eight rows of eight characters, '#' is painted, anything else is not. */
public final class CustomIcon implements PixelIcon {

	private final String[] rows;

	private CustomIcon(String[] rows) {
		this.rows = rows;
	}

	/**
	 * @param rows exactly {@link #SIZE} rows, each exactly {@link #SIZE} characters
	 * @throws IllegalArgumentException if the picture has the wrong size
	 */
	public static CustomIcon of(String... rows) {
		if (rows == null || rows.length != SIZE) {
			throw new IllegalArgumentException("An icon needs exactly " + SIZE + " rows.");
		}
		for (int i = 0; i < SIZE; i++) {
			if (rows[i] == null || rows[i].length() != SIZE) {
				throw new IllegalArgumentException("Icon row " + (i + 1) + " needs exactly " + SIZE + " characters.");
			}
		}
		return new CustomIcon(rows.clone());
	}

	@Override
	public boolean isFilled(int x, int y) {
		return rows[y].charAt(x) == '#';
	}
}
