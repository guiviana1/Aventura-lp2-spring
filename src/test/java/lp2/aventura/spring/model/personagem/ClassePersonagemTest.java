package lp2.aventura.spring.model.personagem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import lp2.aventura.spring.exception.AcaoInvalidaException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ClassePersonagem")
class ClassePersonagemTest {

    @ParameterizedTest(name = "\"{0}\" vira {1}")
    @CsvSource({"guerreiro, GUERREIRO", "GUERREIRO, GUERREIRO", "1, GUERREIRO", "mago, MAGO", "Mago, MAGO", "2, MAGO"})
    @DisplayName("converte texto em classe sem diferenciar maiúsculas")
    void converteTexto(String texto, ClassePersonagem esperada) {
        assertThat(ClassePersonagem.de(texto)).isEqualTo(esperada);
    }

    @Test
    @DisplayName("texto vazio ou nulo vira GUERREIRO")
    void vazioViraGuerreiro() {
        assertThat(ClassePersonagem.de(null)).isEqualTo(ClassePersonagem.GUERREIRO);
        assertThat(ClassePersonagem.de("  ")).isEqualTo(ClassePersonagem.GUERREIRO);
    }

    @Test
    @DisplayName("classe desconhecida lança AcaoInvalidaException")
    void classeInvalida() {
        assertThatThrownBy(() -> ClassePersonagem.de("ladino"))
            .isInstanceOf(AcaoInvalidaException.class)
            .hasMessage("Classe inválida: ladino. Use GUERREIRO ou MAGO.");
    }
}
