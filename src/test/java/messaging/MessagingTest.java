package messaging;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.TextractHandlerException;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import org.junit.jupiter.api.Test;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class MessagingTest {

    private static final double THRESHOLD_COMPARISON = 0.80;

    //São Paulo
    String content = "30/05/2022 08:50\nNF-e - Nota Fiscal Eletrônica de Serviços - São Paulo\nPREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNúmero da Nota\n20641250\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n20/05/2022 17:02:17\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 19008352 Série A, emitido em 20/05/2022\n20220530u7 3042962000187\n2KE8-LPSZ\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ 73.042.962/0001-87\nInscrição Municipal: 2.212.901-4\nNome/Razão Social: THE WALT DISNEY COMPANY (BRASIL) LTDA\nEndereço: AV DAS NACOES UNIDAS 12551/12559 12551, 12.555 E 12.559\nAN BROOKLIN PAULISTA - CEP: 04578-903\nMunicípio: São Paulo\nUF:SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: JOSELITO VIANA SOARES\nCPF/CNPJ: 085.675.338-64\nInscrição Municipal:\nEndereço: R R ALMIRANTE TAMANDARE 130 - JARDIM FORTALEZA CEP: 13140-060\nMunicípio: Paulínia\nUF: SP\nE-mail: joselitosoares@gmail.com\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ: ----\nNome/Razão Social: ----\nDISCRIMINAÇÃO DOS SERVIÇOS\nTWDC - (Disponibilização, sem cessão definitiva, de conteúdos de áudio, vídeo, imagem e texto\npor meio da internet)\nTotal aproximado dos tributos:\nISS 2.90%: R$ 0.81\nPIS 1.65%: R$ 0.46\nCOFINS 7.60%: R$ 2.12\nFonte: IBPT-Instituto Brasileiro de Planejamento Tributário.\nVALOR TOTAL DO SERVIÇO = R$ 27,90\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n-\n-\n-\n-\nCódigo do Serviço\n02963 - Disponibilização, sem cessão definitiva, de conteúdos de vídeo por meio da internet.\nValor Total das Deduções (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n27,90\n2,90%\n0,80\n0,00\nMunicípio da Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\n-\n-\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 4.097/2005; (2) Esta NFS-e substitui o RPS N° 19008352 Série A, emitido\nem\n20/05/2022; (3) Data de vencimento do ISS desta NFS-e: 10/06/2022;\n  https://nfe.prefeitura.sp.gov.br/contribuinte/notaprint.aspx?ccm=22129014&nf=20641250&cod=2KE8LPS\n1/1\n";

    //Campinas
//    String contentCampinasOk = "01/09/2022 09:49\nNota Fiscal de Serviços Eletrônica\nNúmero da Nota\nPREFEITURA MUNICIPAL DE CAMPINAS\n06334530\nData e Hora de Emissão\nSECRETARIA MUNICIPAL DE FINANÇAS DE CAMPINAS\n01/09/2022 00:00:00\nNOTA FISCAL DE SERVIÇOS ELETRÔNICA NFSe\nCódigo de Verificação\nffb6ecee\nPRESTADOR DE SERVIÇOS\nNome/Razão Social: UNIMED CAMPINAS COOPERATIVA DE TRABALHO MEDICO\nCPF/CNPJ: 46.124.624/0001-11\nInscrição Municipal: 00024943-2\nEndereço: RUA BARAO DE ITAPURA, N°001123 BAIRRO GUANABARA CEP:13020-901\nMunicípio: CAMPINAS\nUF: SP\nTelefone: (37) 37357081\nTOMADOR DE SERVIÇOS\nNome/Razão Social: MORILLA CONSULTORIA EM SISTEMAS SC LTDA ME\nCPF/CNPJ: 04.372.548/0001-13\nInscrição Municipal: 00000000-0\nEndereço: R ALMIRANTE TAMANDARE 130 CASA, N°0 JARDIM FORTALEZA CEP:13140-060\nMunicípio: PAULINIA\nUF: SP\nE-mail: joselitosoares@gmail.com;\nTelefone: (00) 00000000\nDISCRIMINAÇÃO DOS SERVIÇOS\nDescrição: o VALOR DA \\\"BASE DE CáLCULO DO ISSQN' DESTA NFSE ESTá SUJEITO à DEDUçãO PREVISTA NO PARáGRAFO 8° DO ARTIGO 22 DA LEI\nMUNICIPAL N° 12.392/2005 (PARáGRAFO INCLUÍDO PELA LEI COMPLEMENTAR No 48/2013)\nNAO HA INCIDENCIA DO IRRF NOS CONTRATOS PRE PAGAMENTO MENSALIDADE), DE ACORDO COM A CONSULTA 4812008 SRRF. A BASE DE CALCULO DO FATOR\nMODERADOR DO IRRF SOBRE SERVICOS PESSOAIS (CONSULTAS E HONORARIOS) ESTA DE ACORDO COM o ARTIGO 719 DO RIR1999. PIS COFINSCSLL LEI\n10.83303 E SOLUCAO CONSULTA COSIT 5292017. DEMONSTRACOES DOS TRIBUTOS: LEI 12.74112 ALIQUOTA COFINS 4 E PIS 0,65 o BOLETO REFERENTE ESTA\nNOTA FISCAL ESTA DISPONIVEL NO SITE DA UNIMED CAMPINAS. CONTROLE INTERNO NUMERO 3176852\nTributável\nItem\nQtde\nUnitário R$\nTotal R$\nSIM\nPLANO DE SAUDE ASSISTENCIAL UNIMED CAMPINA\n1\n1.077,76\n1.077,76\nDescrição do serviço prestado conforme CNAE informada pelo prestador de serviço, a qual define\no valor do ISSQN devido: CNAE 6550-2/00-01 Planos de saude\n-\nPIS (0,0000%):\nCOFINS (0,0000%):\nINSS (0,0000%):\nIR (0,0000%):\nCSLL (0,0000%):\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nR$ 0,00\nVALOR TOTAL DA NOTA = R$ 123.1077,76\nDeduções Base Cálculo ISSQN:\nBase de Cálculo ISSQN:\nAlíquota ISSQN:\nAlíquota Efetiva ISSON:\nISSQN Devido:\nR$ 0,00\nR$ 1.077,76\n5,00%\n5,00%\nR$ 53,88\nOUTRAS INFORMAÇÕES\nMês de Competência da Nota Fiscal: 09/2022\nLocal da Prestação do Serviço: CAMPINAS/SP\nRecolhimento: ISS A RECOLHER PELO PRESTADOR\nTributação: TRIBUTÁVEL\nRPS 6334116 SÉRIE 99, convertido em NFSe em 01/09/2022\nData de vencimento do ISSQN referente a esta NFSe: 10/10/2022\nCNAE: 6550-2/00-01\nDescrição da Atividade: PLANOS DE SAUDE\nServiço: 0422 Planos de medicina de grupo ou individual e convên\nhttps://nfse.campinas.sp.gov.br/NotaFiscal/visualizarNota.php?id_nota_fiscal=NTQzMDMxNzAy=&temPrestador=Tg==&doc_prestador=NDYxMj..\n1/1\n";

    // Cancelada
//    String contentCancelada = "PREFEITURA DO MUNICÍPIO DE SÃO PAULO\nNumero da Nota\n00000004\nSECRETARIA MUNICIPAL DA FAZENDA\nData e Hora de Emissão\n15/09/2021 15:18:26\nNOTA FISCAL ELETRÔNICA DE SERVIÇOS - NFS-e\nCódigo de Verificação\nRPS N° 20 Série 1, emitido em 15/09/2021\n20220926u01192333000203\nJVWC-6ZFI\nPRESTADOR DE SERVIÇOS\nCPF/CNPJ: 01.192.333/0002-03\nInscrição Municipal: 2.465.329-2\nNome/Razão Social: HONDA AUTOMOVEIS DO BRASIL LTDA\nEndereço: RUA DR JOSE AUREO BUSTAMANTE 00377 S AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nTOMADOR DE SERVIÇOS\nNome/Razão Social: CORRETORA DE SEGUROS HONDA LTDA\nCPF/CNPJ: 56.813.140/0001-33\nInscrição Municipal 9.382.594-3\nEndereço: R DR JOSE AUREO BUSTAMANTE 00377, BLOCO 1-2 AND SALA 2A - SANTO AMARO CEP: 04710-090\nMunicípio: São Paulo\nUF: SP\nE-mail: recebimentofiscal@honda.com.br\nINTERMEDIÁRIO DE SERVIÇOS\nCPF/CNPJ:\nNome/Razão Social:\nDISCRIMINAÇÃO DOS SERVIÇOS\n\\\"TESTE UPLOAD SERVIÇOS ADMINISTRATIVOS, REFERENTE AO MES DE SETEMBRO/2021\\\"\nForma de pagamento: dentro de 30 dias S desconto\nConforme lei 12.741/12, O valor aproximado dos Tributos\nPIS R$ 556,02 Aliquota 1,65\n%\nCOFINS R$ 2.561,04 Aliquota 7,60 %\nISS R$ 1.684,90 Aliquota 5,00 %\nVALOR TOTAL DO SERVIÇO = R$ 33.697,91\nINSS (R$)\nIRRF (R$)\nCSLL (R$)\nCOFINS (R$)\nPIS/PASEP (R$)\n505.46\n336,98\n1.010,94\n219,04\nCódigo do Serviço\n05762 Serviços de instrução. treinamento e avaliação de conhecimentos de qualquer natureza.\nValor Total das Deduc 5es (R$)\nBase de Cálculo (R$)\nAlíquota (%)\nValor do ISS (R$)\nCrédito (R$)\n0,00\n33.697,91\n5,00%\n1.684,89\n0,00\nMuniciplaida Prestação do Serviço\nNúmero Inscrição da Obra\nValor Aproximado dos Tributos / Fonte\nOUTRAS INFORMAÇÕES\n(1) Esta NFS-e foi emitida com respaldo na Lei n° 14.097/2005; (2) Esta NFS-e foi CANCELADA em 15/09/2021: (3) Esta NFS-e\nsubstitui O RPS N° 20 Série 1. emitido em 15/09/2021;\n";

    //    Rio de Janeiro
//    String contentRioDeJaneiro = "PREFEITURA DA CIDADE DO RIO DE JANEIRO\nN\u00famero da Nota\n00098822\nSECRETARIA MUNICIPAL DE FAZENDA\nData e Hora de Emiss\u00e3o\n29/03/2022 05:42:12\nNOTA FISCAL DE SERVI\u00c7OS ELETR\u00d4NICA - NFS-e\nC\u00f3digo de Verifica\u00e7\u00e3o\n- NOTA CARIOCA -\n20220329u26344392000108\nQQYT-4MT2\nPRESTADOR DE SERVI\u00c7OS\nCPF/CNPJ: 26.344.392/0001-08\nInscri\u00e7\u00e3o Municipal: 1.027.175-4\nInscri\u00e7\u00e3o Estadual: ---\nNome/Raz\u00e3o Social: HASHTAG TREINAMENTOS LTDA\nNome Fantasia: HASHTAG TREINAMENTOS\nTel.: 11 95897-0208\nEndere\u00e7o: RUA PROF SALDANHA 71, APT 401 - LAGOA - CEP: 22461-220\nMunic\u00edpio: RIO DE JANEIRO\nUF: RJ E-mail: suporte@hashtagtreinamentos.com\nTOMADOR DE SERVI\u00c7OS\nCPF/CNPJ: 085.675.338-64\nInscri\u00e7\u00e3o Municipal:\nInscri\u00e7\u00e3o Estadual:\nNome/Raz\u00e3o Social: JOSELITO VIANA SOARES\nEndere\u00e7o: NAO INFORMADO S/N - NAO INFORMADO - CEP: 22461-220\nTel.:\nMunic\u00edpio: RIO DE JANEIRO\nUF: RJ\nE-mail:joselitosoares@gmail.com\nDISCRIMINA\u00c7\u00c3O DOS SERVI\u00c7OS\nCurso online Python Impressionador - Conforme Lei 12.741/2012 O valor aproximado dos tributos =\nR$ 18,97 (19,53%) , FONTE: IBPT (21.2.C)\nVALOR DA NOTA = R$ 97,14\nServi\u00e7o Prestado\n08.02.02 - treinamento\nDedu\u00e7\u00f5es (R$)\nDesconto Incond. (R$)\nBase de C\u00e1lculo (R$)\nAl\u00edquota (%)\nValor do ISS (R$)\nCr\u00e9dito p/ IPTU (R$)\n0,00\n0,00\n97,14\n5,00%\n4,85\n0,48\nOUTRAS INFORMA\u00c7\u00d5ES\n-\nEsta NFS-e foi emitida com respaldo na Lei n\u00b0 5.098 de 15/10/2009 e no Decreto n\u00b0 32.250 de 11/05/2010\nPROCON-RJ: Av. Rio Branco n\u00b0 25, 5\u00b0 andar, tel 151: www.procon.rj.gov.br\n- Data de vencimento do ISS desta NFS-e: 05/04/2022.\nEsta NFS-e substitui o RPS N\u00b0 23090625 S\u00e9rie 1, emitido em 29/03/2022.\n";

    @Test
    public void testHandler() throws TextractHandlerException {
        System.out.println(content);
        associateValues(content, new NFSeEntity(), new PrestadorEntity(), new EstabelecimentoEntity());
    }

    private void associateValues(String content,
                                 NFSeEntity nfse,
                                 PrestadorEntity prestador,
                                 EstabelecimentoEntity estabelecimento) throws TextractHandlerException {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        List<String> contentLines = Arrays.stream(content.split("\n")).collect(Collectors.toList());
        boolean isInvoice = false;

        for (int i = 0; i < contentLines.size(); i++) {
            if (!indexVisited.add(i)) {
                continue;
            }
            String normalizedContent = normalizeString(contentLines.get(i));
            if (normalizedContent.contains("nota fiscal eletronica de servicos") || normalizedContent.contains("nota fiscal de servicos eletronica")) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith("prefeitura municipal de") || (normalizedContent.startsWith("prefeitura do municipio de") ||
                    normalizedContent.startsWith("prefeitura da cidade do"))) {
                String[] stringParts = normalizedContent.split(" de ");
                String city = stringParts[stringParts.length - 1];
                //TODO criar um registro de cidades atendidas
                if (!city.equals("sao paulo") && !city.equals("campinas")) {
                    throw new TextractHandlerException("Cidade ainda não disponível para leitura de lotas");
                }
            }

            if (TextSimilarityComparator.findSimilarity("numero nota", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("número nota")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    if (contentLines.get(index).matches("\\d+")) {
                        nfse.setNumeroNota(Long.valueOf(contentLines.get(index)));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("data hora emissao", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("data hora emissao")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    try {
                        nfse.setDhEmissao(LocalDate.parse(contentLines.get(index), dateFormat));
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        System.out.println(e.getMessage());
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo verificacao", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("codigo verificacao")) {
                int index = i + 1;
                while (index < contentLines.size()) {
                    if (contentLines.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(contentLines.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("rps", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("rps")) {
                String[] rpsLine = contentLines.get(i).split("\\W+");
                for (String item : rpsLine) {
                    if (item.matches("\\d+")) {
                        if (nfse.getRpsNumero() == 0) {
                            nfse.setRpsNumero(Integer.parseInt(item));
                        } else {
                            nfse.setRpsSerie(item);
                            break;
                        }
                    }
                }
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("prestador servicos", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("prestador servicos")) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines.get(line).split(": ");
                    if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        prestador.setId(documentValue);
                        nfse.setPrestador(documentValue);
                    } else if (TextSimilarityComparator.findSimilarity("nome/razao social", normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        prestador.setNome(document[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("tomador servicos", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("tomador servicos")) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String[] document = contentLines.get(line).split(": ");
                    if (TextSimilarityComparator.findSimilarity("nome/razao social", normalizeString(document[0])) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(document[1]);
                    } else if (document[0].startsWith("CPF/CNPJ")) {
                        if (document.length == 1) {
                            document = document[0].split(" ");
                        }
                        String documentValue = document[1].replaceAll("[^0-9]", "");
                        estabelecimento.setId(documentValue);
                        nfse.setEstabelecimento(documentValue);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("discriminacao servicos", normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add("discriminacao servicos")) {
                StringBuilder builder = new StringBuilder();
                int count = 0;
                while (TextSimilarityComparator.findSimilarity("valor total servico", normalizeString(contentLines.get(i + count)).split(" = ")[0]) < THRESHOLD_COMPARISON &&
                        TextSimilarityComparator.findSimilarity("tributavel", normalizeString(contentLines.get(i + count))) < THRESHOLD_COMPARISON) {
                    if (count == 0) count = 1;
                    builder.append(contentLines.get(i + count));
                    String normalizedLine = normalizeString(contentLines.get(i + count));
                    if (TextSimilarityComparator.findSimilarity("iss", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor iss")) {
                        String[] issLine = normalizedLine.split(" ");
                        nfse.setValorPis(convertValueToDouble(issLine[issLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity("pis", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("pis")) {
                        String[] pisLine = normalizedLine.split(" ");
                        nfse.setValorPis(convertValueToDouble(pisLine[pisLine.length - 1]));
                    }
                    if (TextSimilarityComparator.findSimilarity("cofins", normalizedLine.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("cofins")) {
                        String[] cofinsLine = normalizedLine.split(" ");
                        nfse.setValorCofins(convertValueToDouble(cofinsLine[cofinsLine.length - 1]));
                    }

                    indexVisited.add(i);
                    count++;
                }
                int size = Math.min(builder.length(), 255);
                nfse.setDescricao(builder.substring(0, size));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total servico", normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor total servico")) {
                nfse.setValorServico(Double.parseDouble(normalizedContent.split("r\\$ ")[1].replace(".", "").replace(",", ".")));
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total nota", normalizedContent.split(" = ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("valor total nota")) {
                nfse.setValorNota(Double.parseDouble(normalizedContent.split("r\\$ ")[1].replaceAll("[,.]", "")) / 100);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("codigo servico", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("codigo servico")) {
                nfse.setServico(contentLines.get(i + 1).split(" ")[0]);
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("servico:", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("codigo servico")) {
                nfse.setServico(normalizedContent.split(" ")[1]);
                indexVisited.add(i);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("valor total deducoes (r$)", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("valor total deducoes")) {
                nfse.setValorDeducao(Double.parseDouble(contentLines.get(i + 5).replace(",", ".")));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity("base calculo (r$)", normalizedContent) > THRESHOLD_COMPARISON) {
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("aliquota (%)", normalizedContent) > THRESHOLD_COMPARISON ||
                    TextSimilarityComparator.findSimilarity("aliquota issqn:", normalizedContent) > THRESHOLD_COMPARISON) && labelVisited.add("aliquota iss")) {
                nfse.setAliqIss(Double.parseDouble(contentLines.get(i + 5).replace(",", ".").replace("%", "")));
                indexVisited.add(i + 5);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity("valor iss (r$)", normalizedContent) > THRESHOLD_COMPARISON ||
                    TextSimilarityComparator.findSimilarity("issqn devido:", normalizedContent) > THRESHOLD_COMPARISON) && labelVisited.add("valor iss")) {
                nfse.setValorIss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("pis", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("pis")) {
                nfse.setValorPis(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("cofins", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("cofins")) {
                nfse.setValorCofins(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("inss", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("inss")) {
                nfse.setValorInss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("ir", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("irpf")) {
                nfse.setValorInss(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("csll", normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add("csll")) {
                nfse.setValorCsll(convertValueToDouble(contentLines.get(i + 5)));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity("outras informacoes", normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add("outras informacoes")) {
                int localIndex = i + 1;
                while (localIndex < contentLines.size()) {
                    indexVisited.add(localIndex);
                    String normalized = normalizeString(contentLines.get(localIndex));
                    if (normalized.contains("esta nfs-e foi cancelada em")) {
                        nfse.setCancelada("S");
                        break;
                    }
                    indexVisited.add(localIndex);
                    localIndex++;
                }
                indexVisited.add(i);
            }
        }
        System.out.println(nfse);
        System.out.println(prestador);
        System.out.println(estabelecimento);
    }

    private double convertValueToDouble(String input) {
        if (input.startsWith("R$")) {
            input = input.replace("R$ ", "");
        }
        try {
            return Double.parseDouble(input.replace(",", "."));
        } catch (Exception e) {
            System.out.println(e.getMessage());
            return 0.00;
        }
    }

    private String normalizeString(String input) {
        return Normalizer.normalize(input, Normalizer.Form.NFKD).toLowerCase().replaceAll("[^\\p{ASCII}]", "");
    }
}
