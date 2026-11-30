package lp2.aventura.spring.config;

import java.util.Random;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JogoConfig {

    // Sorteios do jogo (ex.: ataque duplo do Goblin); nos testes dá para usar uma semente fixa
    @Bean
    public Random random() {
        return new Random();
    }
}
