package apap.ti._6.simbg_2106638173_be.utils;

import org.springframework.security.oauth2.jwt.Jwt;

public final class OperatorScope {

	private OperatorScope() {
	}

	public static String from(Jwt actor) {
		if (actor.getClaimAsString("role").equals("OPERATOR_SEKOLAH")) {
			return actor.getSubject();
		}
		return null;
	}

}
