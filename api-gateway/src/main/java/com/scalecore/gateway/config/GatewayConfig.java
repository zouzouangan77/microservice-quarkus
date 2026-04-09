package com.scalecore.gateway.config;

import io.smallrye.config.ConfigMapping;

@ConfigMapping(prefix = "gateway")
public interface GatewayConfig {

	Services services();

	interface Services {
		String auth();

		String user();

		String order();

		String product();
	}
}
