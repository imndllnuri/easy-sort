package com.easysort.platform.common.machine;

import com.easysort.core.energy.EnergyBuffer;

/** A block entity of ours that holds power. */
public interface PowerHolder {

	EnergyBuffer power();

	/** True for machines that use power, false for those that make it. */
	boolean takesPower();
}
