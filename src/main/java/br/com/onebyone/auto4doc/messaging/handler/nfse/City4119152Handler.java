package br.com.onebyone.auto4doc.messaging.handler.nfse;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.nfse.City4119152Dictionary;
import br.com.onebyone.auto4doc.messaging.handler.ConvertValues;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4119152Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, AgenteEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);

        Locale brazilLocale = new Locale("pt", "BR");
        DateTimeFormatter dateFormat = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern("dd/MM/yyyy HH:mm")
                .toFormatter(brazilLocale);

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        // Extract prestador nome
        String nomePrestador = content.get(0);
        if (normalizeString(nomePrestador).startsWith(City4119152Dictionary.NUMERO_NOTA)) {
            prestador.setNome(content.get(1));
        } else {
            prestador.setNome(content.get(0));
        }

        boolean isInvoice = false;

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(City4119152Dictionary.NOTA_FISCAL_SERVICOS) && labelVisited.add(City4119152Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4119152Dictionary.CPF_CNPJ_PRESTADOR)) {
                int numberOfLines = i + 2;
                for (int line = i; line <= numberOfLines; line++) {
                    String cnpj = getCnpj(content.get(line));
                    if (cnpj != null) {
                        prestador.setId(cnpj);
                        nfse.setPrestador(cnpj);

                        indexVisited.add(line);

                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City4119152Dictionary.NUMERO_NOTA)) {
                int numberOfLines = i + 3;
                for (int line = i; line <= numberOfLines; line++) {
                    if (content.get(line).matches("([0-9]{1,14})")) {
                        nfse.setNumeroNota(content.get(line));
                        nfse.setCancelada("N");

                        indexVisited.add(line);

                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.CODIGO_VERIFICACAO)) {
                int index = i + 2;
                while (index < content.size()) {
                    if (content.get(index).matches(".*\\d+.*")) {
                        nfse.setCodigoVerificacao(content.get(index));
                        indexVisited.add(index);
                        break;
                    }
                    index++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.DATA_HORA_EMISSAO)) {
                if (content.get(i + 1).contains(" ")) {
                    String dataHoraString = content.get(i + 1)
                            .replace(",", "")
                            .replace(".", "");
                    nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                    indexVisited.add(i + 1);
                } else {
                    String dataHoraString = content.get(i + 2)
                            .replace(",", "")
                            .replace(".", "");
                    nfse.setDhEmissao(LocalDateTime.parse(dataHoraString, dateFormat));
                    indexVisited.add(i + 2);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4119152Dictionary.DESCRICAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.RAZAO_SOCIAL_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 3));
                    }

                    // Usa regexpara identificar o CNPJ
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

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.CODIGO_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.CODIGO_SERVICO)) {
                String codigoServico = getCodigoServico(content.get(i + 8));
                if (codigoServico != null){
                    nfse.setServico(codigoServico);
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 8);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.ALIQUOTA_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.ALIQUOTA_ISS)) {
                double aliquota = convertValueToDouble(content.get(i + 8));
                String convert = String.valueOf(aliquota)
                        .replace(".", "")
                        .replace(",", "");
                if (convert.length() > 1) {
                    nfse.setAliqIss(convertValueToDouble(content.get(i + 8), 4));
                    indexVisited.add(i + 8);
                    continue;
                }
                nfse.setAliqIss(convertValueToDouble(content.get(i + 8), 0));
                indexVisited.add(i + 8);
                continue;
            }

            if (normalizedContent.startsWith(City4119152Dictionary.DESCRICAO_SERVICOS) && labelVisited.add(City4119152Dictionary.DESCRICAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).contains(City4119152Dictionary.DESCRICAO_SERVICOS_LIMITE))) {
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
                    nfse.setDescricao(normalizedContent.split(":")[1].trim());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.VALOR_TOTAL_DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.VALOR_TOTAL_DEDUCOES)) {
                nfse.setValorDeducao(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.ISS_RETIDO)) {
                double valorIssRetido = convertValueToDouble(content.get(i + 5));
                nfse.setIssRetido(valorIssRetido > 0 ? "S" : "N");
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.IRRF, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.IRRF)) {
                nfse.setValorIrrf(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.INSS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.INSS)) {
                nfse.setValorInss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.CSLL, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.CSLL)) {
                nfse.setValorCsll(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.COFINS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.COFINS)) {
                nfse.setValorCofins(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.PIS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.PIS)) {
                nfse.setValorPis(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4119152Dictionary.CODIGO_SERVICO_LC_116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4119152Dictionary.CODIGO_SERVICO_LC_116)) {
                String codigoServico = getCodigoServico(content.get(i + 1));
                if (codigoServico != null){
                    nfse.setServicoLC116(codigoServico);
                }
            }

        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.PINHAIS.getCityCode(),
                        AvailableCities.PINHAIS.getName(),
                        AvailableCities.PINHAIS.getUf(),
                        null));
    }
}
