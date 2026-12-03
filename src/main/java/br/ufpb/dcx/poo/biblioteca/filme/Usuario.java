package br.ufpb.dcx.poo.biblioteca.filme;

import java.io.Serializable;

import br.ufpb.dcx.poo.biblioteca.contrato.UsuarioView;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.OperacaoNaoPermitidaException;

public class Usuario implements Serializable {

    private final String matricula;
    private final String nome;
    private boolean ativo = true;

    public Usuario(String matricula, String nome) {
        this.matricula = matricula;
        this.nome = nome;
    }

    public String getMatricula() { return matricula; }
    public boolean estaAtivo() { return ativo; }

    public void desativar(int emprestimosAtivos) throws OperacaoNaoPermitidaException {
        if (!ativo) {
            return;
        }
        if (emprestimosAtivos >= 1) {
            throw new OperacaoNaoPermitidaException(
                    "Não é possível desativar um usuário com empréstimo ativo.");
        }
        ativo = false;
    }

    public void reativar() { ativo = true; }

    public UsuarioView paraView(int emprestimosAtivos) {
        return new UsuarioView(matricula, nome, ativo, emprestimosAtivos);
    }
}