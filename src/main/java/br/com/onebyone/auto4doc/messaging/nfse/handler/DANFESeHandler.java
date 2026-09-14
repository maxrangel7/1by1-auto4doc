package br.com.onebyone.auto4doc.messaging.nfse.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.model.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.nfse.dictionary.DANFESeDictionary;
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
public class DANFESeHandler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {

        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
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

            if (normalizedContent.contains(DANFESeDictionary.NOTA_FISCAL_SERVICO)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(DANFESeDictionary.MUNICIPIO) && labelVisited.add(DANFESeDictionary.MUNICIPIO)) {
                String[] string = normalizedContent.split(":");
                String municipioNome;
                if (string.length > 1) {
                    municipioNome = extractCity(string[1].trim().toLowerCase());
                } else {
                    municipioNome = extractCity(content.get(i + 1).toLowerCase());
                }
                AvailableCities availableCities = AvailableCities.getCity(municipioNome);
                if (availableCities != null) {
                    nfse.setMunicipio(
                            new MunicipioEntity(
                                    availableCities.getCityCode(),
                                    availableCities.getName(),
                                    availableCities.getUf(),
                                    null));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.CHAVE_DE_ACESSO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.CHAVE_DE_ACESSO)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.NUMERO_NOTA)) {
                nfse.setCancelada("N");
                int index = i + 4;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        nfse.setNumeroNota(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.DATA_HORA_EMISSAO)) {
                nfse.setDhEmissao(LocalDate.parse(content.get(i + 4), dateFormat).atStartOfDay());
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.DPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.DPS)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.DPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.DPS_SERIE)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.PRESTADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.PRESTADOR_SERVICO)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        cnpj = cnpj.replaceAll("[^0-9]", "");
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 3));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.TOMADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.TOMADOR_SERVICO)) {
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
                    if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.INTERMEDIARIO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.INTERMEDIARIO_SERVICO)) {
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
                        if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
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

            if (normalizedContent.startsWith(DANFESeDictionary.CODIGO_SERVICO_NACIONAL) && labelVisited.add(DANFESeDictionary.CODIGO_SERVICO_NACIONAL)) {
                if (content.get(i + 3).contains("/")) {
                    nfse.setServico(content.get(i + 3).split("/")[0].trim());
                    nfse.setServicoLC116(content.get(i + 3).split("/")[0].trim());
                } else if (content.get(i + 3).contains(" ")) {
                    nfse.setServico(content.get(i + 3).split(" ")[0].trim());
                    nfse.setServicoLC116(content.get(i + 3).split(" ")[0].trim());
                } else {
                    nfse.setServico(content.get(i + 3));
                    nfse.setServicoLC116(content.get(i + 3));
                }
                indexVisited.add(i + 4);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(DANFESeDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(DANFESeDictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4), 2));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.RETENCAO_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.RETENCAO_ISS)) {
                if (content.get(i + 2).contains("Não")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 4).contains("Não")) {
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.VALOR_ISS)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.VALOR_IBS)) {
                nfse.setValorIbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFESeDictionary.VALOR_CBS)) {
                if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(DANFESeDictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                nfse.setValorCbs(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(DANFESeDictionary.VALOR_SERVICO) && labelVisited.add(DANFESeDictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 3)));
                indexVisited.add(i + 3);
                continue;
            }

            if (normalizedContent.startsWith(DANFESeDictionary.VALOR_LIQUIDO_NOTA) && labelVisited.add(DANFESeDictionary.VALOR_LIQUIDO_NOTA)) {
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
    }

    private String extractCity(String text) {
        if (text == null) return null;

        String cleaned = text.trim();

        // Remove UF no formato: " / SP"
        cleaned = cleaned.replaceFirst("\\s*/\\s*[A-Za-z]{2}\\s*$", "");

        // Remove UF no formato: " - SP"
        cleaned = cleaned.replaceFirst("\\s*-\\s*[A-Za-z]{2}\\s*$", "");

        // Remove UF no formato: " SP"
        cleaned = cleaned.replaceFirst("\\s+[A-Za-z]{2}\\s*$", "");

        return cleaned.trim();
    }
}
