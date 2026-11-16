package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.MunicipioEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.SaoPauloDictionary;
import br.com.onebyone.rec4doc.messaging.model.ConvertValues;
import br.com.onebyone.rec4doc.messaging.model.OrdemCompra;
import br.com.onebyone.rec4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.rec4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class SaoPauloHandler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean isCartaCorrecao = false;
        boolean isRegistroOcorrencia = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(SaoPauloDictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CARTA_CORRECAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CARTA_CORRECAO)) {
                isCartaCorrecao = true;
                continue;
            }

            if (normalizedContent.contains(SaoPauloDictionary.REGISTRO_OCORRENCIA)) {
                isRegistroOcorrencia = true;
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.DATA_HORA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(content.get(i + 1), dateFormat));
                    indexVisited.add(i + 1);
                    continue;
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CODIGO_VERIFICACAO)) {
                for (int line = i + 1; line <= i + 4; line++) {
                    String codigoVerificacao = getCodigoVerificacao(content.get(line),"[\\p{L}0-9]{4}-[\\p{L}0-9]{4}");
                    if (codigoVerificacao != null) {
                        nfse.setCodigoVerificacao(codigoVerificacao);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (lineContent.startsWith(SaoPauloDictionary.RAZAO_SOCIAL)) {
                        if (content.get(line).contains(":")) {
                            prestador.setNome(content.get(line).split(":")[1].trim());
                        } else {
                            prestador.setNome(content.get(line).split("Nome/Razão Social")[1].trim());
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.INTERMEDIARIO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String lineContent = normalizeString(content.get(line));
                    if (lineContent.startsWith(SaoPauloDictionary.RAZAO_SOCIAL)) {
                        if (content.get(line).contains(":")) {
                            estabelecimento.setNome(content.get(line).split(":")[1].trim());
                        } else {
                            estabelecimento.setNome(content.get(line).split("Nome/Razão Social")[1].trim());
                        }
                    }

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (isRegistroOcorrencia) {
                nfse.setIndPossuiCce("S");
                if (normalizedContent.startsWith(SaoPauloDictionary.REGISTRO_OCORRENCIA_DATA)) {
                    String[] elements = normalizedContent.split(" ");

                    String observacao = "REGISTRO_OCORRENCIA;;" + elements[elements.length - 1] + ";" + "REGISTRO OCORRENCIA - " + elements[elements.length - 1];

                    nfse.setObservacao(observacao);
                    continue;
                }

                if ((TextSimilarityComparator.findSimilarity(SaoPauloDictionary.REGISTRO_OCORRENCIA_DESCRICAO, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.REGISTRO_OCORRENCIA_DESCRICAO)) {
                    indexVisited.add(i);
                    String[] descricaoLimiteList = {"https://nfe.prefeitura.sp.gov.br", "1 of 1", "1/1"};

                    int line = i + 1;
                    boolean running = true;
                    while (running) {
                        String normalizedLineString = content.get(line);
                        for (String descricaoLimite : descricaoLimiteList) {
                            if (normalizedLineString.startsWith(descricaoLimite)) {
                                running = false;
                                break;
                            }
                        }
                        // Get ordem compra
                        OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                        if (ordemCompra != null){
                            nfse.setOrdemServico(ordemCompra.getNumero());
                            nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                        }

                        indexVisited.add(line);
                        line++;
                    }
                }
            } else if (isCartaCorrecao) {
                nfse.setIndPossuiCce("S");

                if (normalizedContent.contains(SaoPauloDictionary.CARTA_CORRECAO_DATA)) {
                    String[] elements = normalizedContent.split(" ");

                    String observacao = "CARTA_CORRECAO;" + elements[1] + ";" + elements[elements.length - 1] + ";" + "CARTA CORREÇÃO NR. " + elements[1];

                    nfse.setObservacao(observacao);
                    continue;
                }

                if ((TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CARTA_CORRECAO_DESCRICAO, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CARTA_CORRECAO_DESCRICAO)) {
                    indexVisited.add(i);
                    String[] descricaoLimiteList = {"cofins", "nota explicativa"};

                    int line = i + 1;
                    //while (!(normalizeString(content.get(line)).startsWith(SaoPauloDictionary.CARTA_CORRECAO_DESCRICAO_LIMITE))) {
                    boolean running = true;
                    while (running) {
                        String normalizedLineString = normalizeString(content.get(line));
                        for (String descricaoLimite : descricaoLimiteList) {
                            if (normalizedLineString.startsWith(descricaoLimite)) {
                                running = false;
                                break;
                            }
                        }
                        // Get ordem compra
                        OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                        if (ordemCompra != null){
                            nfse.setOrdemServico(ordemCompra.getNumero());
                            nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                        }

                        indexVisited.add(line);
                        line++;
                    }
                }
            } else {
                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.RPS, normalizedContent.split(" ")[0]) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.RPS)) {
                    String[] rpsLine = normalizedContent.split("\\W+");
                    nfse.setRpsNumero(rpsLine[2]);
                    // Set serie
                    boolean hasSerie = false;
                    for (String item : rpsLine) {
                        if (hasSerie) {
                            nfse.setRpsSerie(item.toUpperCase());
                            break;
                        }
                        if (item.equals("serie")) hasSerie = true;
                    }
                    continue;
                }

                if ((TextSimilarityComparator.findSimilarity(SaoPauloDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.DISCRIMINACAO_SERVICOS)) {
                    indexVisited.add(i);

                    StringBuilder discriminacao = new StringBuilder();
                    int line = i + 1;
                    while (!(normalizeString(content.get(line)).startsWith(SaoPauloDictionary.VALOR_TOTAL_SERVICO))) {
                        // Get ordem compra
                        OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                        if (ordemCompra != null){
                            nfse.setOrdemServico(ordemCompra.getNumero());
                            nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                        }

                        discriminacao.append(content.get(line));
                        discriminacao.append("\n");
                        indexVisited.add(line);
                        line++;
                    }
                    nfse.setDescricao(discriminacao.toString());
                    continue;
                }

                if (normalizedContent.startsWith(SaoPauloDictionary.VALOR_TOTAL_SERVICO)) {
                    if (normalizedContent.contains("=")) {
                        String[] regexString = normalizedContent.split("=");
                        if (regexString.length > 2) {
                            double valor = convertValueToDouble(regexString[2]);
                            nfse.setValorServico(valor);
                            nfse.setValorNota(valor);
                        } else {
                            double valor = convertValueToDouble(regexString[1]);
                            nfse.setValorServico(valor);
                            nfse.setValorNota(valor);
                        }
                    } else if (normalizedContent.contains(":")){
                        String[] regexString = normalizedContent.split(":");
                        if (regexString.length > 2) {
                            double valor = convertValueToDouble(regexString[2]);
                            nfse.setValorServico(valor);
                            nfse.setValorNota(valor);
                        } else {
                            double valor = convertValueToDouble(regexString[1]);
                            nfse.setValorServico(valor);
                            nfse.setValorNota(valor);
                        }
                    }
                    continue;
                }

                if (normalizedContent.startsWith(SaoPauloDictionary.VALOR_TOTAL_NOTA)) {
                    String regexString = normalizedContent.contains("=") ? "=" : ":";
                    nfse.setValorNota(convertValueToDouble(normalizedContent.split(regexString)[1]));
                    continue;
                }

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.CODIGO_SERVICO)) {
                    log.info("Codigo Servico: {}", content.get(i + 1));
                    String codigoServico = getCodigoServico(content.get(i + 1));
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                    }
                    indexVisited.add(i + 1);
                    continue;
                }

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.VALOR_TOTAL_DEDUCOES)) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                    //indexVisited.add(i + 5);
                    continue;
                }

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.BASE_CALCULO)) {
                    continue;
                }

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.ALIQUOTA_ISSQN)) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                    //indexVisited.add(i + 5);
                    continue;
                }

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.VALOR_ISS)) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                    indexVisited.add(i + 5);
                }

                // Don't read federal taxes. There is another process - additional query

                if (TextSimilarityComparator.findSimilarity(SaoPauloDictionary.OUTRAS_INFORMACOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(SaoPauloDictionary.OUTRAS_INFORMACOES)) {
                    nfse.setCancelada("N");
                    nfse.setIssRetido("N");

                    int localIndex = i + 1;
                    while (localIndex < content.size()) {
                        indexVisited.add(localIndex);
                        String normalized = ConvertValues.normalizeString(content.get(localIndex));
                        if (normalized.contains(SaoPauloDictionary.CANCELADA)) {
                            nfse.setCancelada("S");
                        }

                        if (normalized.contains(SaoPauloDictionary.ISS_RETIDO)) {
                            nfse.setIssRetido("S");
                        }

                        indexVisited.add(localIndex);
                        localIndex++;
                    }
                    indexVisited.add(i);
                }
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(AvailableCities.SAO_PAULO.getCityCode(),
                        AvailableCities.SAO_PAULO.getName(),
                        AvailableCities.SAO_PAULO.getUf(),
                        null));
    }

}
