package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.form.CadastroForm;
import br.edu.ifce.eventif.model.*;
import br.edu.ifce.eventif.repository.*;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {
    @Mock UsuarioRepository usuarios;
    @Mock PerfilRepository perfis;
    @Mock PasswordEncoder senhas;
    @Mock ApplicationEventPublisher eventos;
    UsuarioService service;
    CadastroForm cadastro;

    @BeforeEach
    void preparar() {
        service = new UsuarioService(usuarios, perfis, senhas, eventos);
        cadastro = new CadastroForm();
        cadastro.setNome("Aluna");
        cadastro.setEmail("  Ana@EVENTIF.tEst  ");
        cadastro.setSenha("Senha local de teste");
    }

    @Test
    void rejeitaEmailJaCadastradoSemDiferenciarCaixa() {
        when(usuarios.existsByEmailIgnoreCase("ana@eventif.test")).thenReturn(true);
        assertThatThrownBy(() -> service.cadastrar(cadastro))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("este e-mail");
        verify(usuarios, never()).saveAndFlush(any());
    }

    @Test
    void cadastraParticipanteComEmailCanonicoESenhaCodificada() {
        simularPerfilESenha();
        service.cadastrar(cadastro);
        var conta = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).saveAndFlush(conta.capture());
        assertThat(conta.getValue().getEmail()).isEqualTo("ana@eventif.test");
        assertThat(conta.getValue().getSenha()).isEqualTo("codificada");
        assertThat(conta.getValue().getPerfis()).extracting(Perfil::getNome).containsExactly(Perfil.PARTICIPANTE);
    }

    @Test
    void traduzConflitoDoIndiceUnicoDuranteCadastrosSimultaneos() {
        simularPerfilESenha();
        when(usuarios.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("unique"));
        assertThatThrownBy(() -> service.cadastrar(cadastro))
            .isInstanceOf(RegraNegocioException.class).hasMessageContaining("este e-mail");
    }

    private void simularPerfilESenha() {
        when(perfis.findByNome(Perfil.PARTICIPANTE)).thenReturn(Optional.of(new Perfil(Perfil.PARTICIPANTE)));
        when(senhas.encode(cadastro.getSenha())).thenReturn("codificada");
    }
}
