package com.queuezero.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "queuezero.simulation.enabled=false")
@Import(EmbeddedDatabaseConfig.class)
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
