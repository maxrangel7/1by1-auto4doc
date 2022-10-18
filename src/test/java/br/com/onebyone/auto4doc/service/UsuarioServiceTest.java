package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.MailConfig;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.UsuarioEmpresaEstabelecimentoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPermissaoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.Mockito.*;

class UsuarioServiceTest {
    final UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository = mock(UsuarioEmpresaEstabelecimentoRepository.class);
    final UsuarioPermissaoRepository usuarioPermissaoRepository = mock(UsuarioPermissaoRepository.class);
    final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    final MailConfig mailConfig = mock(MailConfig.class);

    @Test
    void resetPasswordSuccess() throws Exception {
        final String email = "teste@1by1.com.br";
        UsuarioEntity stub = new UsuarioEntity();
        stub.setEmail(email);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(stub));
        UsuarioService usuarioService = new UsuarioService(usuarioEmpresaEstabelecimentoRepository, usuarioPermissaoRepository, usuarioRepository, mailConfig);
        usuarioService.resetPassword(email);
        Assertions.assertTrue(stub.isPrimeiroAcesso());
        verify(usuarioRepository).save(any());
        verify(mailConfig).send(eq(stub.getEmail()), anyString(), anyString());
    }

    @Test()
    void resetPasswordFailure() {
        final String email = "teste@1by1.com.br";
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.empty());
        UsuarioService usuarioService = new UsuarioService(usuarioEmpresaEstabelecimentoRepository, usuarioPermissaoRepository, usuarioRepository, mailConfig);
        Assertions.assertThrows(Exception.class, () -> usuarioService.resetPassword(email));
    }
}