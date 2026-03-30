package br.com.onebyone.auto4doc.service;

import br.com.onebyone.auto4doc.config.AwsS3Config;
import br.com.onebyone.auto4doc.db.entity.UsuarioEntity;
import br.com.onebyone.auto4doc.db.repository.UsuarioEmpresaEstabelecimentoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPermissaoRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioPorEmpresaRepository;
import br.com.onebyone.auto4doc.db.repository.UsuarioRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.mockito.Mockito.*;

class UsuarioServiceTest {
    final UsuarioEmpresaEstabelecimentoRepository usuarioEmpresaEstabelecimentoRepository = mock(UsuarioEmpresaEstabelecimentoRepository.class);
    final UsuarioPermissaoRepository usuarioPermissaoRepository = mock(UsuarioPermissaoRepository.class);
    final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    final UsuarioPorEmpresaRepository usuarioPorEmpresaRepository = mock(UsuarioPorEmpresaRepository.class);
    final EmailSenderService emailSenderService = mock(EmailSenderService.class);
    final DocumentService documentService = mock(DocumentService.class);
    final AwsS3Config awsS3Config = mock(AwsS3Config.class);

    private UsuarioService createUsuarioService() {
        return new UsuarioService(usuarioEmpresaEstabelecimentoRepository, usuarioPermissaoRepository, usuarioRepository, usuarioPorEmpresaRepository, emailSenderService, documentService, awsS3Config);
    }

    @Test
    void resetPasswordSuccess() throws Exception {
        final String email = "teste@1by1.com.br";
        UsuarioEntity stub = new UsuarioEntity();
        stub.setEmail(email);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(stub));
        UsuarioService usuarioService = createUsuarioService();
        usuarioService.resetPassword(email);
        Assertions.assertTrue(stub.isPrimeiroAcesso());
        verify(usuarioRepository).save(any());
        verify(emailSenderService).sendMessageUsingThymeleafTemplate(eq(stub.getEmail()), anyString(), anyString(), anyMap());
    }

    @Test()
    void resetPasswordFailure() {
        final String email = "teste@1by1.com.br";
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.empty());
        UsuarioService usuarioService = createUsuarioService();
        Assertions.assertThrows(Exception.class, () -> usuarioService.resetPassword(email));
    }
}