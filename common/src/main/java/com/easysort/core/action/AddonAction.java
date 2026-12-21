package com.easysort.core.action;

import com.easysort.core.talent.Ids;
import com.easysort.core.talent.Registry;
import com.easysort.core.talent.Talent;

import java.util.List;

/**
 * A button and key an add-on adds. The id is "modid:name". Add-ons can only add; the nine
 * built-in actions stay in {@link EasySortAction}.
 *
 * <p>Names for the language file: key "key.modid.name", button "modid.button.name".
 */
public final class AddonAction implements ActionInfo {

	private static final Registry<AddonAction> REGISTRY = new Registry<>("action");

	private final String id;
	private final PixelIcon icon;
	private final Talent talent;
	private final boolean needsContainer;
	private final boolean inGame;
	private final int index;

	private AddonAction(String id, PixelIcon icon, Talent talent, boolean needsContainer, boolean inGame) {
		this.inGame = inGame;
		this.id = id;
		this.icon = icon;
		this.talent = talent;
		this.needsContainer = needsContainer;
		this.index = REGISTRY.add(id, this);
	}

	/** @param talent the talent this needs, or null for everyone */
	public static AddonAction of(String id, PixelIcon icon, Talent talent, boolean needsContainer) {
		return of(id, icon, talent, needsContainer, false);
	}

	/** @param inGame true if the key also works while playing, with no screen open */
	public static AddonAction of(String id, PixelIcon icon, Talent talent, boolean needsContainer, boolean inGame) {
		Ids.require("action", id);
		if (icon == null) {
			throw new IllegalArgumentException("Action '" + id + "' needs an icon.");
		}
		if (inGame && needsContainer) {
			throw new IllegalArgumentException("Action '" + id + "' cannot need a container and work in the game at once.");
		}
		return new AddonAction(id, icon, talent, needsContainer, inGame);
	}

	/** True if the key also works while playing, with no screen open. */
	public boolean inGame() {
		return inGame;
	}

	public String id() {
		return id;
	}

	/** Position in the list of all add-on actions, in the order they were added. */
	public int index() {
		return index;
	}

	public static AddonAction byId(String id) {
		return REGISTRY.get(id);
	}

	public static List<AddonAction> all() {
		return REGISTRY.all();
	}

	/** Called by {@code TalentRegistry.freezeAll()} only. */
	public static void freeze() {
		REGISTRY.freeze();
	}

	public static boolean isFrozen() {
		return REGISTRY.isFrozen();
	}

	@Override
	public String keyTranslationKey() {
		return "key." + Ids.namespace(id) + "." + Ids.path(id);
	}

	@Override
	public String buttonTranslationKey() {
		return Ids.namespace(id) + ".button." + Ids.path(id);
	}

	@Override
	public PixelIcon icon() {
		return icon;
	}

	@Override
	public Talent talent() {
		return talent;
	}

	@Override
	public boolean needsContainer() {
		return needsContainer;
	}
}
