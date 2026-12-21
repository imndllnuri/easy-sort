package com.easysort.core.talent;

/**
 * Yes/no flags packed 16 to a number. The desk menu sends one number per data slot, and a data
 * slot only carries 16 bits. Each number is packed alone, so any amount of flags works (a
 * {@code long} would wrap after 64 and a talent would switch another one on). No Minecraft code.
 */
public final class Words {

	private static final int BITS = 16;

	private Words() {
	}

	/** How many numbers {@code count} flags need. */
	public static int count(int count) {
		return (count + BITS - 1) / BITS;
	}

	/** Packs the flags: flag {@code i} is bit {@code i % 16} of number {@code i / 16}. */
	public static int[] pack(boolean[] flags) {
		int[] words = new int[count(flags.length)];
		for (int i = 0; i < flags.length; i++) {
			if (flags[i]) {
				words[i / BITS] |= 1 << i % BITS;
			}
		}
		return words;
	}

	/** Reads flag {@code index}. A number is read as 16 bits, however it was sent. */
	public static boolean get(int[] words, int index) {
		return (words[index / BITS] & 0xFFFF & 1 << index % BITS) != 0;
	}
}
