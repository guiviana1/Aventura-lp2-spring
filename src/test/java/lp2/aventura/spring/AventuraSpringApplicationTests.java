package lp2.aventura.spring;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "aventura.cli.enabled=false")
class AventuraSpringApplicationTests {

	@Test
	void contextLoads() {
	}

}
