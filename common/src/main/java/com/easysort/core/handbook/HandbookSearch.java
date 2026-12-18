package com.easysort.core.handbook;

import java.util.Locale;

/** A page matches when every searched word is somewhere in it. */
public final class HandbookSearch {

	private HandbookSearch() {
	}

	public static boolean matches(String query, String text) {
		String page = text.toLowerCase(Locale.ROOT);
		for (String word : query.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
			if (!page.contains(word)) {
				return false;
			}
		}
		return true;
	}
}
