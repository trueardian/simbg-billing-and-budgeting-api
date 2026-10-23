package apap.ti._6.simbg_2106638173_be.utils;

import java.util.Optional;

public final class IdGenerator {

	private IdGenerator() {
	}

	public static String nextId(String prefix, Optional<String> lastId) {
		int nextNumber = lastId
				.map(id -> Integer.parseInt(id.substring(prefix.length())) + 1)
				.orElse(1);

		return String.format("%s%04d", prefix, nextNumber);
	}

}
