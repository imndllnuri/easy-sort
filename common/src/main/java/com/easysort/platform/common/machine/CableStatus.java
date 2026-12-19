package com.easysort.platform.common.machine;

/**
 * What a cable end can tell the player about its line: whether it reaches anything, and if not,
 * that a pump is needed. See {@link CableNetwork#status}.
 *
 * @param near how many Push ends a Pull end reaches
 * @param far  how many more Push ends are joined but too far away
 */
public record CableStatus(Kind kind, int near, int far) {

	public enum Kind {
		/** The end is Off. */
		OFF,
		/** A Pull end that reaches every Push end joined to it. */
		PULL_OK,
		/** A Pull end that reaches some Push ends; others are too far. */
		PULL_PARTLY,
		/** A Pull end with Push ends joined, but none close enough: it needs a pump. */
		PULL_FAR,
		/** A Pull end with no Push end joined at all. */
		PULL_NONE,
		/** A Push end that a Pull end reaches. */
		PUSH_OK,
		/** A Push end with a Pull end joined, but too far away: it needs a pump. */
		PUSH_FAR,
		/** A Push end with no Pull end joined at all. */
		PUSH_NONE;

		public static Kind byOrdinal(int ordinal) {
			return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : OFF;
		}

		/** True when the line is too long and a pump would fix it. */
		public boolean needsPump() {
			return this == PULL_FAR || this == PULL_PARTLY || this == PUSH_FAR;
		}
	}
}
