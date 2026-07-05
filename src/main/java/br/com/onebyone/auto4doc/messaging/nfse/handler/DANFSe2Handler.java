package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.model.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.City5208707Dictionary;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.DANFSe2Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Component
@Slf4j
public class DANFSe2Handler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {

        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;
        boolean tomadorIdentificado = false;
        nfse.setDanfse(true);

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.contains(DANFSe2Dictionary.NOTA_FISCAL_SERVICO)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.CHAVE_DE_ACESSO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.CHAVE_DE_ACESSO)) {
                if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.NUMERO_NOTA, normalizeString(content.get(i + 1))) > THRESHOLD_COMPARISON) continue;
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

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.NUMERO_NOTA)) {
                nfse.setCancelada("N");
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        //nfse.setNumeroNota(Long.valueOf(content.get(index)));
                        nfse.setNumeroNota(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.DATA_HORA_EMISSAO)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.DPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.DPS)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.DPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.DPS_SERIE)) {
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

            if (!StringUtils.hasLength(nfse.getCodigoVerificacao()) && TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.PRESTADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.PRESTADOR_SERVICO)) {
                int numberOfLines = i + 20;
                String municipioNome = null;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 3));
                    }
                    if (normalizedString.startsWith(DANFSe2Dictionary.MUNICIPIO_PRESTADOR_SERVICO) && labelVisited.add(DANFSe2Dictionary.MUNICIPIO_PRESTADOR_SERVICO)) {
                        municipioNome = extractCity(normalizeString(content.get(line + 3)));
                        AvailableCities availableCities = AvailableCities.getCity(municipioNome);
                        if (availableCities != null) {
                            nfse.setMunicipio(
                                    new MunicipioEntity(
                                            availableCities.getCityCode(),
                                            availableCities.getName(),
                                            availableCities.getUf(),
                                            null));
                        }
                        indexVisited.add(line + 3);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId()) && StringUtils.hasLength(municipioNome)) {
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.TOMADOR_SERVICO) && labelVisited.add(DANFSe2Dictionary.TOMADOR_SERVICO)) {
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
                    if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.INTERMEDIARIO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.INTERMEDIARIO_SERVICO)) {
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
                        if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(DANFSe2Dictionary.CODIGO_SERVICO_NACIONAL) && labelVisited.add(DANFSe2Dictionary.CODIGO_SERVICO_NACIONAL)) {
                if (content.get(i + 3).contains("/")) {
                    nfse.setServico(content.get(i + 3).split("/")[0]);
                    nfse.setServicoLC116(content.get(i + 3).split("/")[0]);
                } else {
                    nfse.setServico(content.get(i + 3).split(" ")[0]);
                    nfse.setServicoLC116(content.get(i + 3).split(" ")[0]);
                }
                indexVisited.add(i + 4);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(DANFSe2Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.VALOR_TOTAL_DEDUCOES)) {
                if (content.get(i + 4).equals("BC ISSQN")) {
                    nfse.setValorDeducao(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                    continue;
                }
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }
            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.RETENCAO_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.RETENCAO_ISS)) {
                if (content.get(i + 4).equals("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.VALOR_IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_INSS) && labelVisited.add(DANFSe2Dictionary.VALOR_INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_CSLL) && labelVisited.add(DANFSe2Dictionary.VALOR_CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_PIS) && labelVisited.add(DANFSe2Dictionary.VALOR_PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_COFINS) && labelVisited.add(DANFSe2Dictionary.VALOR_COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.VALOR_IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSe2Dictionary.VALOR_CBS)) {
                if (TextSimilarityComparator.findSimilarity(DANFSe2Dictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                    continue;
                }
                nfse.setValorCbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_SERVICO) && labelVisited.add(DANFSe2Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFSe2Dictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(DANFSe2Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
    }

    private String extractCity(String text) {
        if (text == null) return null;

        // Remove caracteres especiais iniciais
        String cleaned = text.replaceAll("[-+.^:,]", "").trim();

        // Detecta se termina com espaço + UF
        if (cleaned.matches(".*\\s[A-Za-z]{2}$")) {
            return cleaned.substring(0, cleaned.length() - 3).stripTrailing();
        }

        // Detecta se termina com "-" + UF
        if (cleaned.matches(".*[A-Za-z]{2}$") && text.contains("-")) {
            return cleaned.substring(0, cleaned.length() - 2).stripTrailing();
        }

        // Detecta se termina com "/" + UF
        if (cleaned.matches(".*[A-Za-z]{2}$") && text.contains("/")) {
            return cleaned.substring(0, cleaned.length() - 3).stripTrailing();
        }

        // Caso não tenha UF — retorna somente a cidade limpa
        return cleaned;
    }
}
