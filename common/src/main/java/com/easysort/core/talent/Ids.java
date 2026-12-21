package com.easysort.core.talent;

import java.util.regex.Pattern;

/**
 * Ids look like {@code modid:name}. Easy Sort's own are {@code easysort:quick_stack}.
 * Versions before the API saved them without the mod id ({@code quick_stack}); those are
 * read as {@code easysort:...}, so old worlds still load. No Minecraft code.
 */
public final class Ids {

	/** The namespace of everything Easy Sort adds itself. It is also the namespace of its items. */
	public static final String BUILT_IN = "easysort";

	/** The start of Easy Sort's own language keys, as in {@code easy-sort.talent.quick_stack}. */
	public static final String BUILT_IN_LANG = "easy-sort";

	private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
	private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

	/**
	 * The add-ons that took over a part Easy Sort used to have. Their blocks and items keep the old
	 * {@code easysort:} ids, because that is how old worlds saved them.
	 */
	private static final java.util.Set<String> TAKEN_OVER = java.util.Set.of(
			"easy_sort_cables", "easy_sort_power", "easy_sort_machines");

	private Ids() {
	}

	/** True for the add-ons that took over a part of Easy Sort (see {@code EasySortRegistrar#legacyContent}). */
	public static boolean mayUseBuiltIn(String modId) {
		return TAKEN_OVER.contains(modId);
	}

	/** Adds {@code easysort:} to an id that has no mod id. Ids that have one are kept as they are. */
	public static String full(String id) {
		return id.indexOf(':') < 0 ? BUILT_IN + ":" + id : id;
	}

	/**
	 * The id as it is written in a save. Easy Sort's own are written without the mod id, as every
	 * earlier version did, so a world saved now can still be opened by an older version. Ids from
	 * mods keep their mod id.
	 */
	public static String forSave(String fullId) {
		return namespace(fullId).equals(BUILT_IN) ? path(fullId) : fullId;
	}

	public static String namespace(String fullId) {
		return fullId.substring(0, fullId.indexOf(':'));
	}

	public static String path(String fullId) {
		return fullId.substring(fullId.indexOf(':') + 1);
	}

	/** Start of the language keys of a mod: Easy Sort's own keep their old {@code easy-sort} start. */
	public static String langPrefix(String namespace) {
		return namespace.equals(BUILT_IN) ? BUILT_IN_LANG : namespace;
	}

	/**
	 * Checks an id that a mod gives us: it must be {@code modid:name} with lower case letters,
	 * digits, and {@code _ . -} (and {@code /} in the name). Returns the id.
	 */
	public static String require(String kind, String id) {
		check(kind, id);
		if (namespace(id).equals(BUILT_IN)) {
			throw new IllegalArgumentException("The " + kind + " id '" + id + "' uses '" + BUILT_IN
					+ "', which belongs to Easy Sort. Use your own mod id.");
		}
		return id;
	}

	private static void check(String kind, String id) {
		int colon = id == null ? -1 : id.indexOf(':');
		if (colon <= 0 || colon == id.length() - 1 || !NAMESPACE.matcher(id.substring(0, colon)).matches()
				|| !PATH.matcher(id.substring(colon + 1)).matches()) {
			throw new IllegalArgumentException("The " + kind + " id '" + id + "' must look like 'modid:name' "
					+ "(lower case letters, digits, '_', '.', '-').");
		}
	}
}
