//package br.com.onebyone.auto4doc.messaging;
//
//import br.com.onebyone.auto4doc.db.entity.*;
//import br.com.onebyone.auto4doc.db.model.UploadStatus;
//import br.com.onebyone.auto4doc.db.repository.EmpresaEstabelecimentoPrestadorRepository;
//import br.com.onebyone.auto4doc.messaging.nfse.handler.AvailableCities;
//import br.com.onebyone.auto4doc.service.*;
//import org.junit.jupiter.api.Test;
//import org.mockito.ArgumentCaptor;
//
//import java.time.LocalDateTime;
//import java.time.format.DateTimeFormatter;
//import java.util.List;
//import java.util.Optional;
//import java.util.UUID;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//public class TextractHandlerTest {
//    private final PrestadorService prestadorService = mock(PrestadorService.class);
//    private final EstabelecimentoService estabelecimentoService = mock(EstabelecimentoService.class);
//    private final NFSeService nfSeService = mock(NFSeService.class);
//    private final UploadService uploadService = mock(UploadService.class);
//    private final EmpresaService empresaService = mock(EmpresaService.class);
//    private final ServicoService servicoService = mock(ServicoService.class);
//    private final MensagemService mensagemService = mock(MensagemService.class);
//    private final EmailSenderService emailSenderService = mock(EmailSenderService.class);
//    private final MunicipioService municipioService = mock(MunicipioService.class);
//    private final TextractAdditionalQueryPublisher textractAdditionalQueryPublisher = mock(TextractAdditionalQueryPublisher.class);
//
//    private final EmpresaEstabelecimentoPrestadorRepository empresaEstabelecimentoPrestadorRepository = mock(EmpresaEstabelecimentoPrestadorRepository.class);
//    //private final EmpresaRepository empresaRepository = mock(EmpresaRepository.class);
//    final ArgumentCaptor<UploadEntity> uploadArgument = ArgumentCaptor.forClass(UploadEntity.class);
//    final ArgumentCaptor<NFSeEntity> nfseArgument = ArgumentCaptor.forClass(NFSeEntity.class);
//    final EstabelecimentoEntity estabelecimento = new EstabelecimentoEntity("08567533864", "JOSELITO VIANA SOARES", "08567533864", "20", "18:00");
//
//    @Test
//    public void testeHandlerSemEstabelecimento() {
////        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentSaoPauloOk = "30/05/2022 08:50\nNF-e - Nota Fiscal Eletrônica de Serviços - São Paulo\nPREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNúmero da Nota\n20641250\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n20/05/2022 17:02:17\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 19008352 Série A, emitido em 20/05/2022\n20220530u7 3042962000187\n2KE8-LPSZ\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ 73.042.962/0001-87\nInscrição Municipal: 2.212.901-4\nNome/Razão Social: THE WALT DISNEY COMPANY (BRASIL) LTDA\nEndereço: AV DAS NACOES UNIDAS 12551/12559 12551, 12.555 E 12.559\nAN BROOKLIN PAULISTA - CEP: 04578-903\nMunicípio: São Paulo\nUF:SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: JOSELITO VIANA SOARES\nCPF/CNPJ: 085.675.338-64\nInscrição Municipal:\nEndereço: R R ALMIRANTE TAMANDARE 130 - JARDIM FORTALEZA CEP: 13140-060\nMunicípio: Paulínia\nUF: SP\nE-mail: joselitosoares@gmail.com\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ: ----\nNome/Razão Social: ----\nDISCRIMINAÇÃO DOS SERVIÇOS\nTWDC - (Disponibilização, sem cessão definitiva, de conteúdos de áudio, vídeo, imagem e texto\npor meio da internet)\nTotal aproximado dos tributos:\nISS 2.90%: R$ 0.81\nPIS 1.65%: R$ 0.46\nCOFINS 7.60%: R$ 2.12\nFonte: IBPT-Instituto Brasileiro de Planejamento Tributário.\nVALOR TOTAL DO SERVIÇO = R$ 27,90\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n-\n-\n-\n-\nCódigo do Serviço\n02963 - Disponibilização, sem cessão definitiva, de conteúdos de vídeo por meio da internet.\nValor Total das Deduções (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n27,90\n2,90%\n0,80\n0,00\nMunicípio da Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\n-\n-\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 4.097/2005; (2) Esta NFS-e substitui o RPS N° 19008352 Série A, emitido\nem\n20/05/2022; (3) Data de vencimento do ISS desta NFS-e: 10/06/2022;\n  https://nfe.prefeitura.sp.gov.br/contribuinte/notaprint.aspx?ccm=22129014&nf=20641250&cod=2KE8LPS\n1/1\n";
//        UUID processId = UUID.randomUUID();
//
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentSaoPauloOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.REJECTED, uploadArgument.getValue().getSituacao());
//        assertEquals("Estabelecimento não cadastrado", uploadArgument.getValue().getObservacao());
//        assertNull(uploadArgument.getValue().getProtocolo());
//    }
//
//    @Test
//    public void testeHandlerSaoPaulo() {
////        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentSaoPauloOk = "30/05/2022 08:50\nNF-e - Nota Fiscal Eletrônica de Serviços - São Paulo\nPREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNúmero da Nota\n20641250\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n20/05/2022 17:02:17\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 19008352 Série A, emitido em 20/05/2022\n20220530u7 3042962000187\n2KE8-LPSZ\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ 73.042.962/0001-87\nInscrição Municipal: 2.212.901-4\nNome/Razão Social: THE WALT DISNEY COMPANY (BRASIL) LTDA\nEndereço: AV DAS NACOES UNIDAS 12551/12559 12551, 12.555 E 12.559\nAN BROOKLIN PAULISTA - CEP: 04578-903\nMunicípio: São Paulo\nUF:SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: JOSELITO VIANA SOARES\nCPF/CNPJ: 085.675.338-64\nInscrição Municipal:\nEndereço: R R ALMIRANTE TAMANDARE 130 - JARDIM FORTALEZA CEP: 13140-060\nMunicípio: Paulínia\nUF: SP\nE-mail: joselitosoares@gmail.com\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ: ----\nNome/Razão Social: ----\nDISCRIMINAÇÃO DOS SERVIÇOS\nTWDC - (Disponibilização, sem cessão definitiva, de conteúdos de áudio, vídeo, imagem e texto\npor meio da internet)\nTotal aproximado dos tributos:\nISS 2.90%: R$ 0.81\nPIS 1.65%: R$ 0.46\nCOFINS 7.60%: R$ 2.12\nFonte: IBPT-Instituto Brasileiro de Planejamento Tributário.\nVALOR TOTAL DO SERVIÇO = R$ 27,90\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n-\n-\n-\n-\nCódigo do Serviço\n02963 - Disponibilização, sem cessão definitiva, de conteúdos de vídeo por meio da internet.\nValor Total das Deduções (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n27,90\n2,90%\n0,80\n0,00\nMunicípio da Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\n-\n-\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 4.097/2005; (2) Esta NFS-e substitui o RPS N° 19008352 Série A, emitido\nem\n20/05/2022; (3) Data de vencimento do ISS desta NFS-e: 10/06/2022;\n  https://nfe.prefeitura.sp.gov.br/contribuinte/notaprint.aspx?ccm=22129014&nf=20641250&cod=2KE8LPS\n1/1\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3550308", "São Paulo", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentSaoPauloOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("20641250", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerCampinas() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentCampinasOk = "01/09/2022 09:49\nNota Fiscal de Serviços Eletrônica\nNúmero da Nota\nPREFEITURA MUNICIPAL DE CAMPINAS\n06334530\nData e Hora de Emissão\nSECRETARIA MUNICIPAL DE FINANÇAS DE CAMPINAS\n01/09/2022 00:00:00\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFSe\nCódigo de Verificação\nffb6ecee\nPRESTADOR DE SERVIÇOS\nNome/Razão Social: UNIMED CAMPINAS COOPERATIVA DE TRABALHO MEDICO\nCPF/CNPJ: 46.124.624/0001-11\nInscrição Municipal: 00024943-2\nEndereço: RUA BARAO DE ITAPURA, N°001123 BAIRRO GUANABARA CEP:13020-901\nMunicípio: CAMPINAS\nUF: SP\nTelefone: (37) 37357081\nTOMADOR DE SERVIÇOS\nNome/Razão Social: MORILLA CONSULTORIA EM SISTEMAS SC LTDA ME\nCPF/CNPJ: 04.372.548/0001-13\nInscrição Municipal: 00000000-0\nEndereço: R ALMIRANTE TAMANDARE 130 CASA, N°0 JARDIM FORTALEZA CEP:13140-060\nMunicípio: PAULINIA\nUF: SP\nE-mail: joselitosoares@gmail.com;\nTelefone: (00) 00000000\nDISCRIMINAÇÃO DOS SERVIÇOS\nDescrição: o VALOR DA \\\"BASE DE CáLCULO DO ISSQN' DESTA NFSE ESTá SUJEITO à DEDUçãO PREVISTA NO PARáGRAFO 8° DO ARTIGO 22 DA LEI\nMUNICIPAL N° 12.392/2005 (PARáGRAFO INCLUÍDO PELA LEI COMPLEMENTAR No 48/2013)\nNAO HA INCIDENCIA DO IRRF NOS CONTRATOS PRE PAGAMENTO MENSALIDADE), DE ACORDO COM A CONSULTA 4812008 SRRF. A BASE DE CALCULO DO FATOR\nMODERADOR DO IRRF SOBRE SERVICOS PESSOAIS (CONSULTAS E HONORARIOS) ESTA DE ACORDO COM o ARTIGO 719 DO RIR1999. PIS COFINSCSLL LEI\n10.83303 E SOLUCAO CONSULTA COSIT 5292017. DEMONSTRACOES DOS TRIBUTOS: LEI 12.74112 ALIQUOTA COFINS 4 E PIS 0,65 o BOLETO REFERENTE ESTA\nNOTA FISCAL ESTA DISPONIVEL NO SITE DA UNIMED CAMPINAS. CONTROLE INTERNO NUMERO 3176852\nTributável\nItem\nQtde\nUnitário R$\nTotal R$\nSIM\nPLANO DE SAUDE ASSISTENCIAL UNIMED CAMPINA\n1\n1.077,76\n1.077,76\nDescrição do serviço prestado conforme CNAE informada pelo prestador de serviço, a qual define\no valor do ISSQN devido: CNAE 6550-2/00-01 Planos de saude\n-\nPIS (0,0000%):\nCOFINS (0,0000%):\nINSS (0,0000%):\nIR (0,0000%):\nCSLL (0,0000%):\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nVALOR TOTAL DA NOTA = R$ 123.1077,76\nDeduções Base Cálculo ISSQN:\nBase de Cálculo ISSQN:\nAlíquota ISSQN:\nAlíquota Efetiva ISSON:\nISSQN Devido:\nR$ 0,00\nR$ 1.077,76\n5,00%\n5,00%\nR$ 53,88\nOUTRAS INFORMAÇÕES\nMês de Competência da Nota Fiscal: 09/2022\nLocal da Prestação do Serviço: CAMPINAS/SP\nRecolhimento: ISS A RECOLHER PELO PRESTADOR\nTributação: TRIBUTÁVEL\nRPS 6334116 SÉRIE 99, convertido em NFSe em 01/09/2022\nData de vencimento do ISSQN referente a esta NFSe: 10/10/2022\nCNAE: 6550-2/00-01\nDescrição da Atividade: PLANOS DE SAUDE\nServiço: 0422 Planos de medicina de grupo ou individual e convên\nhttps://nfse.campinas.sp.gov.br/NotaFiscal/visualizarNota.php?id_nota_fiscal=NTQzMDMxNzAy=&temPrestador=Tg==&doc_prestador=NDYxMj..\n1/1\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3509502", "Campinas", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCampinasOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("06334530", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerRioDeJaneiro() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentRioDeJaneiro = "PREFEITURA DA CIDADE DO RIO DE JANEIRO\nN\u00famero da Nota\n00098822\nSECRETARIA MUNICIPAL DE FAZENDA\nData e Hora de Emiss\u00e3o\n29/03/2022 05:42:12\nNOTA FISCAL DE SERVI\u00c7OS ELETR\u00d4NICA - NFS-e\nC\u00f3digo de Verifica\u00e7\u00e3o\n- NOTA CARIOCA -\n20220329u26344392000108\nQQYT-4MT2\nPRESTADOR DE SERVI\u00c7OS\nCPF/CNPJ: 26.344.392/0001-08\nInscri\u00e7\u00e3o Municipal: 1.027.175-4\nInscri\u00e7\u00e3o Estadual: ---\nNome/Raz\u00e3o Social: HASHTAG TREINAMENTOS LTDA\nNome Fantasia: HASHTAG TREINAMENTOS\nTel.: 11 95897-0208\nEndere\u00e7o: RUA PROF SALDANHA 71, APT 401 - LAGOA - CEP: 22461-220\nMunic\u00edpio: RIO DE JANEIRO\nUF: RJ E-mail: suporte@hashtagtreinamentos.com\nTOMADOR DE SERVI\u00c7OS\nCPF/CNPJ: 085.675.338-64\nInscri\u00e7\u00e3o Municipal:\nInscri\u00e7\u00e3o Estadual:\nNome/Raz\u00e3o Social: JOSELITO VIANA SOARES\nEndere\u00e7o: NAO INFORMADO S/N - NAO INFORMADO - CEP: 22461-220\nTel.:\nMunic\u00edpio: RIO DE JANEIRO\nUF: RJ\nE-mail:joselitosoares@gmail.com\nDISCRIMINA\u00c7\u00c3O DOS SERVI\u00c7OS\nCurso online Python Impressionador - Conforme Lei 12.741/2012 O valor aproximado dos tributos =\nR$ 18,97 (19,53%) , FONTE: IBPT (21.2.C)\nVALOR DA NOTA = R$ 97,14\nServi\u00e7o Prestado\n08.02.02 - treinamento\nDedu\u00e7\u00f5es (R$)\nDesconto Incond. (R$)\nBase de C\u00e1lculo (R$)\nAl\u00edquota (%)\nValor do ISS (R$)\nCr\u00e9dito p/ IPTU (R$)\n0,00\n0,00\n97,14\n5,00%\n4,85\n0,48\nOUTRAS INFORMA\u00c7\u00d5ES\n-\nEsta NFS-e foi emitida com respaldo na Lei n\u00b0 5.098 de 15/10/2009 e no Decreto n\u00b0 32.250 de 11/05/2010\nPROCON-RJ: Av. Rio Branco n\u00b0 25, 5\u00b0 andar, tel 151: www.procon.rj.gov.br\n- Data de vencimento do ISS desta NFS-e: 05/04/2022.\nEsta NFS-e substitui o RPS N\u00b0 23090625 S\u00e9rie 1, emitido em 29/03/2022.\n";
//        UUID processId = UUID.randomUUID();
//
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentRioDeJaneiro);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.WAITING, uploadArgument.getValue().getSituacao());
//        assertNull(uploadArgument.getValue().getProtocolo());
//        assertEquals("Cidade ainda não disponível para leitura de notas", uploadArgument.getValue().getObservacao());
//    }
//
//    @Test
//    public void testeHandlerNotaCancelada() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentCancelada = "PREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNumero da Nota\n00000004\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n15/09/2021 15:18:26\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 20 Série 1, emitido em 15/09/2021\n20220926u01192333000203\nJVWC-6ZFI\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 01.192.333/0002-03\nInscrição Municipal: 2.465.329-2\nNome/Razão Social: HONDA AUTOMOVEIS DO BRASIL LTDA\nEndereço: RUA DR JOSE AUREO BUSTAMANTE 00377 S AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: CORRETORA DE SEGUROS HONDA LTDA\nCPF/CNPJ: 56.813.140/0001-33\nInscrição Municipal 9.382.594-3\nEndereço: R DR JOSE AUREO BUSTAMANTE 00377, BLOCO 1-2 AND SALA 2A - SANTO AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nE-mail: recebimentofiscal@honda.com.br\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ:\nNome/Razão Social:\nDISCRIMINAÇÃO DOS SERVIÇOS\n\\\"TESTE UPLOAD SERVIÇOS ADMINISTRATIVOS, REFERENTE AO MES DE SETEMBRO/2021\\\"\nForma de pagamento: dentro de 30 dias S desconto\nConforme lei 12.741/12, O valor aproximado dos Tributos\nPIS R$ 556,02 Aliquota 1,65\n%\nCOFINS R$ 2.561,04 Aliquota 7,60 %\nISS R$ 1.684,90 Aliquota 5,00 %\nVALOR TOTAL DO SERVIÇO = R$ 33.697,91\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n505.46\n336,98\n1.010,94\n219,04\nCódigo do Serviço\n05762 Serviços de instrução. treinamento e avaliação de conhecimentos de qualquer natureza.\nValor Total das Deduc 5es (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n33.697,91\n5,00%\n1.684,89\n0,00\nMuniciplaida Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 14.097/2005; (2) Esta NFS-e foi CANCELADA em 15/09/2021: (3) Esta NFS-e\nsubstitui O RPS N° 20 Série 1. emitido em 15/09/2021;\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3550308", "São Paulo", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCancelada);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("S", nfseArgument.getValue().getCancelada());
//    }
//
//    @Test
//    public void testeHandlerBloqueadoMesAnterior() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService,emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentCancelada = "PREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNumero da Nota\n00000004\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n15/09/2021 15:18:26\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 20 Série 1, emitido em 15/09/2021\n20220926u01192333000203\nJVWC-6ZFI\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 01.192.333/0002-03\nInscrição Municipal: 2.465.329-2\nNome/Razão Social: HONDA AUTOMOVEIS DO BRASIL LTDA\nEndereço: RUA DR JOSE AUREO BUSTAMANTE 00377 S AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: CORRETORA DE SEGUROS HONDA LTDA\nCPF/CNPJ: 56.813.140/0001-33\nInscrição Municipal 9.382.594-3\nEndereço: R DR JOSE AUREO BUSTAMANTE 00377, BLOCO 1-2 AND SALA 2A - SANTO AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nE-mail: recebimentofiscal@honda.com.br\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ:\nNome/Razão Social:\nDISCRIMINAÇÃO DOS SERVIÇOS\n\\\"TESTE UPLOAD SERVIÇOS ADMINISTRATIVOS, REFERENTE AO MES DE SETEMBRO/2021\\\"\nForma de pagamento: dentro de 30 dias S desconto\nConforme lei 12.741/12, O valor aproximado dos Tributos\nPIS R$ 556,02 Aliquota 1,65\n%\nCOFINS R$ 2.561,04 Aliquota 7,60 %\nISS R$ 1.684,90 Aliquota 5,00 %\nVALOR TOTAL DO SERVIÇO = R$ 33.697,91\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n505.46\n336,98\n1.010,94\n219,04\nCódigo do Serviço\n05762 Serviços de instrução. treinamento e avaliação de conhecimentos de qualquer natureza.\nValor Total das Deduc 5es (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n33.697,91\n5,00%\n1.684,89\n0,00\nMuniciplaida Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 14.097/2005; (2) Esta NFS-e foi CANCELADA em 15/09/2021: (3) Esta NFS-e\nsubstitui O RPS N° 20 Série 1. emitido em 15/09/2021;\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3550308", "São Paulo", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador = new EmpresaEstabelecimentoPrestadorEntity();
//        empresaEstabelecimentoPrestador.setId("2180cf1b-9d46-4d37-8b52-73a4fe86aac2");
//        empresaEstabelecimentoPrestador.setEmpresa(estabelecimento.getEmpresaId());
//        empresaEstabelecimentoPrestador.setEstabelecimento(estabelecimento.getId());
//        empresaEstabelecimentoPrestador.setPrestador("01192333000203");
//        empresaEstabelecimentoPrestador.setUploadBloqueado(true);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(empresaEstabelecimentoPrestadorRepository.findById(any())).thenReturn(Optional.of(empresaEstabelecimentoPrestador));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCancelada);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.REJECTED, uploadArgument.getValue().getSituacao());
//        assertEquals("Nota fiscal fora do prazo", uploadArgument.getValue().getObservacao());
//        assertNull(uploadArgument.getValue().getProtocolo());
//    }
//
//    @Test
//    public void testeHandlerBloqueadoEnvioPosterior() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String date = LocalDateTime.now().withYear(2021).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
//        String contentCancelada = "PREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNumero da Nota\n00000004\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n" + date + "\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 20 Série 1, emitido em 15/09/2021\n20220926u01192333000203\nJVWC-6ZFI\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 01.192.333/0002-03\nInscrição Municipal: 2.465.329-2\nNome/Razão Social: HONDA AUTOMOVEIS DO BRASIL LTDA\nEndereço: RUA DR JOSE AUREO BUSTAMANTE 00377 S AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: CORRETORA DE SEGUROS HONDA LTDA\nCPF/CNPJ: 56.813.140/0001-33\nInscrição Municipal 9.382.594-3\nEndereço: R DR JOSE AUREO BUSTAMANTE 00377, BLOCO 1-2 AND SALA 2A - SANTO AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nE-mail: recebimentofiscal@honda.com.br\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ:\nNome/Razão Social:\nDISCRIMINAÇÃO DOS SERVIÇOS\n\\\"TESTE UPLOAD SERVIÇOS ADMINISTRATIVOS, REFERENTE AO MES DE SETEMBRO/2021\\\"\nForma de pagamento: dentro de 30 dias S desconto\nConforme lei 12.741/12, O valor aproximado dos Tributos\nPIS R$ 556,02 Aliquota 1,65\n%\nCOFINS R$ 2.561,04 Aliquota 7,60 %\nISS R$ 1.684,90 Aliquota 5,00 %\nVALOR TOTAL DO SERVIÇO = R$ 33.697,91\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n505.46\n336,98\n1.010,94\n219,04\nCódigo do Serviço\n05762 Serviços de instrução. treinamento e avaliação de conhecimentos de qualquer natureza.\nValor Total das Deduc 5es (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n33.697,91\n5,00%\n1.684,89\n0,00\nMuniciplaida Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 14.097/2005; (2) Esta NFS-e foi CANCELADA em 15/09/2021: (3) Esta NFS-e\nsubstitui O RPS N° 20 Série 1. emitido em 15/09/2021;\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3550308", "São Paulo", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        estabelecimento.setDia(String.valueOf(1));
//
//        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador = new EmpresaEstabelecimentoPrestadorEntity();
//        empresaEstabelecimentoPrestador.setId("2180cf1b-9d46-4d37-8b52-73a4fe86aac2");
//        empresaEstabelecimentoPrestador.setEmpresa(estabelecimento.getEmpresaId());
//        empresaEstabelecimentoPrestador.setEstabelecimento(estabelecimento.getId());
//        empresaEstabelecimentoPrestador.setPrestador("01192333000203");
//        empresaEstabelecimentoPrestador.setUploadBloqueado(true);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(empresaEstabelecimentoPrestadorRepository.findById(any())).thenReturn(Optional.of(empresaEstabelecimentoPrestador));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCancelada);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.REJECTED, uploadArgument.getValue().getSituacao());
//        assertEquals("Nota fiscal fora do prazo", uploadArgument.getValue().getObservacao());
//        assertNull(uploadArgument.getValue().getProtocolo());
//    }
//
//    @Test
//    public void testeHandlerBloqueadoEnvioComSucesso() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String date = LocalDateTime.now().withDayOfMonth(1).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
//        String contentCancelada = "PREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNumero da Nota\n00000004\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n" + date + "\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 20 Série 1, emitido em 15/09/2021\n20220926u01192333000203\nJVWC-6ZFI\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 01.192.333/0002-03\nInscrição Municipal: 2.465.329-2\nNome/Razão Social: HONDA AUTOMOVEIS DO BRASIL LTDA\nEndereço: RUA DR JOSE AUREO BUSTAMANTE 00377 S AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: CORRETORA DE SEGUROS HONDA LTDA\nCPF/CNPJ: 56.813.140/0001-33\nInscrição Municipal 9.382.594-3\nEndereço: R DR JOSE AUREO BUSTAMANTE 00377, BLOCO 1-2 AND SALA 2A - SANTO AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nE-mail: recebimentofiscal@honda.com.br\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ:\nNome/Razão Social:\nDISCRIMINAÇÃO DOS SERVIÇOS\n\\\"TESTE UPLOAD SERVIÇOS ADMINISTRATIVOS, REFERENTE AO MES DE SETEMBRO/2021\\\"\nForma de pagamento: dentro de 30 dias S desconto\nConforme lei 12.741/12, O valor aproximado dos Tributos\nPIS R$ 556,02 Aliquota 1,65\n%\nCOFINS R$ 2.561,04 Aliquota 7,60 %\nISS R$ 1.684,90 Aliquota 5,00 %\nVALOR TOTAL DO SERVIÇO = R$ 33.697,91\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n505.46\n336,98\n1.010,94\n219,04\nCódigo do Serviço\n05762 Serviços de instrução. treinamento e avaliação de conhecimentos de qualquer natureza.\nValor Total das Deduc 5es (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n33.697,91\n5,00%\n1.684,89\n0,00\nMuniciplaida Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 14.097/2005; (2) Esta NFS-e foi CANCELADA em 15/09/2021: (3) Esta NFS-e\nsubstitui O RPS N° 20 Série 1. emitido em 15/09/2021;\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity("3550308", "São Paulo", "SP", null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        estabelecimento.setDia(String.valueOf(10));
//
//        EmpresaEstabelecimentoPrestadorEntity empresaEstabelecimentoPrestador = new EmpresaEstabelecimentoPrestadorEntity();
//        empresaEstabelecimentoPrestador.setId("2180cf1b-9d46-4d37-8b52-73a4fe86aac2");
//        empresaEstabelecimentoPrestador.setEmpresa(estabelecimento.getEmpresaId());
//        empresaEstabelecimentoPrestador.setEstabelecimento(estabelecimento.getId());
//        empresaEstabelecimentoPrestador.setPrestador("01192333000203");
//        empresaEstabelecimentoPrestador.setUploadBloqueado(true);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(empresaEstabelecimentoPrestadorRepository.findById(any())).thenReturn(Optional.of(empresaEstabelecimentoPrestador));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCancelada);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//    }
//
//    @Test
//    public void testeHandlerCachoeiraMinas() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService,emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentCampinasOk = "NFS-e COMPOSTA POR 1 PÁGINA(S)\nPágina de 1\nMUNICIPIO DE CACHOEIRA DE MINAS\nNúmero da NFS-e\n833\nPREFEITURA MUNICIPAL\nCódigo de Verificação de Autenticidade\n6NOWAUE9J\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-e\nData e Hora de Emissão da NFS-e\n06/12/2023 às 08:37:36\nInformações Fiscais\nChave de Acesso\nExigibilidade do ISS\nNúmero do Processo\nMunicípio de Incidência do ISS\nLocal da Prestação\n324000FMD0K4OW3OH47EGE314JHUHZ2S\nExigível\nSANTA RITA DO SAPUCAI-\nSANTA RITA DO SAPUCAI\nMG\nMG\nNúmero do RPS\nSérie do RPS\nTipo do RPS\nData do RPS\nCompetência\n06/12/2023\nPara certificação da autenticidade acesse\nhttp://nfe.sgpcloud.net:9102/issweb,menu\nOptante Simples Nacional\nIncentivo Fiscal\nRegime Especial Tributação\nTipo ISS\nconsultas e informe os dados desta NFS-e.\n1 - Sim\n2-Não\nMicroempresário e Empresa de Pequeno Porte (ME EPP) 03 Sobre Faturamento\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ\nRG/Inscrição Estadual\nInscrição Municipal\nCadastro\nNome/Razão Social\n14.467.885/0001-48\n804\n000005964\nANDREIA ALVES FERNANDES\nLogradouro\nComplemento\nBairro\nSERPA\nserviços de Inst Ind\nRua DO TUCUM, 133\nSANTA BARBARA\nCEP\nCidade\nTelefone\nE-mail\n37545-000\nCACHOEIRA DE MINAS-MG\nTOMADOR DE SERVIÇOS\nCPF/CNPJ/Documento\nRG/Inscrição Estadual\nInscrição Municipal\nNome/Razão Social\n59.106.377/0001-72\n5969141300009\nMETAGAL INDUSTRIA E COMERCIO LTDA\nLogradouro\nComplemento\nBairro\nROD BR 459, 333\nKM 121\nDISTRITO INDUSTRIAL\nCEP/Cod.Postal\nCidade/País\nCod. IBGE\nTelefone\nE-mail\n37540-000\nSANTA RITA DO SAPUCAI MG\n3159605\n35 34719174\ninfservicos@metagal.com.br\nDiscriminação dos Serviços\nQtde.\nUn. Medida Descrição\nVlr. Unitário\nTotal\n1,00\nUN\nFORNWCIMENTO DE MAO DE OBRA\n700,00\nR$ 700,00\nImposto Sobre Serviços de Qualquer Natureza ISS\nConstrução Civil\nLC 116/2003; 17.05\nAlíquota\nAtividade Município\nCódigo CNAE\nCódigo da Obra\nCódigo ART\nFornecimento de mão-de-obra. mesmo em caráter temporário, inclusive de empregados ou\n2,01%\n0000170000005\n8111700\nValor Total dos Serviços\nDesconto Incondicionado\nDeduções Base Cálculo\nBase de Cálculo\nTotal do ISS\nISS Retido\nDesconto Condicionado\nR$ 700,00\nR$ 0,00\nR$ 0,00\nR$ 700,00\nR$ 14,07\n1 Sim\nR$ 0,00\nRetenções de Impostos\nPIS\nCOFINS\nINSS (700,00 x 11,00%)\nIRRF\nCSLL\nOutras Retenções\nR$ 0,00\nR$ 0,00\nR$ 77,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nValor Líquido da NFS-e: R$ 608,93\nVal. Aprox. Tributos:\nInformações Complementares\nNUMERO DE PEDIDO OC0027264 LINHA 30\nRECEBI(EMOS) DE ANDREIA ALVES FERNANDES O SERVIÇO CONSTANTE DA NFS-e DE NÚMERO 833 E CÓDIGO DE VERIFICAÇÃO 6NOWAUE9J\nData\nCPF/RG\nAssinatura\n/\n/\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.CACHOEIRA_MINAS.getCityCode(), AvailableCities.CACHOEIRA_MINAS.getName(), AvailableCities.CACHOEIRA_MINAS.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCampinasOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("833", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerLorena() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentCampinasOk = "29/11/2023, 08:59\n" +
//                "SIAP GEO NFS-e - Nota Fiscal de Serviços Eletrônica\n" +
//                "Número da Nota\n" +
//                "PREFEITURA MUNICIPAL DE LORENA\n" +
//                "38269\n" +
//                "SECRETARIA MUNICIPAL DE FINANÇAS\n" +
//                "Data e Hora de Emissão\n" +
//                "NOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-E\n" +
//                "29/11/2023 08:59:42\n" +
//                "Código de Verificação *\n" +
//                "06QX-U66G\n" +
//                "Série\n" +
//                "NE\n" +
//                "PRESTADOR DE SERVIÇOS\n" +
//                "CPF/CNPJ: 00.365.592/0001-45\n" +
//                "Inscrição Municipal: 18624\n" +
//                "Nome/Razão Social: AMPRO LABORATORIO E ENGENHARIA LTDA\n" +
//                "Endereço: Rua General Góes Monteiro 678 Cruz CEP: 12606490\n" +
//                "Municipio: LORENA\n" +
//                "UF: SP\n" +
//                "E-mail: ontas_receber@amprolab.com.br\n" +
//                "TOMADOR DE SERVIÇOS\n" +
//                "Nome/Razão Social: METAGAL INDUSTRIA E COMERCIO LTDA\n" +
//                "CPF/CNPJ: 59.106.377/0001-72\n" +
//                "Inscrição Municipal:\n" +
//                "Endereço: ROD BR 459 333 - KM 121 DISTRITO INDUSTRIAL CEP: 37540000\n" +
//                "Municipio: SANTA RITA DO SAPUCAI\n" +
//                "UF: MG\n" +
//                "E-mail: infservicos@metagal.com.br\n" +
//                "ITEM DA LISTA DE SERVIÇO DO MUNICÍPIO\n" +
//                "6124001 TESTES E ANALISES TECNICAS\n" +
//                "LISTA DE SERVIÇOS ANEXA À LEI COMPLEMENTAR N° 116, DE 31 DE JULHO DE 2003\n" +
//                "17.08 PERICIAS, LAUDOS, EXAMES TECNICOS E ANALISES TECNICAS.\n" +
//                "DESCRIÇÃO DOS SERVIÇOS PRESTADOS NO DIA 29/11/2023, EM LORENA - SP\n" +
//                "Referente a análises ambientais:\n" +
//                "Laudos:\n" +
//                "12061.2023 Efluente Domestico Bruto R$367,00\n" +
//                "12062.2023 Efluente Doméstico Tratado R$367,00\n" +
//                "Taxa de Amostragem R$ 446,00\n" +
//                "Proposta n° 1620.2023.V2\n" +
//                "Ficha da Coleta n° 3352.2023.V0\n" +
//                "Vencimento: 29/12/2023\n" +
//                "Tomador de Serviço ? NÃO optante pelo Simples Nacional\n" +
//                "ISS Recolhido para o município de Lorena SP.\n" +
//                "PRESTADOR DE SERVIÇOS ? Optante pelo Simples Nacional\n" +
//                "Dados para Depósito: Banco Itaú Ag: 0247 - C/C: 28530-7\n" +
//                "Chave Pix Itaú: 00.365.592/0001-45\n" +
//                "Valor do Serviço\n" +
//                "Deduções\n" +
//                "Desconto Incond.\n" +
//                "Base de Cálculo\n" +
//                "Alíquota (%)\n" +
//                "Valor do ISS (R$)\n" +
//                "R$ $ 1.180,00\n" +
//                "R$ 0,00\n" +
//                "R$ 0,00\n" +
//                "R$ 1.180,00\n" +
//                "5,00\n" +
//                "59,00\n" +
//                "Desconto Cond.\n" +
//                "Retenção INSS\n" +
//                "Retenção PIS\n" +
//                "Retenção COFINS\n" +
//                "Retenção CSLL\n" +
//                "Retenção IRRF\n" +
//                "Outras Retenções\n" +
//                "R$ 0,00\n" +
//                "R$ 0,00\n" +
//                "R$ 0,00\n" +
//                "R$ 0,00\n" +
//                "R$ 0,00\n" +
//                "R$ $ 0,00\n" +
//                "R$ 0,00\n" +
//                "VALOR TOTAL DA NOTA = R$ 1.180,00\n" +
//                "VALOR LÍQUIDO DA NOTA = R$ 1.180,00\n" +
//                "OUTRAS INFORMAÇÕES\n" +
//                "Empresa optante pelo Simples Nacional desde: 2022-01-01\n" +
//                "Alíquota do ISS do Simples Nacional: Anexo III: 5,00%\n" +
//                "*A autenticidade desta Nota Fiscal deverá ser confirmada no site da Prefeitura.\n" +
//                "https://siap.lorena.sp.gov.br/pmlorena/issonline/imprimir/imprimir.nfse_pmlorena.php?hash==AFVxlkVWZ1RhxmRWVVb4NVWWB3VVpmUqNIR... 1/1";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.LORENA.getCityCode(), AvailableCities.LORENA.getName(), AvailableCities.LORENA.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentCampinasOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerCaboSantoAgostinho() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "PREFEITURA DO CABO DE SANTO AGOSTINHO\nN° da Nota\nN° da substituída\n000002094\nSECRETARIA EXECUTIVA DE FINANÇAS E ARRECADAÇÃO\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA - NFS-e\nData de Emissão\nCompetência\n05-12-2023 às 08:55:23\nDEZ/2023\nCodigo de Verificação\nData Prest. de Serviço\nUCAF48971\n05/12/2023\nPRESTADOR SERVIÇOS\nCNPJ:\n17.210.209/0001-82\nInscrição Municipal:\n031.811-6\nRazão social ROMELEVA BRASIL LTDA EPP\nEndereço:\nRUA PALMARES, 242, 54518-260, GARAPU,\nMunicípio:\nCABO DE SANTO AGOSTINHO\nUF:\nPE\nTelefone:\n81-35181095\nE-mail: escritorio_associados@yahoo.com.br\nTOMADOR DE SERVIÇOS\nNome/Razão Social:\nMETAGAL INDUSTRIA E COMERCIO LTDA\nCPF/CNPJ/PAS:\n59.106.377/0001-72\nInscrição Municipal:\nEndereço:\nRODOVIA BR 459, KM121, , 333, 37540000, DISTRITU INDUSTRIAL,\nMunicípio:\nSANTA RITA DO SAPUCAIA\nUF:\nMG\nTelefone:\nE-mail:\nSERVIÇOS\n14.01-LUBRIFICAÇÃO, LIMPEZA, LUSTRAÇÃO, REVISÃO, CARGA E RECARGA, CONSERTO, RESTAURAÇÃO, BLINDAGEM, MANUTENÇÃO E CONSERVAÇÃO DE MÁQUINAS,\nVEÍCULOS APARELHOS. EQUIPAMENTOS, MOTORES ELEVADORES OU DE QUALQUER OBJETO (EXCETO PEÇAS E PARTES EMPREGADAS. QUE FICAM SUJEITAS AO ICMS)\nItem\nDescrição\nQuant\nVLR Unitario\nVALOR TOTAL\n1\nINSPEÇÃO PREVENTIVA E CORRETIVA EM EOUIPAMENTOS - PONTE ROLANTE. OC 0027864\n1.00\n4.828,18\n4.828,18\n2\nINSPEÇÃO PREVENTIVA E CORRETIVA EM EOUIPAMENTOS ELEVADOR. OC 0027864\n1.00\n3.422,54\n3.422,54\nVALOR TOTAL DA NFS-e R$:8.250,72\nDeduções (R$)\nBase Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nOutras retenções(R$)\n0,00\n8.250,72\n5,00\n412,54\n0,00\nINSS (RS)\nIRPJ (RS)\nCSLL (RS)\nCOFINS (R$)\nPIS/PASEP (R$)\n907,58\n0,00\n82,51\n247,52\n53,63\nOUTRAS INFORMAÇÕES\nIss Retido na Fonte!\nLocal da Prestação de Servico: SANTA RITA DO SAPUCAÍ - MINAS GERAIS Natureza da Operação: Tributação\nFora do Município A autenticidade desta NFS-e é verificada na internet. Acesse o endereço http://www.cabo.pe.gov.br e clique\nem Portal do Contribuinte. Na página do Portal do Contribuinte clique em NFS-e e em Verificar autenticidade da NFS-e.\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.CABO_SANTO_AGOSTINHO.getCityCode(), AvailableCities.CABO_SANTO_AGOSTINHO.getName(), AvailableCities.CABO_SANTO_AGOSTINHO.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerSaoJoseDosCampos() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "PREFEITURA DE SÃO JOSÉ DOS CAMPOS\nSECRETARIA DE GESTÃO ADMINISTRATIVA E FINANÇAS\nNota Fiscal de Serviços Eletrônica NFS-e\nPrestador\nDADOS DA NFS-e\nData e Hora de Emissão da NFS-e\nCompetência da NFS-e\nNúmero / Série\nData e Hora do RPS\nNúmero / Série RPS\nCódigo de Verificação\n17/11/2023 16:02:04\n11/2023\n4307 E\n17/11/2023 15:57:44\n1839 / 00000\nrDnFEfRQb\nEMITENTE DA NFS-e\nCPF/CNPJ:\nInscrição Municipal:\n01.760.616/0001-23\n101063\nNome/Razão Social:\nTECMAG PREDITIVA LTDA.\nE-mail:\nEndereço: RUA GUACUI 20 CHÁCARAS REUNIDAS\nMunicípio / País:\nUF:\nCEP:\nTelefone:\nSAO JOSE DOS CAMPOS/BRASIL\nSP\n12238-480\n(\nTOMADOR DO SERVIÇO\nCPF/CNPJ:\nInscrição Municipal:\n59.106.377/0008-49\nNome/Razão Social:\nE-mail:\nMETAGAL INDUSTRIA E COMERCIO LTDA\ninfservicos@metagal.com.br\nEndereço: RUA MECUIO 333 CHACARA EUCLIDES\nMunicípio / País:\nUF:\nCEP:\nTelefone:\nCONCEICAO DOS OUROS / BRASIL\nMG\n37548-000\n3534719129\nDESCRIÇÃO DO SERVICO\nANALISE DE VIBRACAO- EOUIPAMENTOS ROTATIVOS SERVICO DE ANALISE DE VIBRACAO EM ROTA PRE ESTABELEC ; PRPE 3156/23 ;PEDIDO: 0027136 :VENCIMENTO: 13/12/2023\n;REOUISITANTE: REGIVALDO ;TECMAG PREDITIVA ITAU AGENCIA: 1529 CONTA CORRENTE: 35695-6. ;Nao cabe a retençao do CSRF 4,65% (PIS/COFINS/CSLL) segundo\nINSTRUCAO NORMATIVA SRF N 459, DE 17 DE OUTUBRO DE 2004 devido a manutencao feita em carater isolado, como um mero conserto de um bem defeituoso.\nDETALHAMENTO DO SERVIÇO\nCNAE: 662150102 PERITOS DE SEGUROS\nServiço: 1709 PERICIAS, LAUDOS, EXAMES TECNICOS E ANALISES TECNICAS.\nMunicípio da Incidência do ISSQN\nMunicípio / País da Prestação do Serviço\nResponsável pelo recolhimento do ISSQN\nSAO JOSE DOS CAMPOS\nSAO JOSE DOS CAMPOS\nPRESTADOR\nExigibilidade do ISSQN\nSituação do prestador perante o Simples Nacional\nRegime especial de tributação do ISSQN\nExigível\nNÃO OPTANTE\nCALCULO DO ISSQN\nValor Serviço (R$)\nDeduções (R$)\nDesc. Incondicionado (R$)\nBase Cálculo ISSQN (R$)\nAlíquota\nValor ISSQN\n3.750,00\n0,00\n0,00\n3.750,00\n5,000000\n187,50\nRETENÇÕES\nISSQN (R$)\nIRRF (R$)\nPIS (R$)\nCOFINS (R$)\nINSS (R$)\nCSLL (R$)\nOutras Retenções (R$)\n0,00\n56,25\n24,38\n112,50\n0,00\n37,50\n0,00\nVALOR TOTAL DA NOTA\nBase Cálculo ISSQN (R$)\nRetenções (R$)\nDescontos (R$)\nValor Líquido (R$)\n3.750,00\n230,63\n0,00\n3.519,37\nINFORMAÇÕES COMPLEMENTARES\nData de pagamento da NF:\n20/12/2023\nCódigo da Obra:\nNúmero da nota fiscal substituida:\nRegra especial:\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.SAO_JOSE_DOS_CAMPOS.getCityCode(), AvailableCities.SAO_JOSE_DOS_CAMPOS.getName(), AvailableCities.SAO_JOSE_DOS_CAMPOS.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(new UploadEntity()));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerPindamonhangaba() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "13/05/2024, 16:31\nSIAP GEO NFS-e Nota Fiscal de Serviços Eletrônica\nNúmero da Nota\nPREFEITURA MUNICIPAL DE\n713\nPINDAMONHANGABA\nData e Hora de Emissão\nSECRETARIA MUNICIPAL DE FINANÇAS\n13/05/2024 16:27:31\nCódigo de Verificação *\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-E\nCK7X-DLXA\nSérie\nNE\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 05.570.172/0001-14\nInscrição Municipal: 10639\nNome/Razão Social: MANDAGLIO CONSTRUTORA E INCORPORADORA LTDA\nEndereço: Rua JULIO CABRAL 19 TABAU CEP: 12403100\nMunicipio: PINDAMONHANGABA\nUF: SP\nEmail: suprimentos@mandaglioengenharia.com.br\nTOMADOR DE SERVIÇOS\nNome/Razão Social: JOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA\nCPF/CNPJ: 33.284.522/0006-26\nInscrição Municipal:\nEndereço: Rodovia PRESIDENTE DUTRA KM 141 S/N EUGÊNIO DE MELLO CEP: 12247901\nMunicipio: SAO JOSE DOS CAMPOS\nUF: SP\nEmail: jch-brasil-nfe@jci-hitachi.com\nITEM DA LISTA DE SERVIÇO DO MUNICÍPIO\n178 CONSTRUÇÃO CIVIL\nLISTA DE SERVIÇOS ANEXA À LEI COMPLEMENTAR Nº 116, DE 31 DE JULHO DE 2003\n7.02\nExecução, Por Administração, Empreitada Ou Subempreitada, De Obras De Construção Civil, Hidráulica Ou Elétrica E\nDe Outras Obras Semelhantes, Inclusive Sondagem, Perfuração De Poços, Escavação, Drenagem E Irrigação, Terraplanagem,\nPavimentação, Concretagem E A Instalação E Montagem De Produtos, Peças E Equipamentos (Exceto o Fornecimento De\nMercadorias Produzidas Pelo Prestador De Serviços Fora Do Local Da Prestação Dos Serviços, Que Fica Sujeito Ao Icms)\nDESCRIÇÃO DOS SERVIÇOS PRESTADOS NO DIA 13/05/2024, EM SAO JOSE DOS CAMPOS - SP\nITEM 01 COD PAS227-00007 SERVIÇO REFERENTE A OBRA DO YPE (MPLANTAÇÃO DO SISTEMA RPFM)\nEMPREEND.: 1836 MEDIÇÃO: BM 07 ORDEM COMPRA: 642526 DE 13/05/2024\nDeduções:\n6.197,61 Materiais / Equipamentos Próprios / de Terceiros /Outros\n6.197,60 M.O. Direta / Indireta ( Base de Cálculo INSS)\n12.395,21 TOTAL\nCondições de Pagto: 30 Dias da emissão da NF VENCTO NF 12/06/2024 PAGTO CLIENTE 15/06/2024\nVr Liquido R$ 11.527,54\nDados Bancários p/ Deposito: BANCO: TOPÁZIO S/A (082) AGÊNCIA 0001 CTA CORRENT: 6760219-3\nNOTA FISCAL EMITIDA CONFORME INSTR NORMATIVA DA SRF Nº1867 DE 25JAN2019 ART117 PAR III e ART 122 PAR III §2º\nPIS/COFINS: 0,00\nCSLL: 0,00\nINSS: 681,74\nIRRF: 0,00\nVALOR TOTAL DA NOTA = R$ 12.395,21\nValor Total das Deduções (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n6.197,61\n6.197,60\n3,00\n185,93\n0,00\nOUTRAS INFORMAÇÕES\nRetenção no Município de SAO JOSE DOS CAMPOS SP pelo Tomador: JOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA\n*A autenticidade desta Nota Fiscal deverá ser confirmada no site da Prefeitura.\nhttps://siapegov.pindamonhangaba.sp.gov.br/pmpinda/issonline/imprimir/imprimir.nfse_pmpinda.php?hash==AFVx4mVGpVYWxmSWN2R1VW...12\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.PINDAMONHANGABA.getCityCode(), AvailableCities.SAO_JOSE_DOS_CAMPOS.getName(), AvailableCities.SAO_JOSE_DOS_CAMPOS.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerAnapolis() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "Prefeitura Municipal de Anápolis\nSecretaria Municipal da Fazenda\nnotaanápolis\nCódigo de Autenticidade\nD7 5D 8A\nwww.anapolis.go.gov.br\nDjeimison Gomes da Silva 35819050860\nDclima Refrigeracao Industrial\nDCLIMA\nRua RA 5 ,S/N QD. 16: LT. 19: CASA 27 Residencial Araguaia\nCEP: 75.071-405 Anápolis GO\nEmail: gomesdjeimison@gmail.com\nCNPJ: 40.415.814/0001-01 Inscrição Municipal: 100337\nNota Fiscal de Serviço Eletrônica\nData de Emissão\nNatureza da Operação\nProcesso\n14/08/2023 14:51:00\nTributação no Municipio\nNúmero da Nota Fiscal\nNúmero do RPS\nSérie do RPS\nData Emissão do RPS\n57\n60\n8\n14/08/2023 14:51:00\nConsulte a autenticidade deste documento acessando o site: http://www.notaanapolis.com.br/\nDados do Tomador\nCPF/CNPJ\nRazão Social\nInsc. Municipal\n33.284.522/0006-26\nJOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA\nEndereço\nNúmero\nComplemento\nBairro\nRodovia Presidente Dutra\nEugênio de Mello\nCEP\nCidade / UF\nTelefone\nE-mail\n12.247-901\nSão José dos Campos / SP\n-\nDescrição dos Serviços\nALUGUEL DE (04) CILINDROS DE FERRO 60KG PARA RECOLHIMENTO DE FLUIDO REFRIGERANTE CONSIDERANDO CADA UNIDADE AO VALOR DE\n(48,00 REAIS) TOTALIZANDO 192 REAIS o DIA LOCADO.\no\nVALOR TOTAL DA PROPOSTA CONSISTE NA DATA DE INICIO DIA 01/06/2023 E TERMINO DIA 11/07/2023.\nVALOR REFERENTE A 41 DIAS DE LOCACAO = 7872,00 REAIS\nOV 505201260\nITEM: ATI170-00006\nORDEM DE COMPRA: 640032\nCOMPRADOR: FABRICIO CUSTODIO BERNA\nTributação ISSQN\nCódigo Tributação Município\nItem LC 116/2003\nCNAE\n13741 7739.0.99.001.1 Aluguel de Outra...\n03 Serviços prestados mediante...\n7739-0/99 Aluguel de outras má...\nMunicípio Tributação ISS\nAlíquota\nValor ISS\nISS Retido\nAnápolis / GO\n3,12%\nR$ 245,61\nNão\nBase de Cálculo\nDedução Base de Calculo\nDesconto Condicionado\nDesconto Incondicionado\nValor Serviços\nR$ 7.872,00\nR$ $ 0,00\nR$ 0,00\nR$ 0,00\nR$ 7.872,00\nRetenções de Impostos\nPIS\nCOFINS\nINSS\nIRRF\nCSLL\nISS Retido\nOutras\nR$ $ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nValor da Nota Fiscal\nValor dos Serviços\nRetenções\nDescontos\nValor Líquido\nR$ 7.872,00\nR$ 0,00\nR$ 0,00\nR$ 7.872,00\nOutras Informações\n<br>I-\"DOCUMENTO EMITIDO POR ME OU EPP OPTANTE PELO SIMPLES NACIONAL\": e <br> II-\"NÃO GERA DIREITO A CRÉDITO FISCAL DE\nIPI.<<br>Acesse o link www.issnetonline.com.br/anapolis/notaanapolina/Default.aspx e participe do Programa Nota Premiada e concorra a pr\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.ANAPOLIS.getCityCode(), AvailableCities.ANAPOLIS.getName(), AvailableCities.ANAPOLIS.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerAtibaia() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "PREFEITURA DA ESTÂNCIA DE ATIBAIA\nN° Nota (Nova Versão)\n416\nSECRETARIA DE PLANEJAMENTO E FINANÇAS\nData de Emissão\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA\n09/JAN/2024\nCódigo de Verificação\n13:15:06\n9332638ZPI\nCompetência\n01/2024\nPRESTADOR DE SERVIÇOS\nRazão Social/Nome: RAS PUBLICAÇÕES EIRELI\nCNPJ/CPF: 29.852.041/0001-98\nInsc. Municipal: 54951\nInsc. Estadual:\nEndereço: RUA VIENA, 36\nCEP: 12.947-793\nComplemento: Não Informado\nBairro: PARQUE ARCO IRIS\nMunicípio: ATIBAIA\nUF: SP\nPaís: BRASIL\nE-mail: contato.legal@qualitycontsp.com.br\nTelefone: (11)3794-1822\nTOMADOR DE SERVIÇOS\nRazão Social/Nome: JOHNSON CONTROLS HITACHI AR CONDICIONADO LTDA\nCNPJ/CPF: 33.284.522/0006-26\nInsc. Municipal:\nInsc. Estadual: 645.030.312-\nEndereço: RODOVIA PRESIDENTE DUTRA, SN\nCEP: 12.247-901\nComplemento: KM 141\nBairro: EUGÊNIO DE MELO\nMunicípio: SÃO JOSE DOS CAMPOS\nUF: SP\nPaís: BRASIL\nE-mail:\nTelefone: (12) 3906-2113\nDISCRIMINAÇÃO DOS SERVIÇOS\nCAMPANHA DE ADS\nVeículo: ANUÁRIO CASA E MERCADO (formatos impresso e digital)\nFormato: Página Simples (225 X 300 mm)\nINFORMAÇÕES COMPLEMENTARES\nPO 641208\nPagamento 120dd\nVencimento- 07/05/2024\nDADOS BANCÁRIOS PARA DEPÓSITO:\nRAS PUBLICAÇÕES LTDA CNPJ 29.852.041/0001-98\nBANCO ITAÚ\nAG. 0428 CC 12438-2\nVALOR TOTAL DA NOTA = R$ 4.900,00\nLocal da Prestação de Serviço: ATIBAIA SP\nCódigo do Serviço:\nAtiv. Serviço: 17.06 Propaganda e publicidade, inclusive promoção de vendas, planejamento de campanhas ou\nValor do INSS Retido (R$)\nValor do IRRF Retido (R$)\nValor do CSLL Retido (R$)\nValor do PIS Retido (R$)\nValor do COFINS Retido\n0,00\n0,00\n0,00\n0,00\n(R$)\n0,00\nVlr Deduções (R$)\nVlr. Desc. Incondicional\nBase de Cálculo do ISS\nAlíquota\nValor do ISS (R$)\nValor Líquido da Nota\n(R$)\n0,00\n(R$)\n4.900,00\n2,00\n98,00\n(R$)\n4.900,00\nOUTRAS INFORMAÇÕES\no ISSQN desta NFS-e será recolhido pelo PRESTADOR.\nA autenticação desta NFS-e poderá ser confirmada na página da Prefeitura da Estância de\nCódigo de Verificação:\nAtibaia, no Endereço:\n9332638ZPI\nhttp://prefeituradeatibaia.com.br/ clique no link NF-e\nNúmero da Nota:\n416\nLocal\nData\nAssinatura\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.ATIBAIA.getCityCode(), AvailableCities.ATIBAIA.getName(), AvailableCities.ATIBAIA.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerAlmiranteTamandare() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "Esta nota fiscal não foi assinada digitalmente.\nPágina 1/1\nNúmero do RPS\nNúmero da nota\nPREFEITURA MUNICIPAL DE ALMIRANTE TAMANDARÉ\n174\nSECRETARIA MUNICIPAL DE FAZENDA.\nData da emissão da nota\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-e\n03/04/2023 13:40:43\nData do fato gerador\n03/04/2023 13:40:43\nCódigo de verificação\nZFIA13VLN\nPRESTADOR DE SERVIÇOS\nNome fantasia:\nNome/Razão social: PERFECTIO CONSULTORIA EIRELI\nInscrição estadual:\nCPF/CNPJ: 19.315.911/0001-36 Inscrição municipal: 8908846\nTelefone: (41) 4042-0600\nEndereço: R GRAZIELE WOLF Número: 00300 Bairro: Tanguá CEP: 83508-505\nComplemento: CASA 04\nCelular:(41) 99927-8900\nMunicípio: Almirante Tamandaré\nUF: PR\nE-mail: carlos@perfectioconsultoria.com.br\nSite:\nTOMADOR DE SERVIÇOS\nNome fantasia: Johnson Controls-Hitachi\nNome/Razão social: Johnson Controls Hitachi Ar Condicionado do Brasil Ltda\nCPF/CNPJ: 33.284.522/0006-26\nInscrição municipal:\nInscrição estadual: 645030312114\nEndereço: Rodovia Presidente Dutra Número: Km 141 Bairro: Eugênio de Melo CEP: 12247-820\nComplemento:\nMunicípio: São José dos Campos\nUF:SP\nE-mail: fabricio.bernardes@jci-hitachi.com\nTelefone: (51) 2102-6282\nCelular: (51) 98182-7595\nDISCRIMINAÇÃO DOS SERVIÇOS\nValor unitário\nQtd\nValor do serviço\nBase de cálculo (%)\nISS\nRESCISÃO CONTRATUAL DO REPRESENTANTE\n180.313,3500\n1,0000\n180.313,3500\n180.313,35x2,17 = 3.912,80\nPERFECTIO. Código do Item: DES199-00034. Ordem de\nCompra 598969\nForma de Pagamento\nParcela Vencimento Tipo\nValor (R$)\nParcela Vencimento Tipo\nValor (R$)\nParcela Vencimento Tipo\nValor (R$)\n1\nÀ vista\n180.313,35\nRETENÇÕES FEDERAIS\nPIS/PASEP\nCOFINS\nINSS\nIR\nCSLL\nOutras retenções\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nValor bruto = R$ 180.313,35\nValor líquido = R$ 180.313,35\nCrédito tributário = R$ 0,00\nCódigos dos serviços:\n10.09 - Representação de qualquer natureza, inclusive comercial.\nDesc. condicionado(R$)\nDesc. incondicionado(R$)\nDeduções(R$)\nBase de cálculo(R$)\nValor ISS(R$)\n0,00\n0,00\n0,00\n180.313,35\n3.912,80\nOUTRAS INFORMAÇÕES\nNatureza da operação: Tributação no município\nSituação tributária do ISSQN: Normal\nLocal da prestação do serviço: Almirante Tamandaré\nCódigo tributário municipal n. 106/2022. Código de posturas 13/2009.\nPrestador de serviços optante pelo Simples Nacional. Alíquota do ISS 2.17%\no\ncrédito gerado estará disponível somente após o recolhimento do Simples Nacional.\nVerificar autenticidade\nSituação desta NFS-e: Normal\nDocumento emitido por ME ou EPP optante pelo simples Nacional.\nValor aproximado do tributo federal - R$ 24.252,15 (13,45%), estadual - R$ 0,00 (0,00%), municipal - R$ 7.392,85 (4,10%) com base\nna Lei 12.741/2012 e no Decreto 8.264/2014 - Fonte: IBPT\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.ALMIRANTE_TAMANDARE.getCityCode(), AvailableCities.ALMIRANTE_TAMANDARE.getName(), AvailableCities.ALMIRANTE_TAMANDARE.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerItapecericaDaSerra() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "N° Nota/Série\nPREFEITURA MUNICIPAL DE ITAPECERICA DA SERRA\n3841/A\nSECRETARIA MUNICIPAL DE FINANÇAS\nN° RPS:\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA\n3852\nData de Emissão\nCódigo de Verificação\n06/MAI/2024 16:54:29\n8556195A6V\nCompetência\n06/05/2024\nPRESTADOR DE SERVIÇOS\nRazão Social/Nome: CONECTA TREINE LTDA\nCNPJ/CPF: 43.474.245/0001-63\nInsc. Municipal: 33895\nInsc. Estadual:\nEndereço: MAJOR TELLES/RUA, 38\nComplemento: ANDAR 1 CONJ 12\nBairro: CENTRO\nCEP: 06.850-001\nMunicípio: ITAPECERICA DA SERRA\nUF: SP\nPaís: BRASIL\nE-mail: FINANCEIRO2@CONECTATREINE.COM.BR\nTelefone: 1159900462\nTOMADOR DE SERVIÇOS\nRazão Social/Nome: JOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA.\nCNPJ/CPF: 33.284.522/0006-26\nInsc. Municipal: 0\nInsc. Estadual: 645030312114\nEndereço: ROD PRESIDENTE DUTRA, S/N\nComplemento: KM 141\nBairro: EUGENIO DE MELO\nCEP: 12.247-901\nMunicípio: Sao Jose dos Campos\nUF: SP\nPaís: Brasil\nE-mail: mbc-pagamentos-hitachi-br@jci.com\nTelefone:\nDISCRIMINAÇÃO DOS SERVIÇOS\nNR 11 Transporte, Movimentacao, Armazenagem e Manusejo de Materiais - 8 horas In Company Talha e Ponte Rolante\n1 Turma I 10 Alunos Data do Treinamento: 02/05/2024 Pedido de Compras: 642250\nDADOS BANCARIOS: BANCO ITAU AG: 7243 C/C: 99672-0\nVencimento: 05/08/2024\nTrib aprox R$ 270,35 Federal e R$ 100,50 Municipal Fonte: IBPT/empresometro.com.br 244637 - Tabela: NBS\nINFORMAÇÕES COMPLEMENTARES\nVALOR TOTAL DA NOTA = R$ 2.010,00\nLocal da Prestação de Serviços: ITAPECERICA DA SERRA SP\nValor Aprox. dos TributosR$ 0,00\n(0%) Fonte IBPT\nCódigo do Serviço:\nCNAE: 0802 - Serviço: 8,02 Outros serviços de instrução, treinamento, orientação pedagógica e educacional, avaliação\nValor do INSS Retido (R$)\nValor do IRRF Retido (R$)\nValor do CSLL Retido (R$)\nValor do PIS Retido (R$)\nValor do COFINS Retido\n0,00\n30,15\n20,10\n13,07\n(R$)\n60,30\nVlr Deduções (R$)\nOutras Retenções (R$)\nBase de Cálculo do\nAlíquota\nValor do ISS (R$)\nValor Líquido da Nota\n0,00\n0,00\nISS (R$)\n2.010,00\n2,00\n40,20\n(R$)\n1.886,38\nOUTRAS INFORMAÇÕES\no ISSQN desta NFS-e será recolhido pelo PRESTADOR.\nA\nautenticação da NFS-e pode ser confirmada no Site: itapecerica.sp.gov.br/ RECEBEMOS DO(A)\nCódigo de Verificação:\nCONECTA TREINE LTDAOS SERVIÇOS CONSTANTES NA NFS-e\n8556195A6V\nNúmero da Nota/Série:\n3841/A\nLocal\nData\nAssinatura\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.ITAPECERICA_DA_SERRA.getCityCode(), AvailableCities.ITAPECERICA_DA_SERRA.getName(), AvailableCities.ITAPECERICA_DA_SERRA.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerMonteiroLobato() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "NFS-e COMPOSTA POR PÁGINA(S)\nPágina de 1\nPM DE MONTEIRO LOBATO\nNúmero da NFS-e\n368\nPMML\nCódigo de Verificação de Autenticidade\nKD0DTEZSK\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-e\nData e Hora de Emissão da NFS-e\n03/11/2023 às 10:36:43\nInformações Fiscais\nChave de Acesso\nExigibilidade do ISS\nNúmero do Processo\nMunicípio de Incidência do ISS\nLocal da Prestação\n166519GLGZXPF5Y7HDPNUU00Y08W2Q7V\nExigível\nMONTEIRO LOBATO-SP\n1058 BRASIL\nNúmero do RPS\nSérie do RPS\nTipo do RPS\nData do RPS\nCompetência\n03/11/2023\nPara certificação da autenticidade acesse\nhttp://pmml.dyndns.org:5661/issweb,menu\nOptante Simples Nacional\nIncentivo Fiscal\nRegime Especial Tributação\nTipo ISS\nconsultas e informe os dados desta NFS-e.\n1 - Sim\n2-Não\nMicroempresário e Empresa de Pequeno Porte (ME EPP) 03 Sobre Faturamento\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ\nRG/Inscrição Estadual\nInscrição Municipal\nCadastro\nNome/Razão Social\n12.698.093/0001-59\n055/2010\n000004811\nTRANSCAR ALUGUEL DE VEICULOS LTDA ME\nLogradouro\nComplemento\nBairro\nRUA LUIZ PAULO LARAY. 10\nCENTRO\nCEP\nCidade\nTelefone\nE-mail\n12250-000\nMonteiro Lobato-SP\n0030184191\nTOMADOR DE SERVIÇOS\nCPF/CNPJ/Documento\nRG/Inscrição Estadual\nInscrição Municipal\nNome/Razão Social\n33.284.522/0006-26\n645030312114\nJOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA\nLogradouro\nComplemento\nBairro\nROD PRESIDENTE DUTRA, SN\nKM 141\nEUGENIO DE MELO\nCEP/Cod.Postal\nCidade/País\nCod. IBGE\nTelefone\nE-mail\n12247-901\nSAO JOSE DOS CAMPOS SP\n3549904\nDiscriminação dos Serviços\nQtde.\nUn. Medida\nDescrição\nVlr. Unitário\nTotal\n1,00\nUN\nREF PO 640640\n450,20\nR$ 450.20\nDES138-00001 TRANSPORTE FUNCIONARIOS 450.20\nTRASLADO AEROPORTO DE GUARULHOS PARA EUGENIO DE MELO ESTACIONAMENTO INCLUSO SR GILSOMAR\nGABRIEL 27 OUT 2023\nImposto Sobre Serviços de Qualquer Natureza ISS\nConstrução Civil\nLC 116/2003; 16.02\nAlíquota\nAtividade Município\nCódigo CNAE\nCódigo da Obra\nCódigo ART\nOutros serviços de transporte de natureza municipal\n2,00%\n0000160000002\nValor Total dos Serviços\nDesconto Incondicionado\nDeduções Base Cálculo\nBase de Cálculo\nTotal do ISS\nISS Retido\nDesconto Condicionado\nR$ 450,20\nR$ 0,00\nR$ 0,00\nR$ 450,20\nR$ 9,00\nNão\nR$ 0,00\nRetenções de Impostos\nPIS\nCOFINS\nINSS\nIRRF\nCSLL\nOutras Retenções\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nValor Líquido da NFS-e: R$ 450,20\nVal. Aprox. Tributos:\nInformações Complementares\nAgradecemos pela Preferencia Transcar Agora é TripAdvisor Recommended Acesse nosso site www.transcartur.com.br\nFATURAS: DEPÓSITO Venc: 03/02/2023 R$ 450.20 Doc: 0311202301 Obs: DEPÓSITO R$ 450,20\nObs: BANCO DO BRASIL AGENCIA 6739-3\nCC 18882-4\nVALOR APROXIMADO SIMPLES NACIONAL IMP.A DESTACAR: PIS. COFINS, CSL. IRRF. ISS E INSS R$46,23\nRECEBI(EMOS) DE TRANSCAR ALUGUEL DE VEICULOS LTDA ME o SERVIÇO CONSTANTE DA NFS-e DE NÚMERO 368 E CÓDIGO DE VERIFICAÇÃO KD0DTEZSK.\nData\nCPF/RG\nAssinatura\n/\n/\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.MONTEIRO_LOBATO.getCityCode(), AvailableCities.MONTEIRO_LOBATO.getName(), AvailableCities.MONTEIRO_LOBATO.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerSumare() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService,emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "45787660000100 - Prefeitura do Município de Sumaré\nDATA DO CADASTRO 20/05/2024 16:55:02\nREFRIPLAY MARKETING DIGITAL EIRELI\nNOTA FISCAL\nNÚMERO\nSÉRIE\nELETRÔNICA DE\nCNPJ : 28.981.657/0001-04 I. Mun. 48182.01-8 I. Est. : Isento\nSERVIÇO\n00000118\nNFE\nTelefone (19)339584-47\nESTRADA MUNICIPAL TEODOR CONDIEV, 970 sala 301 JARDIM\nCÓDIGO DE AUTENTICIDADE\nSumaré SP\nCEP:\n045781657000197660000010040010004528981186\nE-mail : fiscal2@gscontabil.com.br\nConsulte a Autenticidade em : sumare.sigissweb.com\nREMETENTE / DESTINATÁRIO\nNOME / RAZÃO SOCIAL\nC.N.P.J. C.P.F.\nINS. MUNICIPAL\nINSCRIÇÃO ESTADUAL\nJOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA.\n33.284.522/0006-26\n645030312114\nENDEREÇO\nBAIRRO / DISTRITO\nMUNICÍPIO\nUF\nROD PRESIDENTE DUTRA, KM 141, 158\nJD MOTORAMA\nSão José dos Campos\nSP\nCEP\nTELEFONE / FAX\nE-MAIL\n12224-300\n0123851702\nDATA EMISSÃO\nFORMA DE PAGAMENTO\n20/05/2024\nDESCRIÇÃO DO(S) SERVIÇO(S).\nPedido 642388\nPrestação de serviços - Ativação QR Code\nVencimento 25/08/2024\nCLASSIFICAÇÃO DO SERVIÇO\n1.05 - Licenciamento ou cessão de direito de uso de programas de computação.\nVALOR POR EXTENSO\nVALOR BRUTO DA NOTA FISCAL\nquatrocentos e cinquenta reais\nR$ 450,00\nDEDUÇÕES\nVALOR DO(S) SERVIÇO(S)\nR$ 0,00\nR$ 450,00\nINSTRUÇÃO DE RETENÇÃO DO ISS\nALIQUOTA ISS(%)\nVALOR I.S.S.\nVALOR LÍQUIDO A RECEBER\no ISS NÃO DEVE SER RETIDO\n2,000000000\nR$ 9,00\nR$ 450,00\nINFORMAÇÕES ADICIONAIS\nNota Fiscal Eletrônica Autorizada pelo Decreto n° 7525 de 20/05/2008\nEmpresa enquadrada no Regime de Apuração Variável.\nConf. Lei Federal 12741/12 a Carga Tributária Aproximada desta NF é de 13,45% Federal (IBPT) e de 2.0% Municipal, perfazendo o valor de R$ 69,53\nRECEBEMOS DE 28981657000104 - REFRIPLAY MARKETING DIGITAL EIRELI os SERVIÇOS CONSTANTES NA NOTA FISCAL INDICADA AO LADO.\nIDENTIFICAÇÃO E ASSINATURA DO RECEBEDOR\nN° 00000118\nDATA DE RECEBIMENTO\nSÉRIE NFE\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.SUMARE.getCityCode(), AvailableCities.SUMARE.getName(), AvailableCities.SUMARE.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerItapevi() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "PREFEITURA DO MUNICIPIO DE ITAPEVI\n06694-120 - RUA PADRE MANFREDO SCHUBIGER - JARDIM NOVA ITAPEVI ITAPEVI - SP\nNota Fiscal de Serviços Eletrônica NFS-e\nNúmero RPS:\nNúmero Nota Fiscal:\nData Emissão:\nChave:\nCA\n62\n14/04/2023\nVMGL-ZTIM\nCA PINHEIRO SERVICOS DE MANUTENCAO EM\nGERAL LTDA\nRUA JESUINO JOAQUIM DA SILVA, 74 - NOVA ITAPEVI CIDADE SAUDE\nITAPEVI SP CEP: 06694-230\nCNPJ/CPF:02.192.907/0001-25\nInscr. Estadual/RG: NAO INFORMADO\nPINHEIRO\nEmail: sandro@imscontabil.com.br\nTelefone: (11) 4163-6899\nCCM 36436\nInscr. Munícipal: 100008681\nLocal do Serviço: 2 - SERVIÇO PRESTADO FORA DO MUNICÍPIO\nNatureza Operação: Prestação de Serviços\nCompetência: 04/2023\nMun. Prestação do Serviço: São José dos Campos SP\nAtividade: 14.02 - Assistência técnica.\nNota Fiscal Fatura\nFatura Nro\n62\nValor R$\n1.200,00\nVencimento\nÀ vista\nDados do Tomador de Serviço\nJOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA\nRODOVIA PRESIDENTE DUTRA KM 141, 0 EUGENIO DE MELO\nSão José dos Campos SP - Brasil CEP: 12247901\nCNPJ/CPF: 33.284.522/0006-26\nInscrição Estadual/RG: 645030312114\nInscrição Municipal:\nE-mail: fabricio.bernardes@jci-hitachi.com\nEnd. Cobrança:\nDados do Intermediário\nCNPJ/CPF:\nInscrição Estadual/RG:\nInscrição Municipal:\nCEP:\nValor por\nextenso\nHUM MIL E DUZENTOS REAIS\nQtd\nUn Discriminação dos Serviços\nValor Unitário\nValor Total\n1\nServiço tecnico de manutenção em pistola de pintura Encore Nordson\n1.200,00\n1.200,00\nPEDIDO DE COMPRA 598368\nObservação:\nTotal dos Serviços\n1.200,00\nTotal de Deduções\n0,00\nISS SEM RETENÇÃO\n2,00%\n24,00\nDesc. Incondicionado\n0,00\nForma de Pagamento: À vista\nDesc. Condicionado\n0,00\nTotal da Nota\nRETENÇÕES\nTotal Liquido\n1.200,00\nISS\nIRRF\nPIS\nCOFINS\nCSLL\nINSS\nOUTROS\n0,00\n0,00\n0,00\n0,00\n0,00\n0,00\n0,00\n1.200,00\nA validação dessa nota pode ser realizada no endereço: www.itapevi.sp.gov.br\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.ITAPEVI.getCityCode(), AvailableCities.ITAPEVI.getName(), AvailableCities.ITAPEVI.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerPiracicaba() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "PREFEITURA DO MUNICÍPIO DE PIRACICABA\nNúmero da Nota Fiscal\nSECRETARIA MUNICIPAL DE FINANÇAS\n20949\nDIVISÃO DE FISCALIZAÇÃO\nSérie: E\nDEPARTAMENTO DE ADMINISTRAÇÃO FAZENDÁRIA\nData Emissão:\n04/04/2024\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-E\nCertificação:\n67797-728FF\nDADOS DO PRESTADOR\nNome/Razão Social: SGS DO BRASIL LTDA\nNome Fantasia:\nCNPJ/CPF: 33.182.809/0071-43\nSGS\nInsc. Municipal:\n632391\nInsc. Estadual:\nEndereço: JOAO LEONARDO FUSTAINO\nN°:\n201\nBairro: UNINORTE\nCompl.: PREDIO 01 SALA 01\nMunicipio: PIRACICABA\nUF: SP CEP: 13413-102\nE-mail: br finance tax@sgs.com\nTelefone: 1138838800\nDADOS DO TOMADOR\nNome/Razão Social: JOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL\nCNPJ/CPF: 33.284.522/0006-26\nInsc. Municipal:\nInsc. Estadual:\nEndereço: RODOVIA PRESIDENTE DUTRA\nN°:\nS/N\nBairro: EUGENIO DE MELO\nCompl.: KM 141\nMunicipio: SÃO JOSÉ DOS CAMPOS\nUF:\nSP\nCEP: 12247-901\nE-mail: camila.moura-ext@jci-hitachi.com\nTelefone:\nDISCRIMINAÇÃO DO SERVIÇO\nNOSSOS HONORARIOS POR SERVICOS PRESTADOSIPROPOSTA L 1484255IENSAIO DE EFICIENCIA EM AR CONDICIONADO INT EXT RPC36F3P/RPC36F3L|ORDEM DE\nCOMPRA 641111|BOLETO VENCIMENTO: 03/07/2024|CONFORME LEI 12.741/2012, A CARGA TRIBUTARIA E R$ 712,50|PIS R$32,50 ALIQUOTA 1,65%|COFINS R$150,00\nALIQUOTA 7,60%|ISS R$250,00 ALIQUOTA 5,00%\nItem\nTributável\nQtde.\nVI. Unitário R$\nTotal R$\nNOSSOS HONORARIOS POR SERVICOS PRESTADOSIPROPOSTA L 1484255|ENSAIO DE EFICIENCIA EM AR\nSim\n1,00\n5000,0000\n5.000,00\nCONDICIONA\nValor Tributável:\nValor não Tributável:\nVALOR BRUTO DA NOTA\nR$ 5.000,00\nR$ 0,00\nR$ 5.000,00\nValor Total das Deduções:\nDesconto Incondicionado:\nDesconto Condicionado:\nBase de Cálculo:\nAlíquota:\nValor do ISS:\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 5.000,00\n5,0000%\nR$ 250,00\nPIS: %\nCOFINS: %\nINSS: %\nIR: %\nCSLL: %\nOutras Retenções:\nR$ 32,50\nR$ 150,00\nR$ $ 0,00\nR$ 75,00\nR$ 50,00\nR$ 0,00\nValor Aproximado de Impostos: Federais R$ 0,00 Estaduais R$ 0,00 Municipais R$ 0,00\nVALOR LÍQUIDO DA NOTA\nR$ 4.692,50\nENQUADRAMENTO DO SERVIÇO\n17.09 Perícias, laudos, exames técnicos e análises técnicas.\nOUTRAS INFORMAÇÕES\nMês de Competência: 04/2024\nLocal do Recolhimento: PIRACICABA/SP\nDt\n04/04/2024 04:07:01\nRecolhimento: Sem Retenção\nTributação: Tributação por Faturamento (Variável)\nCompetencia:\nCNAE: 7120100\nObservações:\no conteúdo deste documento fiscal é de inteira responsabilidade do emissor.\nImpresso em: 05/04/2024 às 10:51:30\nRecebi(emos) de: SGS DO BRASIL LTDA\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA\nOs serviços constantes nesta Nota Fiscal de Serviços Eletrônica.\nNúmero: 20949\n/\n/\nCertificação\nData\nAssinatura do Recebedor\n67797-728FF\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.PIRACICABA.getCityCode(), AvailableCities.PIRACICABA.getName(), AvailableCities.PIRACICABA.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerUberlandia() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "11/12/2023, 15:57\nNota Fiscal de Serviços Eletrônica\nNúmero da Nota\nMunicípio de Uberlândia\n00026915\nPREFEITURA DE\nData e Hora de Emissão\nUBERLÂNDIA\nSECRETARIA MUNICIPAL DE FINANÇAS\n11/12/2023 00:00:00\nCódigo de Verificação\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFSe\n9554134f\nPRESTADOR DE SERVIÇOS\nNome/Razão Social: INSUFLAR ENGENHARIA E INSTALACOES LTDA\nCPF/CNPJ: 08.464.895/0001-27\nInscrição Municipal 181.887-00\nEndereço: RUA TITO TEIXEIRA, No50 - BAIRRO CUSTODIO PEREIRA CEP:38405-268\nMunicípio: UBERLANDIA\nUF: MG\nTOMADOR DE SERVIÇOS\nNome/Razão Social: JOHNSON CONTROLS - HITACHI AR CONDICIONADO DO BRASIL LTDA\nCPF/CNPJ: 33.284.522/0006-26\nEndereço: RODOVIA PRES DUTRA, No - KM 141 - - EUGENIO DE MELO - CEP:12247-901\nMunicípio: SAO JOSE DOS CAMPOS\nUF: SP\nE-mail: douglas.rosa@jci-hitachi.com\nDISCRIMINAÇÃO DOS SERVIÇOS\nDescrição:\nSERVICOS DE INTERMEDIACAO DE CONTRATO DE COMPRA F VENDA DE EQUIPAMENTOS DE AR CONDICIONADO CONFORME\nOC 641017\nLINHA OC 1\nVENCIMENTO 25/12/2023\nPARA DEPOSITO BANCO BANCO SICREDI (748) AG 0333 C/C 88957-1\nTributável\nItem\nQtde\nUnitário R$\nTotal R$\nSIM\nPRESTACAO SERVICO\n1\n16.398,350\n16.398,35\nPIS (0,0000%):\nCOFINS (0,0000%):\nINSS (0,0000%):\nIR (1,5000%):\nCSLL (0,0000%):\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 245,98\nR$ 0,00\nVALOR TOTAL DA NOTA = R$ 16.398,35\nValor Total das Deduções:\nBase de Cálculo:\nAlíquota:\nValor do ISS:\nR$ 0,00\nR$ 16.398,35\n2,00%\nR$ 327,96\nOUTRAS INFORMAÇÕES\nMês de Competência da Nota Fiscal: 12/2023\nTributação: TRIBUTÁVEL\nLocal da Prestação do Serviço: UBERLANDIA/MG\nIncidência: UBERLANDIA/MG\nRPS/SÉRIE: 24788/99 (11/12/2023)\nData de vencimento do ISSQN referente à esta NFSe: 15/01/2024\nRecolhimento: ISS A RECOLHER PELO PRESTADOR\nCNAE: 749010401 ATIVIDADES DE INTERMEDIACAO E AGENCIAMENTO DE SERV\nServiço: 1005 - Agenciamento, corretagem ou intermediação de bens móveis ou imóveis, não abrangidos em outros itens ou\nsubitens, inclusive aqueles realizados no âmbito de Bolsas de Mercadorias e Futuros, por quaisquer meios.\nhttps://udigital.uberlandia.mg.gov.br/NotaFiscal/notaFiscal.php?id_nota_fiscal=MTc3NzQ0OTg1&confirma=Uw==&temPrestador=VGc9PQ==\n1/1\n";
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.UBERLANDIA.getCityCode(), AvailableCities.UBERLANDIA.getName(), AvailableCities.UBERLANDIA.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//
//    @Test
//    public void testeHandlerPirapozinho() {
//        TextractHandler handler = new TextractHandler(prestadorService, estabelecimentoService, nfSeService, uploadService, empresaEstabelecimentoPrestadorRepository, empresaService, servicoService, mensagemService, emailSenderService, municipioService, textractAdditionalQueryPublisher);
//        String contentOk = "NFS-e COMPOSTA POR PÁGINA(S)\nPágina de 1\nMUNICIPIO DE PIRAPOZINHO\nNúmero da NFS-e\n2536\nPREFEITURA MUNICIPAL DE PIRAPOZINHO\nCódigo de Verificação de Autenticidade\n0B91CKRQR\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFS-e\nData e Hora de Emissão da NFS-e\n16/01/2024 às 10:09:43\nInformações Fiscais\nChave de Acesso\nExigibilidade do ISS\nNúmero do Processo\nMunicípio de Incidência do ISS\nLocal da Prestação\n6718010LC2GM37PMASET841T4NBJZPCE\nExigível\nPIRAPOZINHO-SP\nPIRAPOZINHO SP\nNúmero do RPS\nSérie do RPS\nTipo do RPS\nData do RPS\nCompetência\n16/01/2024\nPara certificação da autenticidade acesse\nhttp://186.227.40.20:8080/issweb,menu\nOptante Simples Nacional\nIncentivo Fiscal\nRegime Especial Tributação\nTipo ISS\nconsultas e informe os dados desta NFS-e.\n2 Não\n2-Não\nMicroempresário e Empresa de Pequeno Porte (ME EPP) 03 Sobre Faturamento\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ\nRG/Inscrição Estadual\nInscrição Municipal\nCadastro\nNome/Razão Social\nEX\n15.733.562/0001-11\n541.022.021.115\n9201\n000005327\nENGETEX INSPEÇÕES LTDA\nENGETEX\nLogradouro\nComplemento\nBairro\nRUARUATIRADENTES, 00665\nFUNDOS\nCENTRO\nCEP\nCidade\nTelefone\nE-mail\n19200-000\nPIRAPOZINHO-SP\nlucas.zarpelon@hotmail.com\nTOMADOR DE SERVIÇOS\nCPF/CNPJ/Documento\nRG/Inscrição Estadual\nInscrição Municipal\nNome/Razão Social\n33.284.522/0006-26\n645.030.312.114\nJOHNSON CONTROLS-HITACHI AR CONDICIONADO DO BRASIL LTDA.\nLogradouro\nComplemento\nBairro\nROD PRESIDENTE DUTRA, KM 141 S/N, 0\nEUGÊNIO DE MELO\nCEP/Cod.Postal\nCidade/País\nCod. IBGE\nTelefone\nE-mail\n12247-901\nSAO JOSE DOS CAMPOS SP\n3549904\n12 39051218\nmarcelo.calanca@jci.com\nDiscriminação dos Serviços\nQtde.\nUn. Medida Descrição\nVlr. Unitário\nTotal\n1,00\nUN\nMANUTENÇÃO DA INTEGRIDADE FÍSICA DOS VASOS DE PRESSÃO. CONFORME NR-13 ORDEM DE COMPRA N° 599715\n17.730,00\nR$ 17.730,00\nImposto Sobre Serviços de Qualquer Natureza ISS\nConstrução Civil\nLO 116/2003; 07.01\nAlíquota\nAtividade Município\nCódigo CNAE\nCódigo da Obra\nCódigo ART\nEngenharia, agronomia, agrimensura, arqu\n2.00%\n0000070000001\n3311200\nValor Total dos Serviços\nDesconto Incondicionado\nDeduções Base Cálculo\nBase de Cálculo\nTotal do ISS\nISS Retido\nDesconto Condicionado\nR$ 17.730,00\nR$ 0,00\nR$ 0,00\nR$ 17.730,00\nR$ 354,60\n2 Não\nR$ 0,00\nRetenções de Impostos\nPIS\n(17,730.00 X 0.65%)\nCOFINS\n(17,730.00 x 3.00%)\nINSS\nIRRF (17,730.00 x 1.50%)\nCSLL (17,730.00 x 1.00%)\nOutras Retenções\nR$ 115,25\nR$ 531,90\nR$ $ 0,00\nR$ 265,95\nR$ 177,30\nR$ 0,00\nValor Líquido da NFS-e: R$ 16.639,60\nVal. Aprox. Tributos: Federal (13,45%) R$2.384,68 Estadual (0,00%) R$0,00 Municipal (4,19%) R$742,89\nInformações Complementares\nORDEM DE COMPRA N° 599715\nCONDIÇÃO DE PAGAMENTO: 90DDL / VENCIMENTO: 15/04/2023\nBANCO PARA PAGAMENTO DE TITULARIDADE DA ENGETEX INSPEÇÕES LTDA:\nSICREDI: BANCO 748 / AGÊNCIA 0728 / CONTA CORRENTE 75160-0\nRECEBI(EMOS) DE ENGETEX INSPEÇÕES LTDA o SERVIÇO CONSTANTE DA NFS-e DE NÚMERO 2536 E CÓDIGO DE VERIFICAÇÃO 0B91CKRQR\nData\nCPF/RG\nAssinatura\n/\n/\n" ;
//        UUID processId = UUID.randomUUID();
//        List<MunicipioEntity> cities = List.of(new MunicipioEntity(AvailableCities.PIRAPOZINHO.getCityCode(), AvailableCities.PIRAPOZINHO.getName(), AvailableCities.PIRAPOZINHO.getUf(), null));
//        EmpresaEntity company = new EmpresaEntity();
//        company.setMunicipio(cities);
//        UploadEntity uploadEntity = new UploadEntity();
//        uploadEntity.setDataEnvio(LocalDateTime.now());
//
//        when(empresaService.getById(any())).thenReturn(company);
//        when(estabelecimentoService.findById(any())).thenReturn(Optional.of(estabelecimento));
//        when(uploadService.findById(processId)).thenReturn(Optional.of(uploadEntity));
//        when(uploadService.saveUploadData(any())).thenReturn(any());
//        handler.handle(processId.toString(), contentOk);
//
//        verify(uploadService).saveUploadData(uploadArgument.capture());
//        assertEquals(UploadStatus.RECEIVED, uploadArgument.getValue().getSituacao());
//        assertNotNull(uploadArgument.getValue().getProtocolo());
//        verify(nfSeService).saveNFSe(nfseArgument.capture());
//        assertEquals("38269", nfseArgument.getValue().getNumeroNota());
//    }
//}
