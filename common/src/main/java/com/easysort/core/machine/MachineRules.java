package com.easysort.core.machine;

/** The machines' numbers, in one place. See MACHINES_PLAN.md. */
public final class MachineRules {

	public static final int ORGANISER_CAPACITY = 10_000;
	public static final int POWER_PER_STACK = 100;
	/** How many stacks the organiser moves at most, once a second. */
	public static final int STACKS_PER_RUN = 8;
	public static final int MAX_LINKS = 16;
	public static final int LINK_RANGE = 16;
	public static final int IGNORE_SLOTS = 5;

	private MachineRules() {
	}
}
