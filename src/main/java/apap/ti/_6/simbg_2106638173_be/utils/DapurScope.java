package apap.ti._6.simbg_2106638173_be.utils;

import org.springframework.security.oauth2.jwt.Jwt;

public final class DapurScope {

	private DapurScope() {
	}

	public static String from(Jwt actor) {
		if (actor.getClaimAsString("role").equals("KEPALA_SPPG")) {
			return actor.getClaimAsString("dapurId");
		}
		return null;
	}

}
