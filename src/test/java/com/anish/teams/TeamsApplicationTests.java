package com.anish.teams;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "teams.channel.webhook-url=http://localhost:0/webhook")
class TeamsApplicationTests {

	@Test
	void contextLoads() {
	}

}
