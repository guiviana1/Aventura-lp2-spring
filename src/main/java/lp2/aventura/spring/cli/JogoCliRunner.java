package lp2.aventura.spring.cli;

import java.nio.charset.Charset;
import lp2.aventura.spring.service.JogoService;
import lp2.aventura.spring.service.MapaService;
import lp2.aventura.spring.service.PersonagemService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

// Abre o jogo no terminal assim que a aplicação sobe (desligue com aventura.cli.enabled=false)
@Component
@ConditionalOnProperty(name = "aventura.cli.enabled", havingValue = "true", matchIfMissing = true)
public class JogoCliRunner implements CommandLineRunner {
    private final JogoService jogoService;
    private final PersonagemService personagemService;
    private final MapaService mapaService;
    private final ApplicationContext contexto;
    private final Environment ambiente;

    public JogoCliRunner(JogoService jogoService, PersonagemService personagemService, MapaService mapaService,
                         ApplicationContext contexto, Environment ambiente) {
        this.jogoService = jogoService;
        this.personagemService = personagemService;
        this.mapaService = mapaService;
        this.contexto = contexto;
        this.ambiente = ambiente;
    }

    @Override
    public void run(String... args) {
        // Thread própria: a inicialização do Spring termina e a API REST atende enquanto se joga
        Thread terminal = new Thread(this::jogarNoTerminal, "aventura-cli");
        terminal.start();
    }

    private void jogarNoTerminal() {
        String porta = ambiente.getProperty("local.server.port", ambiente.getProperty("server.port", "8080"));
        String url = "http://localhost:" + porta;
        System.out.println("API REST rodando em " + url + " (terminal e API compartilham as mesmas partidas)");

        // Lê o teclado na codificação do console (no Windows, cp850/cp1252), não sempre em UTF-8
        Charset charset = System.console() != null ? System.console().charset() : Charset.defaultCharset();
        ConsoleJogo console = new ConsoleJogo(jogoService, personagemService, mapaService, System.in, System.out, url,
            charset);
        console.executar();

        if (console.isEncerradoPeloJogador()) {
            System.exit(SpringApplication.exit(contexto));
        }
        System.out.println("O jogo no terminal foi encerrado, mas a API REST continua em " + url
            + ". Use Ctrl+C para parar o servidor.");
    }
}
