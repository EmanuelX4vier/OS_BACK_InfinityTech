package com.infinity.os;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Sobe o contexto completo e exige PostgreSQL + variáveis de ambiente (EMAIL_FU, SENHA_FU, JWT_SECRET...).
 * Desabilitado para que `mvn test` rode 100% em memória.
 */
@Disabled("Requer PostgreSQL e variáveis de ambiente; execute manualmente quando o banco estiver disponível.")
@SpringBootTest
class OSApplicationTests {

	@Test
	void contextLoads() {
	}

}
