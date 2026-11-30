package lp2.aventura.spring.service;

import java.util.Random;

// Random previsível para os testes: sempre sorteia o mesmo número (limitado ao intervalo pedido)
class RandomFixo extends Random {
    private final int valor;

    RandomFixo(int valor) {
        this.valor = valor;
    }

    @Override
    public int nextInt(int limite) {
        return Math.min(valor, limite - 1);
    }

    // 99 de 100: o Goblin nunca acerta o ataque duplo
    static RandomFixo semAtaqueDuplo() {
        return new RandomFixo(99);
    }
}
