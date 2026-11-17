package br.com.onebyone.rec4doc.messaging.nfse.handler;

import br.com.onebyone.rec4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.rec4doc.db.entity.MunicipioEntity;
import br.com.onebyone.rec4doc.db.entity.NFSeEntity;
import br.com.onebyone.rec4doc.db.entity.AgenteEntity;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.City3549904Dictionary;
import br.com.onebyone.rec4doc.messaging.model.ConvertValues;
import br.com.onebyone.rec4doc.messaging.model.OrdemCompra;
import br.com.onebyone.rec4doc.messaging.nfse.dictionary.City3549904Dictionary;
import br.com.onebyone.rec4doc.util.DateValidatorUsingDateTimeFormatter;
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
public class City3549904Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean tomadorIdentificado = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(City3549904Dictionary.NOTA_FISCAL_SERVICO)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.CHAVE_DE_ACESSO) && labelVisited.add(City3549904Dictionary.CHAVE_DE_ACESSO)) {
                int index = i + 1;
                while (index < content.size()) {
                    if (content.get(index).matches("\\S*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.NUMERO_NOTA)) {
                nfse.setCancelada("N");
                nfse.setNumeroNota(content.get(i + 3).replaceAll("[^0-9]", ""));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 3;
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DPS)) {
                int numberOfLines = i + 3;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).matches("\\d+")) {
                        nfse.setRpsNumero(content.get(line));
                        indexVisited.add(line);
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.DPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DPS_SERIE)) {
                int numberOfLines = i + 3;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).matches("\\d+")) {
                        nfse.setRpsSerie(content.get(line));
                        indexVisited.add(line);
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.PRESTADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.PRESTADOR_SERVICO)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);
                    }
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 3));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.TOMADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.TOMADOR_SERVICO)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));

                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        estabelecimento.setId(cnpj);
                        nfse.setEstabelecimento(cnpj);
                        break;
                    }
                    if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 3));
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        tomadorIdentificado = true;
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.INTERMEDIARIO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.INTERMEDIARIO_SERVICO)) {
                if (!tomadorIdentificado){
                    int numberOfLines = i + 15;
                    for (int line = i + 1; line <= numberOfLines; line++) {
                        String normalizedString = normalizeString(content.get(line));
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null) {
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);
                            break;
                        }
                        if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                            estabelecimento.setNome(content.get(line + 2));
                        }
                        indexVisited.add(line);
                        if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                            break;
                        }
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.CODIGO_SERVICO_NACIONAL) && labelVisited.add(City3549904Dictionary.CODIGO_SERVICO_NACIONAL)) {
                if (content.get(i + 3).contains("SERVIÇO")) {
                    String codigoServico = content.get(i + 4);
                    if (codigoServico.contains("/")) {
                        String[] codigo = codigoServico.split("\\.");
                        if (codigo.length > 3) {
                            nfse.setServico(content.get(i + 4).split("/")[0].substring(0, 8).trim());
                            nfse.setServicoLC116(content.get(i + 4).split("/")[0].substring(0, 8).trim());
                        } else {
                            nfse.setServico(content.get(i + 4).split("/")[0].trim());
                            nfse.setServicoLC116(content.get(i + 4).split("/")[0].trim());
                        }
                    } else {
                        String[] codigo = codigoServico.split("\\.");
                        if (codigo.length > 3) {
                            nfse.setServico(content.get(i + 4).split(" ")[0].substring(0, 8).trim());
                            nfse.setServicoLC116(content.get(i + 4).split(" ")[0].substring(0, 8).trim());
                        } else {
                            nfse.setServico(content.get(i + 4).split(" ")[0].trim());
                            nfse.setServicoLC116(content.get(i + 4).split(" ")[0].trim());
                        }
                    }
                    indexVisited.add(i + 4);
                } else {
                    String codigoServico = content.get(i + 3);
                    if (codigoServico.contains("/")) {
                        String[] codigo = codigoServico.split("\\.");
                        if (codigo.length > 3) {
                            nfse.setServico(content.get(i + 3).split("/")[0].substring(0, 8).trim());
                            nfse.setServicoLC116(content.get(i + 3).split("/")[0].substring(0, 8).trim());
                        } else {
                            nfse.setServico(content.get(i + 3).split("/")[0].trim());
                            nfse.setServicoLC116(content.get(i + 3).split("/")[0].trim());
                        }
                    } else {
                        String[] codigo = codigoServico.split("\\.");
                        if (codigo.length > 3) {
                            nfse.setServico(content.get(i + 3).split(" ")[0].substring(0, 8).trim());
                            nfse.setServicoLC116(content.get(i + 3).split(" ")[0].substring(0, 8).trim());
                        } else {
                            nfse.setServico(content.get(i + 3).split(" ")[0].trim());
                            nfse.setServicoLC116(content.get(i + 3).split(" ")[0].trim());
                        }
                    }
                    indexVisited.add(i + 3);
                }

                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City3549904Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City3549904Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.RETENCAO_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.RETENCAO_ISS)) {
                if (content.get(i + 2).contains("Não")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 4).contains("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_ISS)) {
                if (content.get(i + 2).contains("Tributação")) continue;
                if (content.get(i + 4).contains("Tributação")) {
                    nfse.setValorIss(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City3549904Dictionary.VALOR_CBS)) {
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City3549904Dictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setValorCbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.VALOR_SERVICO) && labelVisited.add(City3549904Dictionary.VALOR_SERVICO)) {
                if (content.get(i + 4).contains("Total")) {
                    nfse.setValorServico(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setValorServico(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City3549904Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(City3549904Dictionary.VALOR_LIQUIDO_NOTA)) {
                if (content.get(i + 6).contains("INFORMAÇÕES")) {
                    nfse.setValorNota(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getCityCode(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getName(),
                        AvailableCities.SAO_JOSE_DOS_CAMPOS.getUf(),
                        null));
    }
}
