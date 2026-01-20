package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.CommonDictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.DANFSeDictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class DANFSeHandler implements CityHandler {

    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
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

            if (normalizedContent.contains(DANFSeDictionary.NOTA_FISCAL_SERVICO)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_VERIFICACAO)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.NUMERO_NOTA)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DATA_HORA_EMISSAO)) {
                int index = i + 3;
                while (index < content.size()) {
                    try {
                        nfse.setDhEmissao(LocalDateTime.parse(content.get(index), dateFormat));
                        indexVisited.add(index);
                        break;
                    } catch (Exception e) {
                        log.error(e.getMessage());
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DPS)) {
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        nfse.setRpsNumero(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.DPS_SERIE, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DPS_SERIE)) {
                int index = i + 3;
                while (index < content.size()) {
                    if (content.get(index).matches("\\d+")) {
                        nfse.setRpsSerie(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.PRESTADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.PRESTADOR_SERVICO)) {
                int numberOfLines = i + 20;
                String municipioNome = null;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > THRESHOLD_COMPARISON) {
                        String idPrestador = content.get(line + 4).replaceAll("[^0-9]", "");
                        prestador.setId(idPrestador);
                        nfse.setPrestador(idPrestador);
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        prestador.setNome(content.get(line + 2));
                    }
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.MUNICIPIO_PRESTADOR_SERVICO, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.MUNICIPIO_PRESTADOR_SERVICO)) {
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

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.TOMADOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.TOMADOR_SERVICO)) {
                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                    }
                    //if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > 0.74) {
                        String idTomador = content.get(line + 3).replaceAll("[^0-9]", "");
                        estabelecimento.setId(idTomador);
                        nfse.setEstabelecimento(idTomador);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        tomadorIdentificado = true;
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.INTERMEDIARIO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.INTERMEDIARIO_SERVICO)) {
                if (!tomadorIdentificado){
                    int numberOfLines = i + 15;
                    for (int line = i + 1; line <= numberOfLines; line++) {
                        String normalizedString = normalizeString(content.get(line));
                        if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RAZAO_SOCIAL, normalizedString) > THRESHOLD_COMPARISON) {
                            estabelecimento.setNome(content.get(line + 2));
                        }
                        if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CPF_CNPJ, normalizedString) > THRESHOLD_COMPARISON) {
                            String idTomador = content.get(line + 3).replaceAll("[^0-9]", "");
                            estabelecimento.setId(idTomador);
                            nfse.setEstabelecimento(idTomador);
                        }
                        indexVisited.add(line);
                        if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                            break;
                        }
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_SERVICO_MUNICIPAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_SERVICO_MUNICIPAL)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CODIGO_SERVICO_NACIONAL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CODIGO_SERVICO_NACIONAL)) {
                nfse.setServico(content.get(i + 4).split(" ")[0]);
                nfse.setServicoLC116(content.get(i + 4).split(" ")[0].substring(0,5));
                indexVisited.add(i + 4);
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(DANFSeDictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.DISCRIMINACAO_SERVICOS)) {
                nfse.setDescricao(content.get(i + 1));
                indexVisited.add(i + 1);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_TOTAL_DEDUCOES)) {
                if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.ALIQUOTA_ISSQN, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.BASE_CALCULO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.BASE_CALCULO)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }
            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.RETENCAO_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.RETENCAO_ISS)) {
                if (content.get(i + 4).equals("Não Retido")) {
                    nfse.setIssRetido("N");
                } else if (content.get(i + 4).equals("Retido")) {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 4)));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.IR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.IR)) {
                Pattern pattern = Pattern.compile("\\d+");
                Matcher matcher = pattern.matcher(content.get(i + 3));
                if (matcher.find()) {
                    nfse.setValorIrrf(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.INSS)) {
                Pattern pattern = Pattern.compile("\\d+");
                Matcher matcher = pattern.matcher(content.get(i + 3));
                if (matcher.find()) {
                    nfse.setValorInss(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.CSLL)) {
                Pattern pattern = Pattern.compile("\\d+");
                Matcher matcher = pattern.matcher(content.get(i + 3));
                if (matcher.find()) {
                    nfse.setValorCsll(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.PIS)) {
                Pattern pattern = Pattern.compile("\\d+");
                Matcher matcher = pattern.matcher(content.get(i + 4));
                if (matcher.find()) {
                    nfse.setValorPis(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                    continue;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.COFINS)) {
                if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_TOTAL_NOTA, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) continue;
                Pattern pattern = Pattern.compile("\\d+");
                Matcher matcher = pattern.matcher(content.get(i + 4));
                if (matcher.find()) {
                    nfse.setValorCofins(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                    continue;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_TOTAL_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_TOTAL_NOTA)) {
                int line = i + 1;
                while (!(TextSimilarityComparator.findSimilarity(DANFSeDictionary.TOTAIS_APROXIMADO_TRIBUTOS, normalizeString(content.get(line))) > THRESHOLD_COMPARISON)) {
                    if (TextSimilarityComparator.findSimilarity(DANFSeDictionary.VALOR_SERVICO, normalizeString(content.get(line))) > THRESHOLD_COMPARISON && labelVisited.add(DANFSeDictionary.VALOR_SERVICO)) {
                        double valor = convertValueToDouble(content.get(line + 4));
                        nfse.setValorServico(valor);
                        nfse.setValorNota(valor);
                        indexVisited.add(line + 4);
                    }
                    line++;
                }
                nfse.setValorNota(convertValueToDouble(content.get(line - 1)));
                continue;
            }

            if (normalizedContent.contains(CommonDictionary.ORDEM_COMPRA)) {
                // Get ordem compra
                OrdemCompra ordemCompra = getOrdemCompra(normalizedContent);
                if (ordemCompra != null){
                    nfse.setOrdemServico(ordemCompra.getNumero());
                    nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                }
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

        // Caso não tenha UF — retorna somente a cidade limpa
        return cleaned;
    }
}
