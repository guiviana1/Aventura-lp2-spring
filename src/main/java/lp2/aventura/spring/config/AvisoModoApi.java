package lp2.aventura.spring.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

// No modo só API (aventura.cli.enabled=false) o log fica quieto; avisa onde a API está rodando
@Component
@ConditionalOnProperty(name = "aventura.cli.enabled", havingValue = "false")
public class AvisoModoApi {

    @EventListener(ApplicationReadyEvent.class)
    public void avisar(ApplicationReadyEvent evento) {
        Environment ambiente = evento.getApplicationContext().getEnvironment();
        String porta = ambiente.getProperty("local.server.port", ambiente.getProperty("server.port", "8080"));
        System.out.println("API REST rodando em http://localhost:" + porta + " (modo só API; Ctrl+C para parar)");
    }
}
