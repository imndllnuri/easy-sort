package com.easysort.core.energy;

/** How much power a machine holds. */
public final class EnergyBuffer {

	private final int capacity;
	private int amount;

	public EnergyBuffer(int capacity) {
		this.capacity = capacity;
	}

	public int amount() {
		return amount;
	}

	public int capacity() {
		return capacity;
	}

	public int space() {
		return capacity - amount;
	}

	/** Clamped to what fits. */
	public void set(int value) {
		amount = Math.clamp(value, 0, capacity);
	}

	/** @return how much was taken in */
	public int receive(int offered) {
		int taken = Math.clamp(offered, 0, space());
		amount += taken;
		return taken;
	}

	/** @return how much was given out */
	public int extract(int wanted) {
		int given = Math.clamp(wanted, 0, amount);
		amount -= given;
		return given;
	}
}
