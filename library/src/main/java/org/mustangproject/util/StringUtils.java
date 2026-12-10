package org.mustangproject.util;

/**
 * string helpers
 */
public final class StringUtils {
	private StringUtils() { }

	/**
	 * @param str the string to check
	 * @return true if the string is null, empty or only whitespace
	 */
	public static boolean isBlank(String str) {
		return str == null || str.isBlank();
	}

	/**
	 * @param str the string to check
	 * @return true if the string contains other characters than whitespace
	 */
	public static boolean isNotBlank(String str) {
		return !isBlank(str);
	}
}
