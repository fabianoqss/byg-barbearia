package br.com.byg.barbearia.seguranca.principal;

import br.com.byg.barbearia.seguranca.enums.Papel;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Getter
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer {

    private final Long id;
    private final String nome;
    private final String email;
    private final Papel papel;
    private String senha;

    public UsuarioAutenticado(Long id, String nome, String email, Papel papel, String senha) {
        this.id = Objects.requireNonNull(id);
        this.nome = Objects.requireNonNull(nome);
        this.email = Objects.requireNonNull(email);
        this.papel = Objects.requireNonNull(papel);
        this.senha = senha;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(papel.authority()));
    }

    @Override
    public String getPassword() {
        return senha;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public void eraseCredentials() {
        senha = null;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof UsuarioAutenticado usuario && papel == usuario.papel && id.equals(usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, papel);
    }

    @Override
    public String toString() {
        return "UsuarioAutenticado[id=" + id + ", papel=" + papel + "]";
    }
}
