package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3117900Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City3502804Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City5103403Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City5300108Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City5103403Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City5103403Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                nfse.setCancelada("N");
                indexVisited.add(i + 2);
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.DATA_HORA_EMISSAO) && labelVisited.add(City5103403Dictionary.DATA_HORA_EMISSAO)) {
                int numberOfLines = i + 4;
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

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.CODIGO_VERIFICACAO)) {
                int numberOfLines = i + 5;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (content.get(line).matches("^[0-9]+$")) {
                        nfse.setCodigoVerificacao(content.get(line));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.RPS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.RPS)) {
                if (!content.get(i + 4).matches("\\d+")) continue;
                nfse.setRpsNumero(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.RPS_SERIE)) {
                DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
                if (!dateValidator.isValid(content.get(i + 4))) continue;
                nfse.setRpsSerie(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City5103403Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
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

                    if (lineContent.startsWith(City5103403Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1]);
                    }

                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (!(normalizeString(content.get(line)).startsWith(City5103403Dictionary.INTERMEDIARIO))) {
                    String normalizeString = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (normalizeString.startsWith(City5103403Dictionary.RAZAO_SOCIAL)) {
                        estabelecimento.setNome(content.get(line).split(":")[1]);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.SERVICO_LC116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.SERVICO_LC116)) {
                String codigoServico = getCodigoServico(content.get(i + 4));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                    nfse.setServicoLC116(codigoServico);
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.VALOR_SERVICO_NOTA)) {
                nfse.setValorServico(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.DISCRIMINACAO_SERVICOS) && labelVisited.add(City5103403Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City5103403Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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
                if (!StringUtils.hasLength(discriminacao.toString())) {
                    OrdemCompra ordemCompra = getOrdemCompra(normalizedContent);
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }
                    nfse.setDescricao(normalizedContent.split(":")[1].trim());
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.ISS_RETIDO) && labelVisited.add(City5103403Dictionary.ISS_RETIDO)) {
                if (normalizedContent.contains("nao retido")){
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                continue;
            }

            if (normalizedContent.contains(City5103403Dictionary.VALOR_DEDUCAO)) {
                String[] deducao = normalizedContent.split(":");
                if (deducao.length > 2) {
                    nfse.setValorDeducao(convertValueToDouble(deducao[3]));
                } else {
                    nfse.setValorDeducao(convertValueToDouble(deducao[1]));
                }

                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(normalizedContent.split(":")[1], 0));
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(normalizedContent.split(":")[1]));
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.PIS)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    nfse.setValorPis(convertValueToDouble(normalizedContent.split(":")[1]));
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.COFINS)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    nfse.setValorCofins(convertValueToDouble(normalizedContent.split(":")[1]));
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.CSLL)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    nfse.setValorCsll(convertValueToDouble(normalizedContent.split(":")[1]));
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.IR)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    nfse.setValorIrrf(convertValueToDouble(normalizedContent.split(":")[1]));
                }
                continue;
            }

            if (normalizedContent.startsWith(City5103403Dictionary.INSS)) {
                String[] valor = normalizedContent.split(":");
                if (valor.length > 1) {
                    nfse.setValorInss(convertValueToDouble(normalizedContent.split(":")[1]));
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.VALOR_CBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.VALOR_CBS)) {
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 8))) > THRESHOLD_COMPARISON) {
                    nfse.setValorCbs(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                    continue;
                }
                nfse.setValorCbs(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.VALOR_IBS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.VALOR_IBS)) {
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 5))) > THRESHOLD_COMPARISON) continue;
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 7))) > THRESHOLD_COMPARISON) {                    nfse.setValorIbs(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                    continue;
                }
                nfse.setValorIbs(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.VALOR_LIQUIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5103403Dictionary.VALOR_LIQUIDO)) {
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 3))) > THRESHOLD_COMPARISON) {                    nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 2)));
                    indexVisited.add(i + 2);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 4))) > THRESHOLD_COMPARISON) {                    nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 3)));
                    indexVisited.add(i + 3);
                    continue;
                }
                if (TextSimilarityComparator.findSimilarity(City5103403Dictionary.INFORMACOES_COMPLEMENTARES, normalizeString(content.get(i + 6))) > THRESHOLD_COMPARISON) {                    nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                    nfse.setValorNota(convertValueToDouble(content.get(i + 4)));
                    indexVisited.add(i + 4);
                    continue;
                }
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.CUIABA.getCityCode(),
                        AvailableCities.CUIABA.getName(),
                        AvailableCities.CUIABA.getUf(),
                        null));
    }
}
