package com.easysort.core.action;

/** A square picture of {@link #SIZE} by {@link #SIZE} GUI pixels, drawn by each platform's button. */
public interface PixelIcon {

	/** Width and height of every icon, in GUI pixels. */
	int SIZE = 8;

	/** Whether the pixel at this place is painted. x and y go from 0 to SIZE - 1. */
	boolean isFilled(int x, int y);
}
